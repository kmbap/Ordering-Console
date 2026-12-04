"""Random Bytes - main terminal interface (Python).

How the three languages work together:
  Python (this file)        menus, cart, randomized cart, receipts, reports
  Java   (java/*.java)      saves every inventory and order change
                            (stock, prices, products, order status, cancellations)
  C++    (cpp/pos_logic)    checkout math (subtotal, 12% VAT, change), payment validation,
                            and logging to data/transactions.csv

Python only reads the CSV files. All writes go through Java or C++.
"""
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
TRANSACTIONS_FILE = ROOT / "data" / "transactions.csv"
POS_SOURCE = ROOT / "cpp" / "pos_logic.cpp"
POS_BINARY = ROOT / "cpp" / "pos_logic.exe"
JAVA_DIR = ROOT / "java"
JAVA_BUILD = JAVA_DIR / "build"
RED = "\033[31m"
ORANGE = "\033[38;5;208m"
RESET = "\033[0m"


def clear_console():
    os.system("cls" if os.name == "nt" else "clear")


def read_csv(path):
    with path.open(newline="", encoding="utf-8") as file:
        return list(csv.DictReader(file))


# ==================== Java module ====================

def build_java():
    """Compiles java/*.java into java/build the first time, or again after a .java file changes."""
    sources = list(JAVA_DIR.glob("*.java"))
    classes = list(JAVA_BUILD.glob("*.class"))
    if classes and min(c.stat().st_mtime for c in classes) >= max(s.stat().st_mtime for s in sources):
        return True
    compiler = shutil.which("javac")
    if not compiler:
        print("Unable to build the Java module: javac was not found. Install a Java JDK.")
        return False
    JAVA_BUILD.mkdir(exist_ok=True)
    result = subprocess.run([compiler, "-d", str(JAVA_BUILD)] + [str(s) for s in sources],
                            cwd=ROOT, text=True, capture_output=True)
    if result.returncode != 0:
        print("Java build failed:\n" + result.stderr)
        return False
    return True


def run_java(class_name, *args):
    """Runs a Java command and returns its SUCCESS fields, or None after printing the error."""
    if not build_java():
        return None
    runtime = shutil.which("java")
    if not runtime:
        print("Unable to run the Java module: java was not found.")
        return None
    command = [runtime, "-cp", str(JAVA_BUILD), class_name] + [str(arg) for arg in args]
    result = subprocess.run(command, cwd=ROOT, text=True, capture_output=True)
    lines = [line for line in result.stdout.splitlines() if line.startswith(("SUCCESS|", "ERROR|"))]
    if not lines:
        print("Java module error:\n" + (result.stderr.strip() or result.stdout.strip()))
        return None
    if lines[-1].startswith("ERROR|"):
        print(lines[-1].split("|", 1)[1])
        return None
    return lines[-1].split("|")[1:]


# ==================== C++ module ====================

def build_pos():
    """Compiles cpp/pos_logic.cpp the first time, or again after the source changes."""
    if POS_BINARY.exists() and POS_BINARY.stat().st_mtime >= POS_SOURCE.stat().st_mtime:
        return True
    compiler = shutil.which("g++")
    if not compiler:
        print("Unable to build the POS module: g++ was not found.")
        return False
    command = [compiler, "-std=c++17", str(POS_SOURCE), "-o", str(POS_BINARY)]
    return subprocess.run(command, cwd=ROOT).returncode == 0


