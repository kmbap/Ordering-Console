import java.util.LinkedList;

public class Order {
    private int order_id;                   // 1
    private Status status;                  // Pending
    private PaymentMethod payment_method;   // Cash
    private String reference_id;            // 1234567890
    private String order_date = "";         // 2026-12-04
    private String queue_no = "";           // Q-001
    private LinkedList<Product> products = new LinkedList<Product>();
    private LinkedList<Integer> quantities = new LinkedList<Integer>();

    public Order(int order_id, Status status, PaymentMethod payment_method, String reference_id) {
        this.order_id = order_id;
        this.status = status == null ? Status.Pending : status;
        this.payment_method = payment_method;
        this.reference_id = reference_id;
    }

    public void addProduct(Product product) {
        addProduct(product, 1);
    }

    public void addProduct(Product product, int quantity) {
        products.add(product);
        quantities.add(quantity);
    }

    public String getOrderInfo() {
        return "Order ID: " + order_id +
                "\nQueue No: " + queue_no +
                "\nReference ID: " + reference_id +
                "\nStatus: " + status +
                "\nPayment Method: " + payment_method;
    }

    // Format stored in orders.csv, e.g. {Egg Pie x 2; Iced Coffee x 1}
    public String getProductList() {
        StringBuilder list = new StringBuilder("{");
        for (int i = 0; i < products.size(); i++) {
            if (i > 0) {
                list.append("; ");
            }
            list.append(products.get(i).getName()).append(" x ").append(quantities.get(i));
        }
        return list.append("}").toString();
    }

    public double getSubtotal() {
        double subtotal = 0;
        for (int i = 0; i < products.size(); i++) {
            subtotal += products.get(i).price * quantities.get(i);
        }
        return subtotal;
    }

    public LinkedList<Product> getProducts() {
        return products;
    }

    public int getOrderId() {
        return order_id;
    }

    public Status getStatus() {
        return status;
    }

    public PaymentMethod getPaymentMethod() {
        return payment_method;
    }

    public String getReferenceId() {
        return reference_id;
    }

    public String getQueueNo() {
        return queue_no;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setSchedule(String order_date, String queue_no) {
        this.order_date = order_date;
        this.queue_no = queue_no;
    }

    public String getOrderDate() {
        return order_date;
    }
}