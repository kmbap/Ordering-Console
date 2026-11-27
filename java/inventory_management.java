import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.io.*;
import java.util.function.Function;
import java.util.Comparator;

public class inventory_management {
    // Text colors
    static final String RESET = "\u001B[0m";
    static final String YELLOW = "\u001B[38;5;208m";
    static final String RED = "\u001B[31m";
        
    static boolean loop = true;
    static Scanner read = new Scanner(System.in);
    static File inventory = new File("inventory.csv");

    public static void main(String[] args) throws IOException{
        try {
            do {
                menu();
                char opt = Character.toUpperCase(read.nextLine().trim().charAt(0));

                switch (opt) {
                    case 'A': // List Inventory
                        clearScreen();

                        listAllProducts();
                        break;
                    case 'B': // Check Low Stock
                        clearScreen();

                        listLowStockProducts();
                        break;
                    case 'C': // Edit Stock
                            clearScreen();

                            viewProductStock();
                            editStockMenu();
                        break;
                    case 'D': // Edit Listing
                        clearScreen();
                        
                        viewProductPrice();
                        editListingMenu();
                        break;
                    case 'E': // Exit
                        loop = false;

                        print("\nThank you for using our service. Goodbye!\n");
                        break;
                    default:
                        clearScreen();
                        println("Invalid option. Please try again.\n");
                        break;
                }
            } while(loop);
        } catch (Exception e) {
            println("\n\tAn error occurred: " + e.getMessage());
        }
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

    // Menu
    public static void menu() {
        print("Select an option:\n" +
            "\t[A] List Inventory\n" +
            "\t[B] Check Low Stock\n" +
            "\t[C] Edit Stock\n" +
            "\t[D] Edit Listing\n" +
            "\t[E] Exit\n" +
        ">>> ");
    }

    public static void editStockMenu() {
        while (true) {
            print("\nEnter Product ID and Quantity (ID, Quantity)");
            print("\n[E] Exit");
            print("\n>>> ");

            String input = read.nextLine().trim();

            if (input.equalsIgnoreCase("E")) {
                clearScreen();
                break;
            }

            editStock(input);
        }
    }

    public static void editListingMenu() {
        while (true) {
            print("\nEnter Product ID and Price (ID, Price)");
            print("\n[E] Exit");
            print("\n>>> ");

            String input = read.nextLine().trim();

            if (input.equalsIgnoreCase("E")) {
                clearScreen();
                break;
            }

            editListing(input);
        }
    }

    // Table format
    public static void printTable(
        List<String[]> rows,
        Function<String[], String> rowColor
    ) {
        if (rows == null || rows.isEmpty()) {
            println("No products found.");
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

    // View products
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

    public static void listAllProducts() {
        try {
            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            int statusCol = getColumnIndex(header, "status");
            int minStockCol = getColumnIndex(header, "min_stock");

            if (statusCol == -1) {
                println("Status column not found.");
                return;
            }

            // Remove min_stock from display
            List<Integer> columns = new ArrayList<>();

            for (int i = 0; i < header.length; i++) {
                if (i != minStockCol) {
                    columns.add(i);
                }
            }

            int[] selectedColumns = columns.stream()
                .mapToInt(Integer::intValue)
                .toArray();

            List<String[]> displayRows = selectColumns(
                rows, selectedColumns
            );

            // Status column
            int displayStatusCol = -1;

            for (int i = 0; i < columns.size(); i++) {
                if (columns.get(i) == statusCol) {
                    displayStatusCol = i;
                    break;
                }
            }

            final int finalStatusCol = displayStatusCol;

            printTable(displayRows, row -> {
                String status = normalizeStatus(row[finalStatusCol]);

                if (status.equals("limited_stock")) {
                    return YELLOW;
                }

                if (status.equals("sold_out")) {
                    return RED;
                }

                return "";
            });

        } catch (IOException e) {
            println("Error reading inventory: " + e.getMessage());
        }
    }

    public static void listLowStockProducts() {
        try {
            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            int statusCol = -1;
            int stockCol = -1;
            int minStockCol = -1;

            for (int i = 0; i < header.length; i++) {
                String column = header[i].trim();

                if (column.equalsIgnoreCase("status")) {
                    statusCol = i;
                }

                if (column.equalsIgnoreCase("stock")) {
                    stockCol = i;
                }

                if (column.equalsIgnoreCase("min_stock")) {
                    minStockCol = i;
                }
            }

            if (statusCol == -1 || stockCol == -1) {
                println("Required columns (status/stock) not found.");
                return;
            }

            // Filter low-stock products
            List<String[]> lowStock = new ArrayList<>();

            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                String status = normalizeStatus(row[statusCol]);

                if (status.equals("limited_stock") ||
                    status.equals("sold_out")) {

                    lowStock.add(row);
                }
            }

            // Sort in ascending order
            final int finalStockCol = stockCol;

            lowStock.sort(Comparator.comparingInt(
                row -> Integer.parseInt(row[finalStockCol].trim())
            ));

            // Remove min_stock from display
            List<Integer> columns = new ArrayList<>();

            for (int i = 0; i < header.length; i++) {
                if (i != minStockCol) {
                    columns.add(i);
                }
            }

            int[] selectedColumns = columns.stream()
                .mapToInt(Integer::intValue)
                .toArray();

            // Filtered products
            List<String[]> result = new ArrayList<>();
            result.add(header);
            result.addAll(lowStock);

            List<String[]> displayRows = selectColumns(
                result, selectedColumns
            );

            // Status column
            int displayStatusCol = columns.indexOf(statusCol);

            final int finalStatusCol = displayStatusCol;

            // Print table
            printTable(displayRows, row -> {
                String status = normalizeStatus(row[finalStatusCol]);

                return status.equals("sold_out") ? RED : "";
            });

        } catch (IOException e) {
            println("Error reading inventory: " + e.getMessage());
        } catch (NumberFormatException e) {
            println("Error: Invalid stock number in inventory.csv.");
        }
    }

    public static void viewProductStock() {
        try {
            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            int nameCol = getColumnIndex(header, "name");
            int stockCol = getColumnIndex(header, "stock");
            int statusCol = getColumnIndex(header, "status");

            if (nameCol == -1 || stockCol == -1 || statusCol == -1) {
                println("Required columns not found.");
                return;
            }

            // Generate IDs for rows
            List<String[]> result = new ArrayList<>();

            result.add(new String[]{"ID", "NAME", "STOCK"});

            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                result.add(new String[]{
                    String.valueOf(i),
                    row[nameCol],
                    row[stockCol]
                });
            }

            // Sort in ascending order
            result.subList(1, result.size()).sort(
                Comparator.comparingInt(
                    row -> Integer.parseInt(row[2].trim())
                )
            );

            // Print table
            printTable(result, row -> {

                int originalIndex = Integer.parseInt(row[0]);

                String status = normalizeStatus(
                    rows.get(originalIndex)[statusCol]
                );

                if (status.equals("sold_out")) {
                    return RED;
                }

                if (status.equals("limited_stock")) {
                    return YELLOW;
                }

                return "";
            });

        } catch (IOException e) {
            println("Error reading inventory: " + e.getMessage());
        } catch (NumberFormatException e) {
            println("Error: Invalid stock number in inventory.csv.");
        }
    }

    public static void viewProductPrice() {
        try {
            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            int nameCol = getColumnIndex(header, "name");
            int priceCol = getColumnIndex(header, "price");
            int statusCol = getColumnIndex(header, "status");

            if (nameCol == -1 || priceCol == -1 || statusCol == -1) {
                println("Required columns not found.");
                return;
            }

            // Generate IDs
            List<String[]> result = new ArrayList<>();

            result.add(new String[]{"ID", "NAME", "PRICE"});

            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                result.add(new String[]{
                    String.valueOf(i),
                    row[nameCol],
                    row[priceCol]
                });
            }

            // Print table
            printTable(result, row -> {

                int originalIndex = Integer.parseInt(row[0]);

                String status = normalizeStatus(
                    rows.get(originalIndex)[statusCol]
                );

                if (status.equals("sold_out")) {
                    return RED;
                }

                if (status.equals("limited_stock")) {
                    return YELLOW;
                }

                return "";
            });

        } catch (IOException e) {
            println("Error reading inventory: " + e.getMessage());
        }
    }