def run_checkout(order_id, subtotal, payment_method, reference_id, cash_mode=""):
    """Sends the order to the C++ POS module. Returns the totals for the receipt, or None on error."""
    if payment_method == "Cash" and cash_mode == "Cash on Delivery":
        # Nothing is paid yet, so no transaction is logged until the admin records the payment.
        return {"transaction": "N/A", "subtotal": f"{subtotal:.2f}",
                "vat": f"{subtotal * 0.12:.2f}", "total": f"{subtotal * 1.12:.2f}",
                "amount_paid": "0.00", "change": "0.00"}
    if not build_pos():
        return None
    if payment_method == "Cash" and cash_mode == "Advance":
        amount_paid = input("Amount paid: ").strip()
    else:
        amount_paid = "0"
    command = [str(POS_BINARY), str(order_id), f"{subtotal:.2f}", payment_method, amount_paid, reference_id]
    result = subprocess.run(command, cwd=ROOT, text=True, capture_output=True)
    message = result.stdout.strip() or result.stderr.strip()
    if result.returncode != 0 or not message.startswith("SUCCESS|"):
        print("\n" + message.replace("ERROR|", "").replace("|", "  "))
        return None
    values = message.split("|")
    # SUCCESS|txn|order_id|subtotal|vat|total|method|reference|amount_paid|change
    return {"transaction": values[1], "subtotal": values[3], "vat": values[4],
            "total": values[5], "amount_paid": values[8], "change": values[9]}


def print_ticket(order_id, queue_no, products, status):
    """Digital order ticket: shows the queue number used to claim the order."""
    print("\n" + "*" * 42)
    print("            RANDOM BYTES ORDER TICKET")
    print("*" * 42)
    print(f"          QUEUE NUMBER:  {queue_no}")
    print("*" * 42)
    print(f"Order ID:  {order_id}")
    print(f"Status:    {status}")
    print("Items:")
    for product, quantity in products:
        print(f"  - {product['name']} x {quantity}")
    print("*" * 42)
    print("  Wait for your queue number to be called.")
    print("*" * 42)


def print_receipt(order_id, queue_no, products, payment_method, reference_id, cash_mode, details):
    """Terminal receipt used to verify the order when claiming it."""
    print("\n" + "=" * 42)
    print("              ORDER RECEIPT")
    print("=" * 42)
    print(f"Queue Number:   {queue_no}")
    print(f"Order ID:       {order_id}")
    print(f"Transaction ID: {details['transaction']}")
    print("-" * 42)
    for product, quantity in products:
        print(f"{product['name']:<25} x {quantity:<3} {float(product['price']) * quantity:>8.2f}")
    print("-" * 42)
    print(f"Subtotal:                         {details['subtotal']:>8}")
    print(f"VAT (12%):                        {details['vat']:>8}")
    print(f"TOTAL:                            {details['total']:>8}")
    print(f"Payment:          {payment_method} {cash_mode}".rstrip())
    if payment_method != "Cash":
        print(f"Reference ID:     {reference_id}")
    print(f"Amount paid:                      {details['amount_paid']:>8}")
    print(f"Change:                           {details['change']:>8}")
    print("=" * 42)
    print("  Show this receipt and your order ticket")
    print("  when claiming your order.")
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


# ==================== Inventory display ====================

def list_inventory():
    products = read_csv(INVENTORY_FILE)
    print("\n========== INVENTORY ==========")
    print(f"{'ID':<5}{'NAME':<24}{'PRICE':>10}{'STOCK':>8}{'STATUS':>18}")
    print("-" * 65)
    for product_id, product in enumerate(products, 1):
        color = RED if product["status"] == "Sold_Out" else ORANGE if product["status"] == "Limited_Stock" else ""
        print(f"{color}{product_id:<5}{product['name']:<24}{float(product['price']):>10.2f}"
              f"{product['stock']:>8}{product['status']:>18}{RESET}")
    print("==============================\n")
    return products


# ==================== Ordering ====================

