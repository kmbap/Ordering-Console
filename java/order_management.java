import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.*;

public class order_management {
    // Text colors
    static final String RESET = "\u001B[0m";
    static final String ORANGE = "\u001B[38;5;208m";
    static final String GREEN = "\u001B[32m";
    static final String RED = "\u001B[31m";

    static boolean loop = true;
    static Scanner read = new Scanner(System.in);
    static File orders = new File("data/orders.csv");
    
    public static void main(String[] args) {
        // Command mode: python_console.py calls this class with arguments
        if (args.length > 0) {
            System.exit(runCommand(args));
        }

        do {
            menu(false);
            char opt = Character.toUpperCase(read.next().charAt(0));

            switch (opt) {
                case 'A': // Place Order
                    clearScreen();
                    placeOrderMenu();
                    break;
                case 'B': // View Order
                    print("\nEnter Order ID: ");
                    String viewId = read.next();

                    viewOrder(viewId);
                    break;
                case 'C': // Cancel Order
                    print("\nEnter Order ID: ");
                    String cancelId = read.next();

                    cancelOrder(cancelId);

                    break;
                case 'D': // Exit
                    loop = false;

                    break;
                case 'M':
                    print("\nEnter admin password: ");

                    boolean isAdmin = authPassword.test(read.next());

                    clearScreen();

                    if (isAdmin) {
                        adminMenu();
                    } else {
                        println("Invalid password. Access denied.\n");
                    }

                    break;
                default:
                    clearScreen();
                    println("Invalid option. Please try again.");
                    break;
            }
        } while(loop);
    }

    // String functions
    static void println(Object msg) {
        System.out.println(msg);
    }

    static void print(Object msg) {
        System.out.print(msg);
    }

    static void printf(String format, Object... args) {
        System.out.printf(format, args);
    }
    
    // Save function
    public static void saveCSV(File file, List<String[]> rows)
        throws IOException {

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {

            for (String[] row : rows) {
                bw.write(String.join(",", row));
                bw.newLine();
            }
        }
    }

    // Console functions
    static void clearScreen() {
        inventory_management.clearScreen();
    }

    // Admin Authentication
    static Predicate<String> authPassword = password -> password.equals("Admin123*");   

    // Menu
    public static void menu(boolean loggedIn) {
        if (loggedIn) {
            print("Select an option:\n" +
                "\t[A] Check Orders\n" +
                "\t[B] Check Inventory\n" +
                "\t[C] Update Order Status\n" +
                "\t[D] Exit\n" +
            ">>> ");
        } else {
            print("Select an option:\n" +
            "\t[A] Place Order\n" +
            "\t[B] View Order\n" +
            "\t[C] Cancel Order\n" +
            "\t[D] Exit\n" +
        ">>> ");
        }
    }

    public static void adminMenu() {
        boolean adminLoop = true;

        while (adminLoop) {
            menu(true);

            char opt = Character.toUpperCase(read.next().charAt(0));
            read.nextLine();

            switch (opt) {
                case 'A': // Check Orders
                    clearScreen();
                    listAllOrders();
                    break;

                case 'B': // Check Inventory
                    clearScreen();
                    inventory_management.listAllProducts();
                    break;

                case 'C': // Update Order Status
                    clearScreen();
                    listAllOrders();
                    updateStatusMenu();
                    break;

                case 'D': // Exit Admin Menu
                    adminLoop = false;
                    clearScreen();
                    break;

                default:
                    clearScreen();
                    println("Invalid option. Please try again.\n");
                    break;
            }
        }
    }
    
