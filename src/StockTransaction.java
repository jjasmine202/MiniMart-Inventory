import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Stores one inventory or sales transaction.
 */
public class StockTransaction {
    private final String type;
    private final String productId;
    private final int quantity;
    private final LocalDateTime timestamp;

    public StockTransaction(String type, String productId, int quantity,
                            LocalDateTime timestamp) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Transaction type cannot be blank.");
        }
        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Product ID cannot be blank.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }

        this.type = type.trim();
        this.productId = productId.trim();
        this.quantity = quantity;
        this.timestamp = (timestamp == null) ? LocalDateTime.now() : timestamp;
    }

    public String getType() {
        return type;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return String.format("%-10s | Product: %-8s | Quantity: %-5d | %s",
                type, productId, quantity, timestamp.format(formatter));
    }
}
