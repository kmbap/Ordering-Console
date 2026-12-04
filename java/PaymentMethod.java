public enum PaymentMethod {
    Cash("Cash"),
    GCash("GCash"),
    Maya("Maya"),
    Bank_Transfer("Bank Transfer");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static PaymentMethod fromLabel(String text) {
        for (PaymentMethod method : values()) {
            if (method.label.equalsIgnoreCase(text.trim()) || method.name().equalsIgnoreCase(text.trim())) {
                return method;
            }
        }
        throw new IllegalArgumentException("Unsupported payment method: " + text);
    }

    @Override
    public String toString() {
        return label;
    }
}