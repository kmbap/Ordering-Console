"""Unified Python implementation of the Java ordering and inventory interfaces."""
from pathlib import Path
import csv
import os
import random
import shutil
import subprocess
from collections import Counter, defaultdict

ROOT = Path(__file__).resolve().parent.parent
INVENTORY_FILE = ROOT / "data" / "inventory.csv"
ORDERS_FILE = ROOT / "data" / "orders.csv"
POS_SOURCE = ROOT / "cpp" / "pos_logic.cpp"
POS_BINARY = ROOT / "cpp" / "pos_logic.exe"
TRANSACTIONS_FILE = ROOT / "data" / "transactions.csv"
INVENTORY_FIELDS = ["name", "price", "stock", "min_stock", "category", "status"]
ORDER_FIELDS = ["order_id", "status", "payment_method", "reference_id", "products"]
RED = "\033[31m"
ORANGE = "\033[38;5;208m"
RESET = "\033[0m"


def clear_console():
    os.system("cls" if os.name == "nt" else "clear")


def read_csv(path):
    with path.open(newline="", encoding="utf-8") as file:
        return list(csv.DictReader(file))


def write_csv(path, rows, fields):
    with path.open("w", newline="", encoding="utf-8") as file:
        writer = csv.DictWriter(file, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)


def update_status(product):
    stock = int(product["stock"])
    minimum = int(product["min_stock"])
    product["status"] = "Sold_Out" if stock == 0 else "Limited_Stock" if stock <= minimum else "Available"


def list_inventory(low_stock_only=False):
    products = read_csv(INVENTORY_FILE)
    status_changed = False
    for product in products:
        previous_status = product["status"]
        update_status(product)
        status_changed = status_changed or previous_status != product["status"]
    if status_changed:
        write_csv(INVENTORY_FILE, products, INVENTORY_FIELDS)
    print("\n========== INVENTORY ==========")
    print(f"{'ID':<5}{'NAME':<24}{'PRICE':>10}{'STOCK':>8}{'STATUS':>18}")
    print("-" * 65)
    for product_id, product in enumerate(products, 1):
        if low_stock_only and int(product["stock"]) > int(product["min_stock"]):
            continue
        color = RED if product["status"] == "Sold_Out" else ORANGE if product["status"] == "Limited_Stock" else ""
        print(f"{color}{product_id:<5}{product['name']:<24}{float(product['price']):>10.2f}{product['stock']:>8}{product['status']:>18}{RESET}")
    print("==============================\n")
    return products


def build_pos():
    if POS_BINARY.exists():
        return True
    compiler = shutil.which("g++")
    if not compiler:
        print("Unable to build the POS module: g++ was not found.")
        return False
    command = [compiler, "-std=c++17", str(POS_SOURCE), "-o", str(POS_BINARY)]
    return subprocess.run(command, cwd=ROOT).returncode == 0


def run_checkout(order_id, subtotal, payment_method, reference_id, cash_mode=""):
    if payment_method == "Cash" and cash_mode == "Cash on Delivery":
        return {"transaction": "N/A", "subtotal": f"{subtotal:.2f}", "discount": "0.00",
                "vat": f"{subtotal * 0.12:.2f}", "total": f"{subtotal * 1.12:.2f}",
                "amount_paid": "0.00", "change": "0.00"}
    if not build_pos():
        return False
    if payment_method == "Cash" and cash_mode == "Advance":
        amount_paid = input("Amount paid: ").strip()
    elif payment_method == "Cash":
        amount_paid = f"{subtotal * 1.12:.2f}"
    else:
        amount_paid = "0"
    command = [str(POS_BINARY), str(order_id), f"{subtotal:.2f}", "0", payment_method, amount_paid, reference_id]
    result = subprocess.run(command, cwd=ROOT, text=True, capture_output=True)
    message = result.stdout.strip() or result.stderr.strip()
    if result.returncode != 0 or not message.startswith("SUCCESS|"):
        print("\n" + message.replace("|", "  "))
        return None
    values = message.split("|")
    return {"transaction": values[1], "subtotal": values[3], "discount": values[4],
            "vat": values[5], "total": values[6], "amount_paid": values[9],
            "change": values[10]}


