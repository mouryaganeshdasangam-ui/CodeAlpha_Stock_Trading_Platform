import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a historical stock transaction (buy/sell).
 * Used to maintain a log of user activities on the platform.
 */
public class Transaction {
    private LocalDateTime timestamp;
    private String type; // "BUY" or "SELL"
    private String symbol;
    private int quantity;
    private double pricePerShare;
    private double totalAmount;

    /**
     * Constructor for a Transaction.
     *
     * @param type          The transaction type ("BUY" or "SELL")
     * @param symbol        The stock symbol
     * @param quantity      The number of shares traded
     * @param pricePerShare The price per share at the time of trade
     */
    public Transaction(String type, String symbol, int quantity, double pricePerShare) {
        this.timestamp = LocalDateTime.now();
        this.type = type.toUpperCase();
        this.symbol = symbol.toUpperCase();
        this.quantity = quantity;
        this.pricePerShare = pricePerShare;
        this.totalAmount = quantity * pricePerShare;
    }

    /**
     * Constructor used when loading transaction data from a file.
     *
     * @param timestamp     The parsed timestamp of the transaction
     * @param type          The transaction type
     * @param symbol        The stock symbol
     * @param quantity      The number of shares
     * @param pricePerShare The price per share
     */
    public Transaction(LocalDateTime timestamp, String type, String symbol, int quantity, double pricePerShare) {
        this.timestamp = timestamp;
        this.type = type.toUpperCase();
        this.symbol = symbol.toUpperCase();
        this.quantity = quantity;
        this.pricePerShare = pricePerShare;
        this.totalAmount = quantity * pricePerShare;
    }

    // Getters

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getType() {
        return type;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPricePerShare() {
        return pricePerShare;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    /**
     * Helper to format the timestamp for display.
     *
     * @return Formatted date-time string
     */
    public String getFormattedTimestamp() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return timestamp.format(formatter);
    }

    @Override
    public String toString() {
        return String.format("%-19s | %-4s | %-6s | %8d | $%8.2f | $%10.2f",
                getFormattedTimestamp(),
                type,
                symbol,
                quantity,
                pricePerShare,
                totalAmount);
    }
}