def place_order(preset_cart=None):
    products = list_inventory() if preset_cart is None else read_csv(INVENTORY_FILE)
    cart, subtotal = [], 0.0
    if preset_cart:
        # Link the randomized cart to this freshly read inventory.
        by_name = {product["name"]: product for product in products}
        for product, quantity in preset_cart[0]:
            current = by_name.get(product["name"])
            if current is None or quantity > int(current["stock"]):
                print(f"{product['name']} no longer has enough stock. Please try again.")
                return
            cart.append((current, quantity))
        subtotal = sum(float(product["price"]) * quantity for product, quantity in cart)
    while preset_cart is None:
        selection = input("Enter Product ID and Quantity (ID, Quantity)\n[X] Remove Item from Cart"
                          "\n[P] Proceed to Payment\n[C] Cancel Order\n>>> ").strip()
        if selection.upper() == "P":
            break
        if selection.upper() == "X":
            remove_id = input("Enter Product ID to remove: ").strip()
            kept = [(item, qty) for item, qty in cart
                    if not (remove_id.isdigit() and products.index(item) + 1 == int(remove_id))]
            clear_console()
            list_inventory()
            if len(kept) == len(cart):
                print("That product is not in your cart.")
            else:
                cart = kept
                subtotal = sum(float(item["price"]) * qty for item, qty in cart)
                print("Item removed from your cart.")
            print_cart(cart, subtotal)
            continue
        if selection.upper() == "C":
            clear_console()
            print("Order cancelled. Your cart was cleared.")
            return
        try:
            product_id, quantity = (int(value.strip()) for value in selection.split(","))
            if product_id <= 0:
                raise IndexError
            product = products[product_id - 1]
            if product["status"] == "Sold_Out":
                print(f"{product['name']} is sold out.")
                continue
            in_cart = sum(qty for item, qty in cart if item is product)
            if quantity <= 0 or quantity > int(product["stock"]) - in_cart:
                print(f"Not enough stock. Available for {product['name']}: {int(product['stock']) - in_cart}")
                continue
            # Same product added again: combine into one cart line
            cart = [(item, qty) for item, qty in cart if item is not product] + [(product, in_cart + quantity)]
            subtotal += float(product["price"]) * quantity
            clear_console()
            list_inventory()
            print_cart(cart, subtotal)
        except (ValueError, IndexError):
            print("Invalid Product ID or quantity.")
    if not cart:
        print("Your cart is empty.")
        return
    # Java checks stock again and gives the next Order ID
    items = ";".join(f"{products.index(product) + 1}:{quantity}" for product, quantity in cart)
    checked = run_java("order_management", "check-cart", items)
    if not checked:
        return
    order_id = int(checked[0])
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
                reference_id = str(order_id)  # Cash uses the Order ID as its reference
                break
            case "2":
                payment_method = "GCash"
                cash_mode = ""
                clear_console()
                print("\n========== GCASH PAYMENT ==========")
                print("Enter the reference ID for this payment.")
                reference_id = input("Payment Reference ID: ").strip()
                if not reference_id or "," in reference_id:
                    print("Payment Reference ID cannot be empty or contain commas.")
                    continue
                break
            case "3":
                payment_method = "Bank Transfer"
                cash_mode = ""
                clear_console()
                print("\n======= BANK TRANSFER PAYMENT =======")
                print("Enter the reference ID for this payment.")
                reference_id = input("Payment Reference ID: ").strip()
                if not reference_id or "," in reference_id:
                    print("Payment Reference ID cannot be empty or contain commas.")
                    continue
                break
            case _:
                print("Invalid payment method. Please enter 1, 2, or 3.")
    # C++ computes the totals and logs the transaction
    receipt = run_checkout(order_id, subtotal, payment_method, reference_id, cash_mode)
    if not receipt:
        return
    # Java saves the order, deducts stock, and assigns the queue number
    order_status = "Pending" if receipt["transaction"] == "N/A" else "Paid"
    saved = run_java("order_management", "create-order", order_id, payment_method,
                     "AUTO" if payment_method == "Cash" else reference_id, order_status, items)
    if not saved:
        print("The order could not be saved. Please ask the staff for help.")
        return
    queue_no = saved[1]
    print_ticket(order_id, queue_no, cart, order_status)
    print_receipt(order_id, queue_no, cart, payment_method, reference_id, cash_mode, receipt)


