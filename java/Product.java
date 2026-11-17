class Snack {
    public String name;         // Egg pie
    public double price;        // 35.00
    public int stock;           // 36
    public int min_stock;       // 10
    public String category;     // Pastry
    public Availability status; // Available
    
    public Snack(String name, double price, int stock, int min_stock, String category, Availability status) {
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.min_stock = min_stock;
        this.category = category;
        this.status = Availability.Available;
    }

    public String getProductInfo() {
        return "Name: " + name +
                "\nPrice: " + price +
                "\nStock: " + stock +
                "\nCategory: " + category +
                "\nStatus: " + status;
    }

    public void updateStatus() {
        if (stock == 0) {
            status = Availability.Sold_Out;
        } else if (stock <= min_stock) {
            status = Availability.Limited_Stock;
        } else { 
            status = Availability.Available;
        }
    }

    public void addStock(int quantity) {
        stock += quantity;
        updateStatus();
    }

    
    public void subtractStock(int quantity) {
        stock -= quantity;
        updateStatus();
    }
}