    // Edit functions
    public static void editStock(String input) {
        try {
            clearScreen();

            String[] parts = input.split(",", 2);

            if (parts.length != 2) {
                println("Invalid format. Use: (ID, Quantity)");
                return;
            }

            int id = Integer.parseInt(parts[0].trim());
            int quantity = Integer.parseInt(parts[1].trim());

            if (id <= 0 || quantity == 0 ||
                quantity == Integer.MIN_VALUE) {
                println("Invalid ID or quantity.");
                return;
            }

            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            // Get columns
            int nameCol = getColumnIndex(header, "name");
            int priceCol = getColumnIndex(header, "price");
            int stockCol = getColumnIndex(header, "stock");
            int minStockCol = getColumnIndex(header, "min_stock");
            int categoryCol = getColumnIndex(header, "category");
            int statusCol = getColumnIndex(header, "status");

            if (nameCol == -1 || priceCol == -1 ||
                stockCol == -1 || minStockCol == -1 ||
                categoryCol == -1 || statusCol == -1) {

                println("Required inventory columns not found.");
                return;
            }

            // Validate ID
            if (id >= rows.size()) {
                println("Product ID not found.");
                return;
            }

            // Get product row position from CSV
            String[] row = rows.get(id);

            Product product = new Product(
                row[nameCol].trim(),
                Double.parseDouble(row[priceCol].trim()),
                Integer.parseInt(row[stockCol].trim()),
                Integer.parseInt(row[minStockCol].trim()),
                row[categoryCol].trim(),
                null
            );

            // Update stock
            if (quantity > 0) {
                product.addStock(quantity);
                println("\nStock successfully added!");
                println(product.getName() + " + " + parts[1]);
            } else {
                product.subtractStock(Math.abs(quantity));
                println("\nStock successfully deducted!");
                println(product.getName() + " - " + Math.abs(quantity));

            }

            // Update CSV data
            row[stockCol] = String.valueOf(product.stock);
            row[statusCol] = product.status.toString();

            saveCSV(inventory, rows);

            viewProductStock();
        } catch (NumberFormatException e) {
            println("Invalid ID or quantity.");
        } catch (IllegalArgumentException e) {
            println("Error: " + e.getMessage());
        } catch (IOException e) {
            println("Error saving inventory: " + e.getMessage());
        }
    }

