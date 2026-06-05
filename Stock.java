/**
 * Represents a Stock in the market.
 * This class demonstrates the OOP concept of Encapsulation by keeping fields private 
 * and providing public getter and setter methods to access and modify them.
 */
public class Stock {
    // Encapsulated fields
    private String symbol;
    private String companyName;
    private double currentPrice;
    private double previousPrice;

    /**
     * Constructor to initialize a Stock.
     *
     * @param symbol      The unique ticker symbol (e.g., AAPL)
     * @param companyName The full company name (e.g., Apple Inc.)
     * @param startPrice  The initial price of the stock
     */
    public Stock(String symbol, String companyName, double startPrice) {
        this.symbol = symbol.toUpperCase();
        this.companyName = companyName;
        this.currentPrice = startPrice;
        this.previousPrice = startPrice;
    }

    // Getter and Setter methods (Encapsulation)

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol.toUpperCase();
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public double getPreviousPrice() {
        return previousPrice;
    }

    public void setPreviousPrice(double previousPrice) {
        this.previousPrice = previousPrice;
    }

    /**
     * Updates the current price of the stock.
     * Prevents setting a price less than or equal to zero.
     * Also updates previous price to the old price.
     *
     * @param currentPrice The new price of the stock
     */
    public void setCurrentPrice(double currentPrice) {
        if (currentPrice > 0.0) {
            this.previousPrice = this.currentPrice;
            this.currentPrice = currentPrice;
        }
    }

    /**
     * Helper method to simulate a price change based on a percentage.
     * 
     * @param percentageChange The percentage change (e.g., 0.05 for +5%, -0.03 for -3%)
     */
    public void simulatePriceChange(double percentageChange) {
        this.previousPrice = this.currentPrice;
        double priceDiff = this.currentPrice * percentageChange;
        double newPrice = this.currentPrice + priceDiff;
        
        // Ensure price doesn't drop to 0 or negative
        if (newPrice < 0.01) {
            newPrice = 0.01;
        }
        
        this.currentPrice = newPrice;
    }

    /**
     * Calculates the percentage change from previousPrice to currentPrice.
     *
     * @return Percentage change
     */
    public double getPriceChangePercentage() {
        if (previousPrice == 0.0) {
            return 0.0;
        }
        return ((currentPrice - previousPrice) / previousPrice) * 100.0;
    }

    @Override
    public String toString() {
        return String.format("%-6s | %-25s | $%8.2f", symbol, companyName, currentPrice);
    }
}