def randomized_cart():
    products = read_csv(INVENTORY_FILE)
    available = [product for product in products
                 if int(product["stock"]) > 0 and product["status"] != "Sold_Out"]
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


# ==================== Orders ====================

def list_orders():
    orders = read_csv(ORDERS_FILE)
    print("\n============== ORDERS ==============")
    print(f"{'ID':<8}{'QUEUE':<8}{'STATUS':<14}{'PAYMENT':<16}{'REFERENCE':<16}PRODUCTS")
    print("-" * 90)
    for order in orders:
        print(f"{order['order_id']:<8}{order.get('queue_no') or '-':<8}{order['status']:<14}"
              f"{order['payment_method']:<16}{order['reference_id']:<16}{order['products']}")
    print("=" * 90)


def view_order():
    order_id = input("\nEnter Order ID: ").strip()
    for order in read_csv(ORDERS_FILE):
        if order["order_id"] == order_id:
            print("\n========== ORDER DETAILS ==========")
            print(f"Order ID:       {order['order_id']}")
            print(f"Queue Number:   {order.get('queue_no') or '-'}")
            print(f"Status:         {order['status']}")
            print(f"Payment Method: {order['payment_method']}")
            print(f"Reference ID:   {order['reference_id']}")
            print(f"Products:       {order['products']}")
            print("===================================")
            return
    print("Order ID not found.")


def cancel_order():
    order_id = input("\nEnter Order ID: ").strip()
    result = run_java("order_management", "cancel-order", order_id)
    if result:
        print("Order successfully cancelled!")
        print(f"Stock returned: {result[1]}")


def order_subtotal(order):
    """Saved subtotal, or (for older orders) the current prices of its products."""
    if order.get("subtotal"):
        return float(order["subtotal"])
    prices = {product["name"]: float(product["price"]) for product in read_csv(INVENTORY_FILE)}
    total = 0.0
    for item in order["products"].strip("{}").split(";"):
        name, _, quantity = item.strip().rpartition(" x ")
        if not name:
            name, quantity = item.strip(), "1"
        total += prices.get(name, 0.0) * int(quantity)
    return total


def update_order_status():
    order_id = input("Enter Order ID: ").strip()
    order = next((row for row in read_csv(ORDERS_FILE) if row["order_id"] == order_id), None)
    if not order:
        print("Order ID not found.")
        return
    logged = TRANSACTIONS_FILE.exists() and any(
        row["order_id"] == order_id for row in read_csv(TRANSACTIONS_FILE))
    if order["status"].lower() == "pending" and order["payment_method"] == "Cash" and not logged:
        # Cash on Delivery: record the payment in C++ before marking the order Paid
        subtotal = order_subtotal(order)
        print(f"\nCash on Delivery - amount due: {subtotal * 1.12:.2f} (VAT included)")
        receipt = run_checkout(order_id, subtotal, "Cash", order["reference_id"], "Advance")
        if not receipt:
            return
        print(f"Payment recorded. Transaction {receipt['transaction']}, change: {receipt['change']}")
    result = run_java("order_management", "update-status", order_id)
    if result:
        print(f"Order status successfully updated: {result[1]} -> {result[2]}.")


# ==================== Reports ====================

def valid_transactions():
    """Transactions whose order was not cancelled."""
    rows = read_csv(TRANSACTIONS_FILE) if TRANSACTIONS_FILE.exists() else []
    cancelled = {order["order_id"] for order in read_csv(ORDERS_FILE) if order["status"].lower() == "cancelled"}
    return [row for row in rows if row["order_id"] not in cancelled]


def report_daily():
    rows = valid_transactions()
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
    rows = valid_transactions()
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
    transactions = valid_transactions()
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


# ==================== Inventory management (admin) ====================

