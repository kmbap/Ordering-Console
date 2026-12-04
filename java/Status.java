public enum Status {
    Pending,
    Paid,
    Delivered,
    Cancelled;

    // Pending -> Paid -> Delivered; returns null when the order cannot move forward
    public Status next() {
        switch (this) {
            case Pending:
                return Paid;
            case Paid:
                return Delivered;
            default:
                return null;
        }
    }

    public static Status fromText(String text) {
        for (Status status : values()) {
            if (status.name().equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown order status: " + text);
    }
}