def print_receipt(order_id, products, payment_method, reference_id, cash_mode, details):
    print("\n" + "=" * 42)
    print("              ORDER RECEIPT")
    print("=" * 42)
    print(f"Order ID:       {order_id}")
    print(f"Transaction ID: {details['transaction']}")
    print("-" * 42)
    for product, quantity in products:
        print(f"{product['name']:<25} x {quantity:<3} {float(product['price']) * quantity:>8.2f}")
    print("-" * 42)
    print(f"Subtotal:                         {details['subtotal']:>8}")
    print(f"Discount:                         {details['discount']:>8}")
    print(f"VAT:                              {details['vat']:>8}")
    print(f"TOTAL:                            {details['total']:>8}")
    print(f"Payment:          {payment_method} {cash_mode}".rstrip())
    if reference_id != "N/A":
        print(f"Reference ID:     {reference_id}")
    print(f"Amount paid:                      {details['amount_paid']:>8}")
    print(f"Change:                           {details['change']:>8}")
    print("=" * 42)


def print_cart(cart, subtotal):
    print("\n========== YOUR CART ==========")
    if not cart:
        print("Your cart is empty.")
    else:
        print(f"{'PRODUCT':<25}{'QTY':>5}{'SUBTOTAL':>12}")
        print("-" * 42)
        for product, quantity in cart:
            line_total = float(product["price"]) * quantity
            print(f"{product['name']:<25}{quantity:>5}{line_total:>12.2f}")
        print("-" * 42)
        print(f"{'TOTAL:':<30}{subtotal:>12.2f}")
    print("=" * 30)


def place_order(preset_cart=None):
    products = list_inventory() if preset_cart is None else read_csv(INVENTORY_FILE)
    cart, subtotal = preset_cart or ([], 0.0)
    while preset_cart is None:
        selection = input("Enter Product ID and Quantity (ID, Quantity)\n[P] Proceed to Payment\n[C] Cancel Order\n>>> ").strip()
        if selection.upper() == "P":
            break
        if selection.upper() == "C":
            clear_console()
            print("Order cancelled. Your cart was cleared.")
            return
        try:
            product_id, quantity = (int(value.strip()) for value in selection.split(","))
            product = products[product_id - 1]
            if quantity <= 0 or quantity > int(product["stock"]):
                raise ValueError
            cart.append((product, quantity))
            subtotal += float(product["price"]) * quantity
            clear_console()
            list_inventory()
            print_cart(cart, subtotal)
        except (ValueError, IndexError):
            print("Invalid Product ID or quantity.")
    if not cart:
        print("Your cart is empty.")
        return
    clear_console()
    while True:
        print("\n========== PAYMENT METHOD ==========")
        print("[1] Cash")
        print("[2] GCash")
        print("[3] Bank Transfer")
        payment_choice = input("Select payment method [1-3]: ").strip()
        match payment_choice:
            case "1":
                payment_method = "Cash"
                while True:
                    print("\n========== CASH PAYMENT ==========")
                    print("[1] Advance Payment")
                    print("[2] Cash on Delivery")
                    cash_choice = input("Select cash option [1-2]: ").strip()
                    if cash_choice == "1":
                        cash_mode = "Advance"
                        break
                    if cash_choice == "2":
                        cash_mode = "Cash on Delivery"
                        break
                    print("Invalid cash option. Please enter 1 or 2.")
                reference_id = "N/A"
                break
            case "2":
                payment_method = "GCash"
                cash_mode = ""
                clear_console()
                print("\n========== GCASH PAYMENT ==========")
                print("Enter the reference ID for this payment.")
                reference_id = input("Payment Reference ID: ").strip()
                if not reference_id:
                    print("Payment Reference ID cannot be empty.")
                    continue
                break
            case "3":
                payment_method = "Bank Transfer"
                cash_mode = ""
                clear_console()
                print("\n======= BANK TRANSFER PAYMENT =======")
                print("Enter the reference ID for this payment.")
                reference_id = input("Payment Reference ID: ").strip()
                if not reference_id:
                    print("Payment Reference ID cannot be empty.")
                    continue
                break
            case _:
                print("Invalid payment method. Please enter 1, 2, or 3.")
    orders = read_csv(ORDERS_FILE)
    order_id = max([int(order["order_id"]) for order in orders] or [1000]) + 1
    if payment_method == "Cash":
        cash_references = [int(order["reference_id"]) for order in orders
                           if order["payment_method"] == "Cash" and order["reference_id"].isdigit()]
        reference_id = str(max(cash_references or [1000]) + 1)
    receipt = run_checkout(order_id, subtotal, payment_method, reference_id, cash_mode)
    if receipt is None:
        return
    for product, quantity in cart:
        product["stock"] = str(int(product["stock"]) - quantity)
        update_status(product)
    write_csv(INVENTORY_FILE, products, INVENTORY_FIELDS)
    product_list = "; ".join(f"{product['name']} x {quantity}" for product, quantity in cart)
    order_status = "Pending" if receipt["transaction"] == "N/A" else "Paid"
    orders.append({"order_id": str(order_id), "status": order_status, "payment_method": payment_method,
                   "reference_id": reference_id, "products": "{" + product_list + "}"})
    write_csv(ORDERS_FILE, orders, ORDER_FIELDS)
    print_receipt(order_id, cart, payment_method, reference_id, cash_mode, receipt)