    public static void updateStatusMenu() {
        while (true) {
            print("\nEnter Order ID to update:\n" +
                "\t[ID, C] Cancel Order\n" +
                "\t[E] Exit\n" +
            ">>> ");

            String input = read.nextLine().trim();

            if (input.equalsIgnoreCase("E")) {
                clearScreen();
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            updateStatus(input);
        }
    }

    public static void placeOrderMenu() {
        Map<Integer, Integer> cart = new LinkedHashMap<>();

        while (true) {
            clearScreen();

            println("========== PLACE ORDER ==========");

            // Display available products
            inventory_management.viewProductStock();

            // Display temporary cart
            displayCart(cart);

            print("\nEnter Product ID and Quantity (ID, Qty)");
            print("\n[C] Cancel Order");
            print("\n[O] Confirm Order");
            print("\n>>> ");

            String input = read.nextLine().trim();

            if (input.equalsIgnoreCase("C")) {
                cart.clear();
                println("\nOrder cancelled. Cart cleared.");
                return;
            }

            if (input.equalsIgnoreCase("O")) {
                if (cart.isEmpty()) {
                    println("\nYour cart is empty.");
                    continue;
                }

                checkoutOrder(cart);
                return;
            }

            addToCart(input, cart);
        }
    }

    // Table format
    public static void printTable(
        List<String[]> rows,
        Function<String[], String> rowColor
    ) {
        if (rows == null || rows.isEmpty()) {
            println("No orders found.");
            return;
        }

        int cols = rows.get(0).length;
        int[] widths = new int[cols];

        for (String[] row : rows) {
            for (int i = 0; i < cols; i++) {
                if (i < row.length) {
                    widths[i] = Math.max(
                        widths[i],
                        row[i].trim().length()
                    );
                }
            }
        }

        StringBuilder border = new StringBuilder();

        for (int width : widths) {
            border.append("+").append("-".repeat(width + 2));
        }

        border.append("+");

        StringBuilder fmt = new StringBuilder();

        for (int width : widths) {
            fmt.append("| %-").append(width).append("s ");
        }

        fmt.append("|");

        // Top
        println("\n" + border);

        // Header
        String[] header = rows.get(0).clone();

        for (int i = 0; i < header.length; i++) {
            header[i] = header[i].trim().toUpperCase();
        }

        printf(fmt + "%n", (Object[]) header);

        // Separator
        println(border);

        // Rows
        for (int i = 1; i < rows.size(); i++) {
            String[] row = rows.get(i);

            String color = rowColor.apply(row);

            print(color);
            printf(fmt + "%n", (Object[]) row);
            print(RESET);
        }

        // Bottom
        println(border + "\n");
    }

    public static List<String[]> readCSV(File file) throws IOException {
        List<String[]> rows = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;

            while ((line = br.readLine()) != null) {
                rows.add(line.split(",", -1));
            }
        }

        return rows;
    }

    public static String normalizeStatus(String status) {
        return status.trim()
                    .toLowerCase()
                    .replace(" ", "_")
                    .replace("-", "_");
    }

    // Order functions
    public static int getColumnIndex(String[] header, String columnName) {
        for (int i = 0; i < header.length; i++) {
            if (header[i].trim().equalsIgnoreCase(columnName)) {
                return i;
            }
        }

        return -1;
    }

    public static List<String[]> selectColumns(
        List<String[]> rows,
        int... columns
    ) {
        List<String[]> result = new ArrayList<>();

        for (String[] row : rows) {
            String[] selected = new String[columns.length];

            for (int i = 0; i < columns.length; i++) {
                selected[i] = row[columns[i]];
            }

            result.add(selected);
        }

        return result;
    }