def edit_stock():
    while True:
        list_inventory()
        value = input("Enter Product ID and Quantity, e.g. 4, -2 (E to exit): ").strip()
        if value.upper() == "E":
            clear_console()
            return
        clear_console()
        parts = [item.strip() for item in value.split(",")]
        if len(parts) != 2:
            print("Invalid format. Use: ID, Quantity")
            continue
        result = run_java("inventory_management", "edit-stock", *parts)
        if result:
            print(f"Stock updated: {result[0]} now has {result[1]} ({result[2]}).")


def edit_listing():
    while True:
        list_inventory()
        value = input("Enter Product ID and Price, e.g. 4, 105 (E to exit): ").strip()
        if value.upper() == "E":
            clear_console()
            return
        clear_console()
        parts = [item.strip() for item in value.split(",")]
        if len(parts) != 2:
            print("Invalid format. Use: ID, Price")
            continue
        result = run_java("inventory_management", "edit-price", *parts)
        if result:
            print(f"Price updated: {result[0]} {result[1]} -> {result[2]}.")


def add_product():
    print("\n========== ADD PRODUCT ==========")
    name = input("Product name: ").strip()
    price = input("Price: ").strip()
    stock = input("Starting stock: ").strip()
    min_stock = input("Minimum stock (low-stock warning level): ").strip()
    category = input("Category: ").strip()
    result = run_java("inventory_management", "add-product", name, price, stock, min_stock, category)
    if result:
        print(f"Product added: [{result[0]}] {result[1]} ({result[2]}).")


def delete_product():
    list_inventory()
    product_id = input("Enter Product ID to delete (E to exit): ").strip()
    if product_id.upper() == "E":
        clear_console()
        return
    confirm = input(f"Delete product {product_id}? This cannot be undone. [Y] Yes / [N] No: ").strip().upper()
    if confirm != "Y":
        print("Delete cancelled.")
        return
    result = run_java("inventory_management", "delete-product", product_id)
    if result:
        print(f"{result[0]} was removed from the inventory.")


def mark_availability():
    while True:
        list_inventory()
        value = input("Enter Product ID and S (Sold) or A (Available), e.g. 2, S (E to exit): ").strip()
        if value.upper() == "E":
            clear_console()
            return
        clear_console()
        parts = [item.strip() for item in value.split(",")]
        if len(parts) != 2 or parts[1].upper() not in ("S", "A"):
            print("Invalid format. Use: ID, S or ID, A")
            continue
        command = "mark-sold" if parts[1].upper() == "S" else "mark-available"
        result = run_java("inventory_management", command, parts[0])
        if result:
            print(f"{result[0]} is now {result[1]}.")


# ==================== Menus ====================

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


def admin_menu():
    if input("\nEnter admin password: ") != "Admin123*":
        print("Invalid password. Access denied.")
        input("Press Enter to continue...")
        clear_console()
        return
    clear_console()
    actions = {
        "A": list_orders, "B": list_inventory, "C": update_order_status,
        "D": edit_stock, "E": edit_listing, "F": add_product,
        "G": delete_product, "H": mark_availability, "I": reports_menu,
    }
    while True:
        print("\nSelect an option:\n\t[A] Check Orders\n\t[B] Check Inventory\n\t[C] Update Order Status"
              "\n\t[D] Edit Stock\n\t[E] Edit Listing\n\t[F] Add Product\n\t[G] Delete Product"
              "\n\t[H] Mark Sold/Available\n\t[I] Reports\n\t[J] Exit")
        choice = input(">>> ").strip().upper()
        if choice == "J":
            clear_console()
            return
        if choice in actions:
            if choice != "C":
                clear_console()
            actions[choice]()
        else:
            print("Invalid option. Please try again.")


def main():
    while True:
        print("\nSelect an option:\n\t[A] Place Order\n\t[B] View Order\n\t[C] Cancel Order"
              "\n\t[R] Randomized Cart\n\t[D] Exit\n\t[M] Admin")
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