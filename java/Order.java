import java.util.LinkedList;

public class Order {
    private int order_id;                   // 1
    private Status status;                  // Pending
    private PaymentMethod payment_method;   // Cash
    private String reference_id;            // 1234567890
    private LinkedList<Product> products = new LinkedList<Product>();

    public Order(int order_id, Status status, PaymentMethod payment_method, String reference_id) {
        this.order_id = order_id;
        this.status = status == null ? Status.Pending : status;
        this.payment_method = payment_method;
        this.reference_id = reference_id;
    }

    public void addProduct(Product product) {
        products.add(product);
    }

    public String getOrderInfo() {
        return "Order ID: " + order_id +
                "\nReference ID: " + reference_id +
                "\nStatus: " + status +
                "\nPayment Method: " + payment_method;
    }

    public LinkedList<Product> getProducts() {
        return products;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
