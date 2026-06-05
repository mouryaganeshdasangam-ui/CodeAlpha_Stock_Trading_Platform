/**
 * Represents a Stock holding (owned shares) in a user's portfolio.
 * Demonstrates the concept of Composition (Portfolio is composed of a Stock and a quantity).
 */
public class Portfolio {
    private Stock stock;
    private int quantity;
    private double averageBuyPrice;

    /**
     * Constructor for a new portfolio holding.
     *
     * @param stock           The Stock object
     * @param quantity        The quantity of shares purchased
     * @param averageBuyPrice The purchase price per share
     */
    public Portfolio(Stock stock, int quantity, double averageBuyPrice) {
        this.stock = stock;
        this.quantity = quantity;
        this.averageBuyPrice = averageBuyPrice;
    }

    // Getters and Setters

    public Stock getStock() {
        return stock;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getAverageBuyPrice() {
        return averageBuyPrice;
    }

    public void setAverageBuyPrice(double averageBuyPrice) {
        this.averageBuyPrice = averageBuyPrice;
    }

    // Business Logic Methods

    /**
     * Calculates the total value of this holding based on the stock's current price.
     *
     * @return The current value of the holding
     */
    public double getHoldingValue() {
        return this.quantity * stock.getCurrentPrice();
    }

    /**
     * Calculates the total investment cost for this holding.
     *
     * @return The cost basis of the holding
     */
    public double getTotalCost() {
        return this.quantity * this.averageBuyPrice;
    }

    /**
     * Calculates the profit or loss of this holding.
     *
     * @return The total profit/loss (positive or negative)
     */
    public double getProfitLoss() {
        return getHoldingValue() - getTotalCost();
    }

    /**
     * Calculates the profit or loss percentage.
     *
     * @return The profit/loss percentage
     */
    public double getProfitLossPercentage() {
        if (getTotalCost() == 0.0) {
            return 0.0;
        }
        return (getProfitLoss() / getTotalCost()) * 100.0;
    }

    /**
     * Adjusts the quantity and average buy price when buying additional shares.
     * Formula: New Average Price = (Old Cost + New Cost) / Total Quantity
     *
     * @param additionalQty The additional quantity purchased
     * @param buyPrice      The purchase price per share
     */
    public void buyMore(int additionalQty, double buyPrice) {
        double currentCost = this.quantity * this.averageBuyPrice;
        double additionalCost = additionalQty * buyPrice;
        
        this.quantity += additionalQty;
        this.averageBuyPrice = (currentCost + additionalCost) / this.quantity;
    }

    /**
     * Reduces the quantity of shares when selling.
     *
     * @param sellQty The quantity of shares sold
     */
    public void sellSome(int sellQty) {
        if (sellQty <= this.quantity) {
            this.quantity -= sellQty;
        }
    }

    @Override
    public String toString() {
        double currentPrice = stock.getCurrentPrice();
        double value = getHoldingValue();
        double pl = getProfitLoss();
        double plPct = getProfitLossPercentage();
        String plSign = pl >= 0.0 ? "+" : "";

        return String.format("%-6s | %-25s | %8d | $%8.2f | $%8.2f | $%8.2f | %s$%7.2f (%s%.2f%%)",
                stock.getSymbol(),
                stock.getCompanyName(),
                quantity,
                averageBuyPrice,
                currentPrice,
                value,
                plSign, pl,
                plSign, plPct);
    }
}