    public static void editListing(String input) {
        try {
            clearScreen();

            String[] parts = input.split(",", 2);

            if (parts.length != 2) {
                println("Invalid format. Use: ID, Price");
                return;
            }

            int id = Integer.parseInt(parts[0].trim());
            double price = Double.parseDouble(parts[1].trim());

            if (id <= 0 || price < 0 ||
                !Double.isFinite(price)) {
                println("Invalid ID or price.");
                return;
            }

            List<String[]> rows = readCSV(inventory);

            if (rows.isEmpty()) {
                println("Inventory is empty.");
                return;
            }

            String[] header = rows.get(0);

            // Get columns
            int nameCol = getColumnIndex(header, "name");
            int priceCol = getColumnIndex(header, "price");

            if (nameCol == -1 || priceCol == -1) {
                println("Required inventory columns not found.");
                return;
            }

            // Validate ID
            if (id >= rows.size()) {
                println("Product ID not found.");
                return;
            }

            // Get product row position from CSV
            String[] row = rows.get(id);

            String productName = row[nameCol].trim();
            double oldPrice = Double.parseDouble(row[priceCol].trim());

            // Update price
            row[priceCol] = String.format("%.2f", price);

            saveCSV(inventory, rows);

            println("\nPrice successfully updated!");
            println(productName + ": " +
                String.format("%.2f", oldPrice) + " -> " +
                String.format("%.2f", price));

            viewProductPrice();

        } catch (NumberFormatException e) {
            println("Invalid ID or price.");
        } catch (IOException e) {
            println("Error saving inventory: " + e.getMessage());
        }
    }
}