def randomized_cart():
    products = read_csv(INVENTORY_FILE)
    available = [product for product in products if int(product["stock"]) > 0]
    total_available = sum(int(product["stock"]) for product in available)
    if not available:
        print("No products are currently available.")
        return
    try:
        requested = int(input("Number of items to add to the random cart: ").strip())
        if requested <= 0:
            raise ValueError
    except ValueError:
        print("Please enter a positive whole number.")
        return
    requested = min(requested, total_available)
    cart = []
    quantities = {id(product): 0 for product in available}
    if requested < len(available):
        selected = random.sample(available, requested)
        for product in selected:
            quantities[id(product)] = 1
    else:
        # Give every available product a chance to appear, then distribute
        # the remaining requested quantity randomly within stock limits.
        selected = available[:]
        for product in selected:
            quantities[id(product)] = 1
        remaining = requested - len(selected)
        while remaining > 0:
            candidates = [product for product in selected
                          if quantities[id(product)] < int(product["stock"])]
            if not candidates:
                break
            product = random.choice(candidates)
            quantities[id(product)] += 1
            remaining -= 1
    for product in products:
        quantity = quantities.get(id(product), 0)
        if quantity:
            cart.append((product, quantity))
    subtotal = sum(float(product["price"]) * quantity for product, quantity in cart)
    clear_console()
    print("\n====== RANDOMIZED CART ======")
    print(f"Generated {requested} item(s) from available inventory.")
    print_cart(cart, subtotal)
    decision = input("Proceed with this randomized cart? [Y] Yes / [N] No: ").strip().upper()
    if decision == "Y":
        place_order((cart, subtotal))
    else:
        print("Randomized cart cancelled.")


def list_orders():
    orders = read_csv(ORDERS_FILE)
    print("\n============== ORDERS ==============")
    print(f"{'ID':<8}{'STATUS':<14}{'PAYMENT':<16}{'REFERENCE':<16}PRODUCTS")
    print("-" * 85)
    for order in orders:
        print(f"{order['order_id']:<8}{order['status']:<14}{order['payment_method']:<16}"
              f"{order['reference_id']:<16}{order['products']}")
    print("=" * 85)


