# Ordering Console User Manual

## 1. Overview

Ordering Console is a terminal-based point-of-sale and order-management system. It supports:

- Customer orders from the current inventory
- Optional randomized carts
- Cash, GCash, and bank-transfer payments
- Digital order tickets and receipts
- Order search, cancellation, and status progression
- Inventory and product maintenance for administrators
- Daily sales, sales-history, and best-selling-item reports

The application stores its data in CSV files under `data/`.

## 2. Starting the application

Open a terminal in the project folder and run:

```text
python python/python_console.py
```

The application automatically compiles the Java module when needed and compiles the C++ checkout module when needed. The computer must have:

- Python 3
- A Java JDK, including `java` and `javac`
- A C++17 compiler available as `g++`

Run the command from the project folder so the application can locate `data/inventory.csv`, `data/orders.csv`, and `data/transactions.csv`.

## 3. Main menu

The main menu provides:

| Option | Function |
|---|---|
| `A` | Place a normal order |
| `B` | View an order by Order ID |
| `C` | Cancel an order by Order ID |
| `R` | Generate a randomized cart |
| `M` | Open the administrator menu |
| `D` | Exit the application |

Enter the letter shown in brackets. Inputs are not case-sensitive.

## 4. Placing an order

1. Choose `A` from the main menu.
2. Review the inventory table. Each product has a Product ID, price, stock quantity, and availability status.
3. Add an item by entering `Product ID, Quantity`, for example:

   ```text
   2, 3
   ```

4. Repeat for additional products. Adding the same product again combines its quantity in the cart.
5. Use `X` to remove an item, then enter its Product ID.
6. Use `P` to proceed to payment or `C` to cancel the order.

The system checks stock both while building the cart and immediately before saving the order. If stock is no longer sufficient, the order is not created.

### Payment options

Choose one of the following:

- **Cash – Advance Payment:** enter the amount paid. The system calculates VAT, total, and change.
- **Cash – Cash on Delivery:** the order is saved as `Pending`; payment is recorded later by an administrator when the order status is advanced.
- **GCash:** enter the payment reference ID.
- **Bank Transfer:** enter the payment reference ID.

Payment reference IDs must not be blank and must not contain commas. A 12% VAT is added to the subtotal. Successful checkout creates a transaction record except for Cash on Delivery, which is recorded when payment is collected.

After checkout, keep both the **order ticket** and **receipt**. The ticket contains the queue number used when claiming the order.

## 5. Randomized cart

1. Choose `R` from the main menu.
2. Enter the number of items to generate.
3. Review the generated cart.
4. Enter `Y` to continue to payment or `N` to cancel it.

Only products with stock greater than zero and status other than `Sold_Out` are selected. The requested quantity is capped at the total currently available stock.

## 6. Viewing and cancelling orders

### View an order

Choose `B`, then enter the Order ID. The system displays the queue number, status, payment method, reference ID, and products.

### Cancel an order

Choose `C`, then enter the Order ID. A successfully cancelled order returns its reserved quantities to inventory. Cancelled orders are excluded from sales reports.

Cancellation may fail when the order does not exist or is already in a state that cannot be cancelled.

## 7. Administrator access

Choose `M` from the main menu and enter the administrator password when prompted.

> Current default password: `Admin123*`

Change or protect this credential before using the system in a real production environment.

### Administrator menu

| Option | Function |
|---|---|
| `A` | Check all orders |
| `B` | Check inventory |
| `C` | Update order status |
| `D` | Edit stock |
| `E` | Edit product price |
| `F` | Add a product |
| `G` | Delete a product |
| `H` | Mark a product sold or available |
| `I` | Open reports |
| `J` | Return to the main menu |

### Updating order status

Enter an Order ID. The normal status sequence is:

```text
Pending -> Paid -> Delivered
```

For a Cash on Delivery order, the system first asks for the amount due and records the payment, then changes the order from `Pending` to `Paid`. Orders that are already `Delivered` or `Cancelled` cannot advance.

### Editing stock

Choose `D`, then enter `Product ID, Quantity`.

- Positive quantity adds stock, for example `4, 10`.
- Negative quantity removes stock, for example `4, -2`.
- Quantity cannot be zero or greater than the available stock when subtracting.

Enter `E` to leave the stock editor.

### Editing a product price

Choose `E`, then enter `Product ID, Price`, for example `4, 105`. Prices cannot be negative. Enter `E` to leave the editor.

### Adding a product

Choose `F`, then provide:

1. Product name
2. Price
3. Starting stock
4. Minimum stock warning level
5. Category

Names and categories must be non-empty and must not contain commas or semicolons. Product names must be unique.

### Deleting a product

Choose `G`, enter the Product ID, and confirm with `Y`. Deletion cannot be undone from the application menu, so verify the ID before confirming.

### Marking a product sold or available

Choose `H`, then enter `Product ID, S` to mark it sold or `Product ID, A` to mark it available. A manually sold product remains `Sold_Out` even if it has stock until it is marked available again.

## 8. Inventory statuses

The status is calculated from stock and the minimum-stock level:

- `Available`: stock is above the minimum level
- `Limited_Stock`: stock is at or below the minimum level but greater than zero
- `Sold_Out`: stock is zero or the product is manually marked sold

## 9. Reports

From the administrator menu, choose `I`.

### Daily Summary

Enter a date in `YYYY-MM-DD` format, or leave it blank to use the latest transaction date. The report shows transaction count, gross sales, VAT collected, and payment-method counts.

### Sales History

Shows transaction count and total sales grouped by date.

### Best-Selling Items

Shows products ranked by units sold. Transactions belonging to cancelled orders are excluded from all reports.

## 10. Data files and operational notes

The system uses these files:

- `data/inventory.csv` — product names, prices, stock, minimum stock, categories, and status
- `data/orders.csv` — order IDs, statuses, payment information, queue numbers, and products
- `data/transactions.csv` — transaction IDs, totals, VAT, payment details, and timestamps

Do not manually edit these CSV files while the application is running. Keep regular backups before bulk maintenance. If a CSV is edited manually, preserve its header and avoid commas or semicolons inside values unless the file is correctly CSV-escaped.

## 11. Troubleshooting

| Message or symptom | Recommended action |
|---|---|
| `javac was not found` | Install a Java JDK and ensure `javac` is on PATH. |
| `java was not found` | Install/configure the Java runtime and ensure `java` is on PATH. |
| `g++ was not found` | Install a C++17 compiler and ensure `g++` is on PATH. |
| Product ID not found | Reopen the inventory list; IDs are row-based and may change after additions/deletions. |
| Not enough stock | Reduce the quantity or update inventory before retrying. |
| Payment reference rejected | Enter a non-empty reference without commas. |
| Order ID not found | Check the ID on the order ticket or in the administrator order list. |
| Data appears inconsistent | Exit the application, back up the CSV files, and check that their headers and row formats are intact. |

## 12. Recommended operating procedure

1. Start the application from the project folder.
2. Check inventory before accepting orders.
3. Keep the order ticket and receipt together.
4. Record Cash on Delivery payments before marking those orders paid.
5. Mark completed orders `Delivered`.
6. Review the daily report at the end of each operating period.
7. Back up the `data` folder regularly.
