class Product {
    public String name;         // Egg pie
    public double price;        // 35.00
    public int stock;           // 36
    public int min_stock;       // 10
    public String category;     // Pastry
    public Availability status; // Available
    public boolean markedSold;  // true when an admin manually marks the item as Sold

    public Product(String name, double price, int stock, int min_stock, String category, Availability status) {
        this(name, price, stock, min_stock, category, status, false);
    }

    public Product(String name, double price, int stock, int min_stock, String category,
                   Availability status, boolean markedSold) {
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.min_stock = min_stock;
        this.category = category;
        this.markedSold = markedSold;
        this.status = status == null ? Availability.Available : status;
        updateStatus();
    }

    public String getName() {
        return name;
    }

    public String getProductInfo() {
        return "Name: " + name +
                "\nPrice: " + price +
                "\nStock: " + stock +
                "\nCategory: " + category +
                "\nStatus: " + status;
    }

    public void updateStatus() {
        if (markedSold || stock == 0) {
            status = Availability.Sold_Out;
        } else if (stock <= min_stock) {
            status = Availability.Limited_Stock;
        } else {
            status = Availability.Available;
        }
    }

    public void markSold() {
        markedSold = true;
        updateStatus();
    }

    public void markAvailable() {
        markedSold = false;
        updateStatus();
    }

    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        stock += quantity;
        updateStatus();
    }

    public void subtractStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        if (quantity > stock) {
            throw new IllegalArgumentException("Insufficient stock for " + name + ".");
        }

        stock -= quantity;
        updateStatus();
    }
}