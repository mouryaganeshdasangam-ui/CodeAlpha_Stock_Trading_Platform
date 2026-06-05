import java.util.ArrayList;

/**
 * Represents the Investor/User on the platform.
 * Encapsulates the investor's details, portfolio holdings, and transaction history.
 */
public class Investor {
    private String name;
    private double balance;
    private ArrayList<Portfolio> portfolio;
    private ArrayList<Transaction> transactionHistory;

    /**
     * Constructor to initialize a new Investor.
     *
     * @param name           The name of the investor
     * @param initialBalance The starting cash balance
     */
    public Investor(String name, double initialBalance) {
        this.name = name;
        this.balance = initialBalance;
        this.portfolio = new ArrayList<>();
        this.transactionHistory = new ArrayList<>();
    }

    // Getters and Setters

    public String getName() {
        return name;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        if (balance >= 0.0) {
            this.balance = balance;
        }
    }

    public ArrayList<Portfolio> getPortfolio() {
        return portfolio;
    }

    public ArrayList<Transaction> getTransactionHistory() {
        return transactionHistory;
    }

    // Business Logic Methods

    /**
     * Checks if the investor already holds a specific stock.
     *
     * @param symbol The stock symbol to search for
     * @return The Portfolio holding if found, or null otherwise
     */
    public Portfolio getHolding(String symbol) {
        for (Portfolio holding : portfolio) {
            if (holding.getStock().getSymbol().equalsIgnoreCase(symbol)) {
                return holding;
            }
        }
        return null;
    }

    /**
     * Executes buying of a stock.
     * Validates if the investor has enough cash balance.
     *
     * @param stock    The Stock to buy
     * @param quantity The number of shares to purchase
     * @return true if buy succeeded, false if validation failed
     */
    public boolean buyStock(Stock stock, int quantity) {
        if (quantity <= 0) {
            System.out.println("Error: Quantity must be greater than zero.");
            return false;
        }

        double cost = stock.getCurrentPrice() * quantity;
        if (balance < cost) {
            System.out.printf("Error: Insufficient balance. Required: $%.2f | Available: $%.2f\n", cost, balance);
            return false;
        }

        // Deduct cash balance
        balance -= cost;

        // Check if stock is already in portfolio
        Portfolio existingHolding = getHolding(stock.getSymbol());
        if (existingHolding != null) {
            existingHolding.buyMore(quantity, stock.getCurrentPrice());
        } else {
            portfolio.add(new Portfolio(stock, quantity, stock.getCurrentPrice()));
        }

        // Add to transaction history
        transactionHistory.add(new Transaction("BUY", stock.getSymbol(), quantity, stock.getCurrentPrice()));
        System.out.printf("Success: Bought %d shares of %s (%s) at $%.2f per share.\n", 
                quantity, stock.getSymbol(), stock.getCompanyName(), stock.getCurrentPrice());
        return true;
    }

    /**
     * Executes selling of a stock.
     * Validates if the investor owns the stock and has enough shares to sell.
     *
     * @param stock    The Stock to sell
     * @param quantity The number of shares to sell
     * @return true if sell succeeded, false if validation failed
     */
    public boolean sellStock(Stock stock, int quantity) {
        if (quantity <= 0) {
            System.out.println("Error: Quantity must be greater than zero.");
            return false;
        }

        Portfolio holding = getHolding(stock.getSymbol());
        if (holding == null) {
            System.out.printf("Error: You do not own any shares of %s.\n", stock.getSymbol());
            return false;
        }

        if (holding.getQuantity() < quantity) {
            System.out.printf("Error: Insufficient shares. You own %d shares, but tried to sell %d.\n", 
                    holding.getQuantity(), quantity);
            return false;
        }

        double revenue = stock.getCurrentPrice() * quantity;
        
        // Update cash balance
        balance += revenue;

        // Update holding quantity
        holding.sellSome(quantity);

        // If all shares sold, remove holding from portfolio
        if (holding.getQuantity() == 0) {
            portfolio.remove(holding);
        }

        // Add to transaction history
        transactionHistory.add(new Transaction("SELL", stock.getSymbol(), quantity, stock.getCurrentPrice()));
        System.out.printf("Success: Sold %d shares of %s (%s) at $%.2f per share.\n", 
                quantity, stock.getSymbol(), stock.getCompanyName(), stock.getCurrentPrice());
        return true;
    }

    /**
     * Calculates the total value of all stock holdings.
     *
     * @return Total portfolio value
     */
    public double getPortfolioValue() {
        double total = 0.0;
        for (Portfolio holding : portfolio) {
            total += holding.getHoldingValue();
        }
        return total;
    }

    /**
     * Calculates total assets (Cash Balance + Portfolio Value).
     *
     * @return Total assets value
     */
    public double getTotalAssets() {
        return balance + getPortfolioValue();
    }
}