    public static void listAllOrders() {
        try {
            List<String[]> rows = loadOrders();

            if (rows.isEmpty()) {
                println("Orders are empty.");
                return;
            }

            String[] header = rows.get(0);

            int statusCol = getColumnIndex(header, "status");

            if (statusCol == -1) {
                println("Status column not found.");
                return;
            }

            // Sort orders by status priority
            List<String[]> sortedOrders = new ArrayList<>();

            sortedOrders.add(header);

            List<String[]> orderData = new ArrayList<>(
                rows.subList(1, rows.size())
            );

            orderData.sort(Comparator.comparingInt(row -> {
                String status = normalizeStatus(row[statusCol]);

                switch (status) {
                    case "paid":
                        return 1;

                    case "pending":
                        return 2;

                    case "delivered":
                        return 3;

                    default:
                        return 4;
                }
            }));

            sortedOrders.addAll(orderData);

            // Print table with status-based highlighting
            final int finalStatusCol = statusCol;

            printTable(sortedOrders, row -> {
                String status = normalizeStatus(row[finalStatusCol]);

                switch (status) {
                    case "paid":
                        return ORANGE;

                    case "delivered":
                        return GREEN;

                    default:
                        return "";
                }
            });

        } catch (IOException e) {
            println("Error reading orders: " + e.getMessage());
        }
    }

    public static void updateStatus(String input) {
        try {
            // Check if input contains a comma (manual cancellation)
            String[] parts = input.split(",", 2);
            String orderId = parts[0].trim();

            if (parts.length == 2) {
                if (parts[1].trim().isEmpty() ||
                    Character.toUpperCase(parts[1].trim().charAt(0)) != 'C') {
                    println("\nOnly cancellation (C) is allowed in ID, Status format.");
                    return;
                }

                String restored = cancelOrderRecord(orderId);
                println("\nOrder " + orderId + " cancelled. Stock returned: " + restored);
            } else {
                // Automatically progress status
                Status[] change = advanceOrderStatus(orderId);
                println("\nOrder status successfully updated!");
                println("\tOrder ID: " + orderId);
                println("\tStatus: " + change[0] + " -> " + change[1]);
            }

            listAllOrders();
        } catch (IllegalArgumentException e) {
            println("\n" + e.getMessage());
        } catch (IOException e) {
            println("Error saving orders: " + e.getMessage());
        }
    }