def report_daily():
    rows = read_csv(TRANSACTIONS_FILE) if TRANSACTIONS_FILE.exists() else []
    if not rows:
        print("No transaction logs found.")
        return
    requested = input("Date (YYYY-MM-DD, blank for latest): ").strip()
    selected = requested or max(row["timestamp"][:10] for row in rows)
    rows = [row for row in rows if row["timestamp"].startswith(selected)]
    if not rows:
        print(f"No transactions found for {selected}.")
        return
    print(f"\n========== DAILY SUMMARY: {selected} ==========")
    print(f"Transactions:  {len(rows)}")
    print(f"Gross sales:   {sum(float(row['total']) for row in rows):,.2f}")
    print(f"VAT collected: {sum(float(row['vat']) for row in rows):,.2f}")
    print("Payment methods:")
    for method, count in Counter(row["payment_method"] for row in rows).items():
        print(f"  {method}: {count}")


def report_sales_history():
    rows = read_csv(TRANSACTIONS_FILE) if TRANSACTIONS_FILE.exists() else []
    history = defaultdict(lambda: [0, 0.0])
    for row in rows:
        day = row["timestamp"][:10]
        history[day][0] += 1
        history[day][1] += float(row["total"])
    print("\n========== SALES HISTORY ==========")
    print(f"{'DATE':<14}{'TRANSACTIONS':>14}{'SALES':>14}\n" + "-" * 42)
    for day in sorted(history):
        print(f"{day:<14}{history[day][0]:>14}{history[day][1]:>14,.2f}")


def report_best_sellers():
    transactions = read_csv(TRANSACTIONS_FILE) if TRANSACTIONS_FILE.exists() else []
    orders = {row["order_id"]: row for row in read_csv(ORDERS_FILE)}
    counts = Counter()
    for transaction in transactions:
        for item in orders.get(transaction["order_id"], {}).get("products", "").strip("{}").split(";"):
            item = item.strip()
            if not item:
                continue
            if " x " in item:
                name, quantity = item.rsplit(" x ", 1)
                try:
                    counts[name.strip()] += int(quantity)
                    continue
                except ValueError:
                    pass
            counts[item] += 1
    print("\n========== BEST-SELLING ITEMS ==========")
    print(f"{'RANK':<7}{'PRODUCT':<30}{'UNITS SOLD':>12}\n" + "-" * 52)
    for rank, (name, quantity) in enumerate(counts.most_common(), 1):
        print(f"{rank:<7}{name:<30}{quantity:>12}")


def reports_menu():
    while True:
        print("\n========== REPORTS ==========")
        print("\t[A] Daily Summary\n\t[B] Sales History\n\t[C] Best-Selling Items\n\t[D] Exit")
        choice = input(">>> ").strip().upper()
        if choice == "A":
            clear_console(); report_daily()
        elif choice == "B":
            clear_console(); report_sales_history()
        elif choice == "C":
            clear_console(); report_best_sellers()
        elif choice == "D":
            clear_console(); return
        else:
            print("Invalid option. Please try again.")


def view_order():
    order_id = input("\nEnter Order ID: ").strip()
    for order in read_csv(ORDERS_FILE):
        if order["order_id"] == order_id:
            print("\n========== ORDER DETAILS ==========")
            print(f"Order ID:       {order['order_id']}")
            print(f"Status:         {order['status']}")
            print(f"Payment Method: {order['payment_method']}")
            print(f"Reference ID:   {order['reference_id']}")
            print(f"Products:       {order['products']}")
            print("===================================")
            return
    print("Order ID not found.")


