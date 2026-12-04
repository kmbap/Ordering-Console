import java.io.*;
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
        try {
            new ProcessBuilder("cmd", "/c", "cls")
                .inheritIO()
                .start()
                .waitFor();
        } catch (Exception e) {
            System.out.println("\n".repeat(50));
        }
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
            List<String[]> rows = readCSV(orders);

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
            String orderId;
            String newStatus = "";

            // Check if input contains a comma (manual cancellation)
            String[] parts = input.split(",", 2);

            if (parts.length == 2) {
                orderId = parts[0].trim();

                char status = Character.toUpperCase(
                    parts[1].trim().charAt(0)
                );

                if (status != 'C') {
                    println("\nOnly cancellation (C) is allowed in ID, Status format.");
                    return;
                }

                newStatus = "Cancelled";

            } else {
                orderId = input.trim();
            }

            int id = Integer.parseInt(orderId);

            if (id <= 0) {
                println("\nInvalid Order ID.");
                return;
            }

            List<String[]> rows = readCSV(orders);

            if (rows.isEmpty()) {
                println("\nOrders are empty.");
                return;
            }

            String[] header = rows.get(0);

            int orderIdCol = getColumnIndex(header, "ORDER_ID");
            int statusCol = getColumnIndex(header, "STATUS");

            if (orderIdCol == -1 || statusCol == -1) {
                println("\nRequired columns not found.");
                return;
            }

            // Find order
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                if (row[orderIdCol].trim().equals(orderId)) {

                    String oldStatus = normalizeStatus(row[statusCol]);

                    // Automatically progress status
                    if (newStatus.isEmpty()) {
                        switch (oldStatus) {
                            case "pending":
                                newStatus = "Paid";
                                break;

                            case "paid":
                                newStatus = "Delivered";
                                break;

                            case "delivered":
                                println("\nOrder is already delivered.");
                                return;

                            case "cancelled":
                                println("\nCancelled orders cannot be updated.");
                                return;

                            default:
                                println("\nInvalid current order status.");
                                return;
                        }
                    } else if (oldStatus.equals("cancelled") ||
                            oldStatus.equals("delivered")) {
                        println("\nThis order cannot be cancelled.");
                        return;
                    }

                    // Update status
                    row[statusCol] = newStatus;

                    // Save changes
                    saveCSV(orders, rows);

                    println("\nOrder status successfully updated!");
                    println("\tOrder ID: " + id);
                    println("\tStatus: " + row[statusCol]);

                    listAllOrders();
                    return;
                }
            }

            println("Order ID not found.");

        } catch (NumberFormatException e) {
            println("Invalid Order ID.");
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

            List<String[]> rows = readCSV(orders);

            if (rows.isEmpty()) {
                println("\nOrders are empty.");
                return;
            }

            String[] header = rows.get(0);

            // Identify columns
            int orderIdCol = getColumnIndex(header, "order_id");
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

            if (orderId.isEmpty()) {
                println("\nInvalid Order ID.");
                return;
            }

            List<String[]> rows = readCSV(orders);

            if (rows.isEmpty()) {
                println("\nOrders are empty.");
                return;
            }

            String[] header = rows.get(0);

            // Identify columns
            int orderIdCol = getColumnIndex(header, "order_id");
            int statusCol = getColumnIndex(header, "status");

            if (orderIdCol == -1 || statusCol == -1) {
                println("\nRequired order columns not found.");
                return;
            }

            boolean found = false;

            // Find order
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                if (row[orderIdCol].trim().equals(orderId)) {
                    found = true;

                    String status = normalizeStatus(row[statusCol]);

                    // Only pending orders can be cancelled
                    if (!status.equals("pending")) {
                        println("\nOrder cannot be cancelled.");
                        println("\tCurrent status: " + row[statusCol]);
                        return;
                    }

                    // Update status
                    row[statusCol] = "Cancelled";

                    // Save changes
                    saveCSV(orders, rows);

                    println("\nOrder successfully cancelled!");
                    println("Order ID: " + orderId);
                    println("Status: Pending -> Cancelled\n");

                    break;
                }
            }

            if (!found) {
                println("\nOrder ID not found.");
            }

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
            if (paymentMethod.equals("GCash") ||
                paymentMethod.equals("Bank Transfer")) {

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

            // Read CSV files
            File inventoryFile = new File("data/inventory.csv");

            List<String[]> inventoryRows = readCSV(inventoryFile);
            List<String[]> orderRows = readCSV(orders);

            if (inventoryRows.isEmpty() || orderRows.isEmpty()) {
                println("Inventory or orders file is empty.");
                return;
            }

            String[] invHeader = inventoryRows.get(0);
            String[] orderHeader = orderRows.get(0);

            // Inventory columns
            int nameCol = getColumnIndex(invHeader, "name");
            int stockCol = getColumnIndex(invHeader, "stock");
            int minStockCol = getColumnIndex(invHeader, "min_stock");
            int statusCol = getColumnIndex(invHeader, "status");

            // Order columns
            int orderIdCol = getColumnIndex(orderHeader, "order_id");
            int orderStatusCol = getColumnIndex(orderHeader, "status");
            int paymentCol = getColumnIndex(orderHeader, "payment_method");
            int referenceCol = getColumnIndex(orderHeader, "reference_id");
            int productsCol = getColumnIndex(orderHeader, "products");

            if (nameCol == -1 || stockCol == -1 ||
                minStockCol == -1 || statusCol == -1 ||
                orderIdCol == -1 || orderStatusCol == -1 ||
                paymentCol == -1 || referenceCol == -1 ||
                productsCol == -1) {

                println("Required CSV columns not found.");
                return;
            }

            // Step 4: Validate stock
            for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                int id = item.getKey();

                if (id <= 0 || id >= inventoryRows.size()) {
                    println("Invalid product ID: " + id);
                    return;
                }

                int stock = Integer.parseInt(
                    inventoryRows.get(id)[stockCol].trim()
                );

                if (item.getValue() > stock) {
                    println("Insufficient stock for: " +
                        inventoryRows.get(id)[nameCol]);

                    println("Please review your cart.");
                    return;
                }
            }

            // Step 5: Generate Order ID
            int orderId = 1000;

            for (int i = 1; i < orderRows.size(); i++) {
                int existingId = Integer.parseInt(
                    orderRows.get(i)[orderIdCol].trim()
                );

                orderId = Math.max(orderId, existingId + 1);
            }

            // Step 6: Prepare product listing and deduct stock
            StringBuilder productList = new StringBuilder("{");
            boolean first = true;

            for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                int id = item.getKey();
                int quantity = item.getValue();

                String[] row = inventoryRows.get(id);

                if (!first) {
                    productList.append("; ");
                }

                productList.append(row[nameCol].trim())
                        .append(" x ")
                        .append(quantity);

                first = false;

                int newStock = Integer.parseInt(
                    row[stockCol].trim()
                ) - quantity;

                row[stockCol] = String.valueOf(newStock);

                int minStock = Integer.parseInt(
                    row[minStockCol].trim()
                );

                if (newStock == 0) {
                    row[statusCol] = "Sold_Out";
                } else if (newStock <= minStock) {
                    row[statusCol] = "Limited_Stock";
                } else {
                    row[statusCol] = "Available";
                }
            }

            productList.append("}");

            // Step 7: Create order record
            String[] newOrder = new String[orderHeader.length];

            newOrder[orderIdCol] = String.valueOf(orderId);
            newOrder[orderStatusCol] = "Pending";
            newOrder[paymentCol] = paymentMethod;
            newOrder[referenceCol] = newOrder[referenceCol] = referenceId; 
            newOrder[productsCol] = productList.toString();

            orderRows.add(newOrder);

            // Cash uses Order ID as reference
            if (paymentMethod.equals("Cash")) {
                referenceId = String.valueOf(orderId);
            }

            // Step 8: Save order and inventory
            saveCSV(orders, orderRows);
            saveCSV(inventoryFile, inventoryRows);

            // Step 9: Display final confirmation
            println("\n========== ORDER CONFIRMED ==========");
            println("Order ID: " + orderId);
            println("Products: " + productList);
            println("Payment Method: " + paymentMethod);
            println("Reference ID: " + referenceId);
            println("Status: Pending");
            println("=====================================");
            println("Thank you for your order!");

            cart.clear();

        } catch (IOException e) {
            println("Error saving order: " + e.getMessage());
        } catch (NumberFormatException e) {
            println("Invalid numerical value in CSV.");
        }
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