        public static void viewOrder(String input) {
        try {
            clearScreen();

            String orderId = input.trim();

            if (orderId.isEmpty()) {
                println("\nInvalid Order ID.");
                return;
            }

            List<String[]> rows = loadOrders();

            if (rows.isEmpty()) {
                println("\nOrders are empty.");
                return;
            }

            String[] header = rows.get(0);

            // Identify columns
            int orderIdCol = getColumnIndex(header, "order_id");
            int queueCol = getColumnIndex(header, "queue_no");
            int statusCol = getColumnIndex(header, "status");
            int paymentCol = getColumnIndex(header, "payment_method");
            int referenceCol = getColumnIndex(header, "reference_id");
            int productsCol = getColumnIndex(header, "products");

            if (orderIdCol == -1 || statusCol == -1 ||
                paymentCol == -1 || referenceCol == -1 ||
                productsCol == -1) {

                println("\nRequired order columns not found.");
                return;
            }

            boolean found = false;

            // Find order
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                if (row[orderIdCol].trim().equals(orderId)) {
                    found = true;

                    println("\n========== ORDER DETAILS ==========");
                    println("Order ID:       " + row[orderIdCol]);
                    println("Queue Number:   " + (row[queueCol].isEmpty() ? "-" : row[queueCol]));
                    println("Status:         " + row[statusCol]);
                    println("Payment Method: " + row[paymentCol]);
                    println("Reference ID:   " + row[referenceCol]);
                    println("Products:       " + row[productsCol]);
                    println("===================================\n");

                    break;
                }
            }

            if (!found) {
                println("\nOrder ID not found.");
            }

        } catch (IOException e) {
            println("\nError reading orders: " + e.getMessage());
        }
    }
    
    public static void cancelOrder(String input) {
        try {
            String orderId = input.trim();
            String restored = cancelOrderRecord(orderId);

            println("\nOrder successfully cancelled!");
            println("Order ID: " + orderId);
            println("Status: Pending -> Cancelled");
            println("Stock returned: " + restored + "\n");
        } catch (IllegalArgumentException e) {
            println("\n" + e.getMessage());
        } catch (IOException e) {
            println("\nError saving orders: " + e.getMessage());
        }
    }

        public static void checkoutOrder(Map<Integer, Integer> cart) {
        try {
            // Step 1: Display cart before payment selection
            clearScreen();
            displayCart(cart);

            // Step 2: Select payment method
            String paymentMethod = "";
            String referenceId = "";

            while (paymentMethod.isEmpty()) {
                println("\n========== PAYMENT METHOD ==========");
                println("[1] Cash");
                println("[2] GCash");
                println("[3] Bank Transfer");
                println("[C] Cancel Checkout");
                print("Select payment method: ");

                String choice = read.nextLine().trim();

                switch (choice.toUpperCase()) {
                    case "1":
                        paymentMethod = "Cash";
                        break;

                    case "2":
                        paymentMethod = "GCash";
                        break;

                    case "3":
                        paymentMethod = "Bank Transfer";
                        break;

                    case "C":
                        println("\nCheckout cancelled.");
                        return;

                    default:
                        println("Invalid payment method. Please try again.");
                }
            }

            // Step 3: Enter payment reference
            if (!paymentMethod.equals("Cash")) {
                while (referenceId.isEmpty()) {
                    print("\nEnter Payment Reference ID: ");
                    referenceId = read.nextLine().trim();

                    if (referenceId.isEmpty()) {
                        println("Payment Reference ID cannot be empty.");
                    }
                }
            }

            // Step 3: Clear screen and display final cart
            clearScreen();
            displayCart(cart);

            // Steps 4-8: validate stock, deduct stock, save order (shared with Python)
            Order order = createOrder(
                nextOrderId(loadOrders()), paymentMethod,
                referenceId.isEmpty() ? "AUTO" : referenceId, "Pending", cart
            );

            // Step 9: Display final confirmation
            clearScreen();
            println("\n========== ORDER CONFIRMED ==========");
            println("Queue Number: " + order.getQueueNo());
            println("Order ID: " + order.getOrderId());
            println("Products: " + order.getProductList());
            println("Payment Method: " + order.getPaymentMethod());
            println("Reference ID: " + order.getReferenceId());
            println("Status: " + order.getStatus());
            println("=====================================");
            println("Thank you for your order!");

            cart.clear();

        } catch (IllegalArgumentException e) {
            println(e.getMessage());
            println("Please review your cart.");
        } catch (IOException e) {
            println("Error saving order: " + e.getMessage());
        }
    }

    // ==================== Shared order logic ====================
    // Used by the Java menus above and by Python through command mode below.

    public static List<String[]> loadOrders() throws IOException {
        List<String[]> rows = readCSV(orders);
        rows.removeIf(row -> row.length == 1 && row[0].isBlank());
        inventory_management.ensureColumns(rows,
            new String[]{"order_date", "queue_no", "subtotal"},
            new String[]{"", "", ""});
        return rows;
    }

    public static int nextOrderId(List<String[]> orderRows) {
        int orderIdCol = getColumnIndex(orderRows.get(0), "order_id");
        int orderId = 1001;

        for (int i = 1; i < orderRows.size(); i++) {
            orderId = Math.max(orderId, Integer.parseInt(orderRows.get(i)[orderIdCol].trim()) + 1);
        }

        return orderId;
    }

    static String[] findOrder(List<String[]> orderRows, String orderId) {
        int orderIdCol = getColumnIndex(orderRows.get(0), "order_id");

        for (int i = 1; i < orderRows.size(); i++) {
            if (orderRows.get(i)[orderIdCol].trim().equals(orderId.trim())) {
                return orderRows.get(i);
            }
        }

        throw new IllegalArgumentException("Order ID not found.");
    }

    // Cart format from Python: "1:2;3:1" = product 1 x 2, product 3 x 1
    static Map<Integer, Integer> parseItems(String text) {
        Map<Integer, Integer> cart = new LinkedHashMap<>();

        try {
            for (String item : text.split(";")) {
                String[] pair = item.split(":");
                int id = Integer.parseInt(pair[0].trim());
                int quantity = Integer.parseInt(pair[1].trim());

                if (quantity <= 0) {
                    throw new IllegalArgumentException("Quantity must be greater than zero.");
                }

                cart.merge(id, quantity, Integer::sum);
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            throw new IllegalArgumentException("Invalid cart format.");
        }

        return cart;
    }

    // Checks that every product exists, is not sold out, and has enough stock
    static void validateCart(List<String[]> inventoryRows, Map<Integer, Integer> cart) {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty.");
        }

        String[] header = inventoryRows.get(0);

        for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
            int id = item.getKey();

            if (id <= 0 || id >= inventoryRows.size()) {
                throw new IllegalArgumentException("Invalid product ID: " + id);
            }

            Product product = inventory_management.toProduct(header, inventoryRows.get(id));

            if (product.status == Availability.Sold_Out) {
                throw new IllegalArgumentException(product.name + " is sold out.");
            }

            if (item.getValue() > product.stock) {
                throw new IllegalArgumentException("Insufficient stock for: " + product.name);
            }
        }
    }

    public static Order createOrder(int orderId, String paymentText, String referenceId,
                                    String statusText, Map<Integer, Integer> cart) throws IOException {
        // Read CSV files
        List<String[]> inventoryRows = inventory_management.loadInventory();
        List<String[]> orderRows = loadOrders();

        // Step 4: Validate stock
        validateCart(inventoryRows, cart);

        // Step 5: Generate Order ID
        // (the ID comes from nextOrderId(); this checks that it is still free)
        if (orderId < nextOrderId(orderRows)) {
            throw new IllegalArgumentException("Order ID " + orderId + " is already used.");
        }

        PaymentMethod method = PaymentMethod.fromLabel(paymentText);
        Status status = Status.fromText(statusText);

        if (status != Status.Pending && status != Status.Paid) {
            throw new IllegalArgumentException("New orders must be Pending or Paid.");
        }

        // Cash uses Order ID as reference
        // (e-wallets need a manual reference)
        String reference = referenceId.trim();

        if (method == PaymentMethod.Cash || reference.equalsIgnoreCase("AUTO")) {
            if (method != PaymentMethod.Cash) {
                throw new IllegalArgumentException("Reference ID required for " + method + ".");
            }
            reference = String.valueOf(orderId);
        }

        if (reference.isEmpty() || reference.contains(",")) {
            throw new IllegalArgumentException("Invalid Payment Reference ID.");
        }

        Order order = new Order(orderId, status, method, reference);

        // Step 6: Prepare product listing and deduct stock
        String[] invHeader = inventoryRows.get(0);

        for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
            String[] row = inventoryRows.get(item.getKey());
            Product product = inventory_management.toProduct(invHeader, row);

            order.addProduct(product, item.getValue());
            product.subtractStock(item.getValue());
            inventory_management.saveProduct(invHeader, row, product);
        }

        // Queue number restarts every day
        String[] orderHeader = orderRows.get(0);
        int dateCol = getColumnIndex(orderHeader, "order_date");
        String today = LocalDate.now().toString();
        int queue = 1;

        for (int i = 1; i < orderRows.size(); i++) {
            if (orderRows.get(i)[dateCol].trim().equals(today)) {
                queue++;
            }
        }

        order.setSchedule(today, String.format("Q-%03d", queue));

        // Step 7: Create order record
        String[] newOrder = new String[orderHeader.length];
        Arrays.fill(newOrder, "");

        newOrder[getColumnIndex(orderHeader, "order_id")] = String.valueOf(order.getOrderId());
        newOrder[getColumnIndex(orderHeader, "status")] = order.getStatus().toString();
        newOrder[getColumnIndex(orderHeader, "payment_method")] = order.getPaymentMethod().toString();
        newOrder[getColumnIndex(orderHeader, "reference_id")] = order.getReferenceId();
        newOrder[getColumnIndex(orderHeader, "products")] = order.getProductList();
        newOrder[dateCol] = order.getOrderDate();
        newOrder[getColumnIndex(orderHeader, "queue_no")] = order.getQueueNo();
        newOrder[getColumnIndex(orderHeader, "subtotal")] = String.format("%.2f", order.getSubtotal());

        orderRows.add(newOrder);

        // Step 8: Save order and inventory
        saveCSV(orders, orderRows);
        saveCSV(inventory_management.inventory, inventoryRows);

        return order;
    }

    // Pending -> Paid -> Delivered. Returns {old status, new status}.
    public static Status[] advanceOrderStatus(String orderId) throws IOException {
        List<String[]> orderRows = loadOrders();
        String[] row = findOrder(orderRows, orderId);
        int statusCol = getColumnIndex(orderRows.get(0), "status");

        Status current = Status.fromText(row[statusCol]);
        Status next = current.next();

        if (next == null) {
            throw new IllegalArgumentException(current == Status.Cancelled
                ? "Cancelled orders cannot be updated."
                : "Order is already delivered.");
        }

        // Update status
        row[statusCol] = next.toString();

        // Save changes
        saveCSV(orders, orderRows);

        return new Status[]{current, next};
    }

    // Only Pending orders can be cancelled. Returns the stock that was put back.
    public static String cancelOrderRecord(String orderId) throws IOException {
        List<String[]> orderRows = loadOrders();
        String[] row = findOrder(orderRows, orderId);
        // Order columns
        String[] orderHeader = orderRows.get(0);
        int statusCol = getColumnIndex(orderHeader, "status");

        Status current = Status.fromText(row[statusCol]);

        // Only pending orders can be cancelled
        if (current != Status.Pending) {
            throw new IllegalArgumentException(
                "Order cannot be cancelled because it is already " + current + ".");
        }

        // Return each item's quantity to the inventory
        List<String[]> inventoryRows = inventory_management.loadInventory();
        // Inventory columns
        String[] invHeader = inventoryRows.get(0);
        int nameCol = getColumnIndex(invHeader, "name");
        List<String> restored = new ArrayList<>();

        String products = row[getColumnIndex(orderHeader, "products")].replace("{", "").replace("}", "");

        for (String item : products.split(";")) {
            item = item.trim();

            if (item.isEmpty()) {
                continue;
            }

            String name = item;
            int quantity = 1;
            int split = item.lastIndexOf(" x ");

            if (split != -1) {
                try {
                    quantity = Integer.parseInt(item.substring(split + 3).trim());
                    name = item.substring(0, split).trim();
                } catch (NumberFormatException e) {
                    name = item;
                }
            }

            for (int i = 1; i < inventoryRows.size(); i++) {
                String[] invRow = inventoryRows.get(i);

                if (invRow[nameCol].trim().equalsIgnoreCase(name)) {
                    Product product = inventory_management.toProduct(invHeader, invRow);
                    product.addStock(quantity);
                    inventory_management.saveProduct(invHeader, invRow, product);
                    restored.add(name + " x " + quantity);
                    break;
                }
            }
        }

        // Update status
        row[statusCol] = Status.Cancelled.toString();

        // Save changes
        saveCSV(orders, orderRows);
        saveCSV(inventory_management.inventory, inventoryRows);

        return restored.isEmpty() ? "none" : String.join("; ", restored);
    }

    // ==================== Command mode (called by Python) ====================
    // Output format: SUCCESS|... or ERROR|message (same style as pos_logic.cpp)

    static int runCommand(String[] args) {
        try {
            String result;

            switch (args[0]) {
                case "check-cart": {
                    validateCart(inventory_management.loadInventory(), parseItems(args[1]));
                    result = String.valueOf(nextOrderId(loadOrders()));
                    break;
                }
                case "create-order": {
                    // create-order <order_id> <payment_method> <reference|AUTO> <Pending|Paid> <items>
                    Order order = createOrder(Integer.parseInt(args[1].trim()), args[2], args[3],
                                              args[4], parseItems(args[5]));
                    result = order.getOrderId() + "|" + order.getQueueNo() + "|" +
                             order.getReferenceId() + "|" + order.getStatus() + "|" +
                             String.format("%.2f", order.getSubtotal());
                    break;
                }
                case "update-status": {
                    Status[] change = advanceOrderStatus(args[1]);
                    result = args[1].trim() + "|" + change[0] + "|" + change[1];
                    break;
                }
                case "cancel-order": {
                    result = args[1].trim() + "|" + cancelOrderRecord(args[1]);
                    break;
                }
                default:
                    throw new IllegalArgumentException("Unknown order command: " + args[0]);
            }

            println("SUCCESS|" + result);
            return 0;
        } catch (ArrayIndexOutOfBoundsException e) {
            println("ERROR|Missing arguments for " + args[0] + ".");
        } catch (IllegalArgumentException e) {
            println("ERROR|" + e.getMessage());
        } catch (IOException e) {
            println("ERROR|Could not access the data files: " + e.getMessage());
        }

        return 1;
    }

        // Cart functions
    public static void addToCart(
        String input,
        Map<Integer, Integer> cart
    ) {
        try {
            String[] parts = input.split(",", 2);

            int id = Integer.parseInt(parts[0].trim());

            int quantity = parts.length == 1
                ? 1
                : Integer.parseInt(parts[1].trim());

            if (id <= 0 || quantity <= 0) {
                println("Invalid Product ID or quantity.");
                return;
            }

            List<String[]> rows = readCSV(inventory_management.inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            int nameCol = getColumnIndex(header, "name");
            int stockCol = getColumnIndex(header, "stock");

            if (nameCol == -1 || stockCol == -1) {
                println("Required inventory columns not found.");
                return;
            }

            if (id >= rows.size()) {
                println("Product ID not found.");
                return;
            }

            String[] row = rows.get(id);

            int stock = Integer.parseInt(row[stockCol].trim());

            int currentQty = cart.getOrDefault(id, 0);

            if (quantity > stock - currentQty) {
                println("Insufficient stock!");
                println("Available stock: " + (stock - currentQty));
                return;
            }

            // Add quantity to cart
            cart.put(id, currentQty + quantity);

            println("\nProduct successfully added!");
            println(row[nameCol] + " x " + quantity);

        } catch (NumberFormatException e) {
            println("Invalid input. Use ID or ID, Quantity.");
        } catch (IOException e) {
            println("Error reading inventory: " + e.getMessage());
        }
    }

    public static void displayCart(Map<Integer, Integer> cart) {
        try {
            println("\n========== YOUR CART ==========");

            if (cart.isEmpty()) {
                println("Your cart is empty.");
                println("===============================");
                return;
            }

            List<String[]> rows = readCSV(inventory_management.inventory);
            String[] header = rows.get(0);

            int nameCol = getColumnIndex(header, "name");
            int priceCol = getColumnIndex(header, "price");

            if (nameCol == -1 || priceCol == -1) {
                println("Required inventory columns not found.");
                return;
            }

            double total = 0;

            printf("%-5s %-22s %-8s %-10s%n",
                "ID", "PRODUCT", "QTY", "SUBTOTAL");

            println("------------------------------------------------");

            for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                int id = item.getKey();
                int quantity = item.getValue();

                String[] row = rows.get(id);

                double price = Double.parseDouble(
                    row[priceCol].trim()
                );

                double subtotal = price * quantity;
                total += subtotal;

                printf("%-5d %-22s %-8d %.2f%n",
                    id,
                    row[nameCol],
                    quantity,
                    subtotal
                );
            }

            println("------------------------------------------------");
            printf("%-35s %.2f%n", "TOTAL:", total);

            println("================================");

        } catch (IOException e) {
            println("Error displaying cart: " + e.getMessage());
        }
    }
}