def cancel_order():
    order_id = input("\nEnter Order ID: ").strip()
    orders = read_csv(ORDERS_FILE)
    for order in orders:
        if order["order_id"] == order_id:
            current_status = order["status"].lower()
            if current_status == "paid":
                print("Order cannot be cancelled because it has already been paid.")
                return
            if current_status == "delivered":
                print("Order cannot be cancelled because it has already been delivered.")
                return
            if current_status == "cancelled":
                print("Order cannot be cancelled because it is already cancelled.")
                return
            if current_status != "pending":
                print(f"Order cannot be cancelled because its status is {order['status']}.")
                return
            cancelled = [o for o in orders if o["reference_id"].startswith("C") and o["reference_id"][1:].isdigit()]
            next_number = max([int(o["reference_id"][1:]) for o in cancelled] or [0]) + 1
            order["status"] = "Cancelled"
            order["reference_id"] = f"C{next_number:03d}"
            write_csv(ORDERS_FILE, orders, ORDER_FIELDS)
            print("Order successfully cancelled!")
            return
    print("Order ID not found.")


def update_order_status():
    order_id = input("Enter Order ID: ").strip()
    orders = read_csv(ORDERS_FILE)
    for order in orders:
        if order["order_id"] == order_id:
            next_status = {"pending": "Paid", "paid": "Delivered"}.get(order["status"].lower())
            if not next_status:
                print("This order cannot be updated.")
                return
            order["status"] = next_status
            write_csv(ORDERS_FILE, orders, ORDER_FIELDS)
            print(f"Order status successfully updated to {next_status}.")
            return
    print("Order ID not found.")


def edit_stock():
    while True:
        products = list_inventory()
        value = input("Enter Product ID and Quantity (E to exit): ").strip()
        if value.upper() == "E":
            clear_console()
            return
        clear_console()
        try:
            product_id, change = (int(item.strip()) for item in value.split(","))
            product = products[product_id - 1]
            product["stock"] = str(int(product["stock"]) + change)
            if int(product["stock"]) < 0: raise ValueError
            update_status(product); write_csv(INVENTORY_FILE, products, INVENTORY_FIELDS)
            print("Stock successfully updated.")
        except (ValueError, IndexError): print("Invalid Product ID or stock quantity.")


def edit_listing():
    while True:
        products = list_inventory()
        value = input("Enter Product ID and Price (E to exit): ").strip()
        if value.upper() == "E":
            clear_console()
            return
        clear_console()
        try:
            product_id, price = (item.strip() for item in value.split(","))
            products[int(product_id) - 1]["price"] = f"{float(price):.2f}"
            write_csv(INVENTORY_FILE, products, INVENTORY_FIELDS)
            print("Product listing successfully updated.")
        except (ValueError, IndexError): print("Invalid Product ID or price.")


def admin_menu():
    if input("\nEnter admin password: ") != "Admin123*":
        print("Invalid password. Access denied.")
        input("Press Enter to continue...")
        clear_console()
        return
    clear_console()
    while True:
        print("\nSelect an option:\n\t[A] Check Orders\n\t[B] Check Inventory\n\t[C] Update Order Status\n\t[D] Edit Stock\n\t[E] Edit Listing\n\t[G] Reports\n\t[F] Exit")
        choice = input(">>> ").strip().upper()
        if choice == "A":
            clear_console()
            list_orders()
        elif choice == "B": clear_console(); list_inventory()
        elif choice == "C": update_order_status()
        elif choice == "D":
            clear_console()
            edit_stock()
        elif choice == "E":
            clear_console()
            edit_listing()
        elif choice == "G":
            clear_console()
            reports_menu()
        elif choice == "F":
            clear_console()
            return
        else: print("Invalid option. Please try again.")


def main():
    while True:
        print("\nSelect an option:\n\t[A] Place Order\n\t[B] View Order\n\t[C] Cancel Order\n\t[R] Randomized Cart\n\t[D] Exit\n\t[M] Admin")
        choice = input(">>> ").strip().upper()
        if choice == "A": clear_console(); place_order()
        elif choice == "B": clear_console(); view_order()
        elif choice == "C": clear_console(); cancel_order()
        elif choice == "R": clear_console(); randomized_cart()
        elif choice == "D": print("\nThank you for using our service. Goodbye!"); return
        elif choice == "M": admin_menu()
        else: print("Invalid option. Please try again.")


if __name__ == "__main__":
    main()
