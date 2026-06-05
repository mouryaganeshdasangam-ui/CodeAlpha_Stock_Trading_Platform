import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Random;
import java.util.Scanner;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Main Application class for the Stock Trading Platform.
 * Manages the main user loop, file persistence, price simulations,
 * and user interactions via both CLI and GUI interfaces.
 */
public class StockTradingPlatform {
    // Legacy single-file path kept for backwards-compatibility detection only
    private static final String DATA_FILE = "portfolio_data.txt";
    static ArrayList<Stock> marketStocks = new ArrayList<>();
    static Investor currentUser;
    private static final Random random = new Random();

    /** Persistence back-end — initialised in main() before any UI launches. */
    static PortfolioManager portfolioManager;

    public static void main(String[] args) {
        initializeMarketStocks();
        Scanner scanner = new Scanner(System.in);

        printHeader("WELCOME TO THE APEX STOCK TRADING PLATFORM");

        // ── Storage mode selection ────────────────────────────────────────
        System.out.println("Select Data Storage Mode:");
        System.out.println("  1. File I/O  — CSV files  [Default]");
        System.out.println("  2. SQLite Database         [requires sqlite-jdbc JAR]");
        System.out.print("Choose storage option (1-2, Default 1): ");
        String storageInput = scanner.nextLine().trim();
        PortfolioManager.StorageMode storageMode = PortfolioManager.StorageMode.FILE_IO;
        if (storageInput.equals("2")) {
            storageMode = PortfolioManager.StorageMode.SQLITE;
        }
        portfolioManager = new PortfolioManager(storageMode);
        System.out.println();

        // ── Interface mode selection ──────────────────────────────────────
        System.out.println("Select Interface Mode:");
        System.out.println("  1. Graphical User Interface (GUI) Mode  [Recommended]");
        System.out.println("  2. Command Line Interface (CLI) Mode");
        System.out.print("Choose option (1-2, Default 1): ");

        String modeInput = scanner.nextLine().trim();
        int mode = 1;
        if (!modeInput.isEmpty()) {
            try {
                mode = Integer.parseInt(modeInput);
                if (mode != 1 && mode != 2) {
                    System.out.println("Invalid choice. Defaulting to GUI Mode.");
                    mode = 1;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Defaulting to GUI Mode.");
                mode = 1;
            }
        }

        if (mode == 1) {
            // Run in Swing GUI Mode
            System.out.println("\nLaunching Graphical User Interface... Enjoy trading!");
            launchGUI();
        } else {
            // Run in CLI Mode
            System.out.println("\nInitializing console CLI Mode...");
            runCLILoop(scanner);
        }
    }

    /**
     * Initializes the default stock list in the market.
     */
    private static void initializeMarketStocks() {
        marketStocks.add(new Stock("AAPL", "Apple Inc.", 185.50));
        marketStocks.add(new Stock("MSFT", "Microsoft Corp.", 420.20));
        marketStocks.add(new Stock("GOOGL", "Alphabet Inc.", 175.80));
        marketStocks.add(new Stock("AMZN", "Amazon.com Inc.", 180.10));
        marketStocks.add(new Stock("TSLA", "Tesla Inc.", 170.30));
        marketStocks.add(new Stock("NVDA", "NVIDIA Corp.", 900.50));
        marketStocks.add(new Stock("META", "Meta Platforms Inc.", 475.40));
        marketStocks.add(new Stock("NFLX", "Netflix Inc.", 610.90));
    }

    /**
     * Launches the Swing GUI.
     */
    private static void launchGUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Load existing user or create a new one via dialogs
        if (hasSavedData()) {
            int loadChoice = JOptionPane.showConfirmDialog(null,
                    "Saved portfolio data found! Would you like to load it?",
                    "Load Saved Account",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (loadChoice == JOptionPane.YES_OPTION) {
                if (loadUserData()) {
                    // Loaded successfully
                } else {
                    JOptionPane.showMessageDialog(null, "Failed to load saved data. Creating fresh profile.");
                    createNewUserGUI();
                }
            } else {
                createNewUserGUI();
            }
        } else {
            createNewUserGUI();
        }

        // Launch JFrame on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            StockTradingPlatformGUI gui = new StockTradingPlatformGUI();
            gui.setVisible(true);
        });
    }

    /**
     * Creates a new user profile via GUI inputs.
     */
    private static void createNewUserGUI() {
        String name = "";
        while (name == null || name.trim().isEmpty()) {
            name = JOptionPane.showInputDialog(null,
                    "Enter investor name:",
                    "New Trading Profile",
                    JOptionPane.QUESTION_MESSAGE);
            if (name == null) {
                name = "Guest Investor";
                break;
            }
            if (name.trim().isEmpty()) {
                JOptionPane.showMessageDialog(null, "Name cannot be empty. Please enter a valid name.");
            }
        }

        double depositVal = 10000.0;
        String depositInput = JOptionPane.showInputDialog(null,
                "Enter initial cash deposit (Default $10,000, Minimum $100):",
                "Initial Cash Deposit",
                JOptionPane.QUESTION_MESSAGE);
        
        if (depositInput != null && !depositInput.trim().isEmpty()) {
            try {
                double parsed = Double.parseDouble(depositInput.trim());
                if (parsed >= 100.0) {
                    depositVal = parsed;
                } else {
                    JOptionPane.showMessageDialog(null, "Deposit below minimum. Defaulting to $10,000.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Invalid number format. Defaulting to $10,000.");
            }
        }

        currentUser = new Investor(name, depositVal);
        saveUserData();
        JOptionPane.showMessageDialog(null, 
                String.format("Profile created! Welcome %s with a balance of $%,.2f.", name, depositVal),
                "Profile Initialized",
                JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Execution container for the original CLI menu system.
     */
    private static void runCLILoop(Scanner scanner) {
        // Load existing user or create a new one
        if (hasSavedData()) {
            System.out.print("Saved portfolio data found! Would you like to load it? (Y/N): ");
            String choice = scanner.nextLine().trim();
            if (choice.equalsIgnoreCase("Y") || choice.isEmpty()) {
                if (loadUserData()) {
                    System.out.println("Portfolio loaded successfully!");
                } else {
                    System.out.println("Failed to load portfolio. Let's create a new one.");
                    createNewUser(scanner);
                }
            } else {
                createNewUser(scanner);
            }
        } else {
            System.out.println("No saved data found. Setting up a new trading account.");
            createNewUser(scanner);
        }

        boolean exit = false;
        while (!exit) {
            displayMenu();
            int choice = readIntInput(scanner, "Choose an option (1-9): ", 1, 9);
            System.out.println();

            switch (choice) {
                case 1:
                    simulatePriceTicks(0.015); // simulate up to 1.5% tick
                    displayMarketData();
                    break;
                case 2:
                    buyStockFlow(scanner);
                    break;
                case 3:
                    sellStockFlow(scanner);
                    break;
                case 4:
                    displayPortfolio();
                    break;
                case 5:
                    displayTransactionHistory();
                    break;
                case 6:
                    simulateMarketVolatility();
                    break;
                case 7:
                    if (saveUserData()) {
                        System.out.println("Portfolio data saved successfully ("
                                + portfolioManager.getActiveMode() + " mode).");
                    } else {
                        System.out.println("Error: Failed to save portfolio data.");
                    }
                    break;
                case 8:
                    portfolioManager.printStorageInfo();
                    break;
                case 9:
                    System.out.print("Would you like to save before exiting? (Y/N): ");
                    String saveChoice = scanner.nextLine().trim();
                    if (saveChoice.equalsIgnoreCase("Y") || saveChoice.isEmpty()) {
                        saveUserData();
                        System.out.println("Data saved. Thank you for using Apex Stock Trading!");
                    } else {
                        System.out.println("Exiting without saving. Thank you for using Apex Stock Trading!");
                    }
                    exit = true;
                    break;
            }
            if (!exit) {
                System.out.print("\nPress Enter to return to the Main Menu...");
                scanner.nextLine();
            }
        }
        scanner.close();
    }

    /**
     * Creates a new user profile by asking for the user's name and initial deposit.
     */
    private static void createNewUser(Scanner scanner) {
        System.out.println("\n--- Create New Account ---");
        String name = "";
        while (name.isEmpty()) {
            System.out.print("Enter your Name: ");
            name = scanner.nextLine().trim();
            if (name.isEmpty()) {
                System.out.println("Name cannot be empty.");
            }
        }
        
        double startingBalance = readDoubleInput(scanner, "Enter initial cash deposit (Default $10,000): ", 100.0, 10000000.0, 10000.0);
        currentUser = new Investor(name, startingBalance);
        System.out.printf("\nWelcome, %s! Your account is active with a cash balance of $%,.2f.\n", name, startingBalance);
        saveUserData(); // save initial user configuration
    }

    /**
     * Displays the main dashboard menu.
     */
    private static void displayMenu() {
        System.out.println("\n" + "=".repeat(55));
        System.out.printf("  APEX STOCK TRADING DASHBOARD | Cash: $%,.2f\n", currentUser.getBalance());
        System.out.printf("  Storage Mode: %s\n", portfolioManager.getActiveMode());
        System.out.println("=".repeat(55));
        System.out.println("  1. View Market Data (Simulates Ticks)");
        System.out.println("  2. Buy Stock");
        System.out.println("  3. Sell Stock");
        System.out.println("  4. View Portfolio Details");
        System.out.println("  5. View Transaction History");
        System.out.println("  6. Simulate Market Volatility (News Event)");
        System.out.println("  7. Save Portfolio Data");
        System.out.println("  8. Show Storage File Locations");
        System.out.println("  9. Save and Exit");
        System.out.println("=".repeat(55));
    }

    /**
     * Renders available stock list with formatted price and percentage change.
     */
    private static void displayMarketData() {
        System.out.println("\n" + "=".repeat(65));
        System.out.printf(" %-6s | %-25s | %10s | %10s\n", "SYMBOL", "COMPANY NAME", "PRICE", "DAY CHANGE");
        System.out.println("-".repeat(65));
        
        for (Stock stock : marketStocks) {
            double changePercent = stock.getPriceChangePercentage();
            String changeSign = changePercent >= 0.0 ? "+" : "";
            
            // Format percentage with color-like indicators (+ / -)
            String changeStr = String.format("%s%.2f%%", changeSign, changePercent);
            
            System.out.printf(" %-6s | %-25s | $%,9.2f | %10s\n", 
                    stock.getSymbol(), 
                    stock.getCompanyName(), 
                    stock.getCurrentPrice(), 
                    changeStr);
        }
        System.out.println("=".repeat(65));
        System.out.println("Note: Market prices fluctuate slightly every time you view them.");
    }

    /**
     * Executes the flow to buy a stock.
     */
    private static void buyStockFlow(Scanner scanner) {
        System.out.println("\n--- Buy Stock ---");
        System.out.print("Enter Stock Symbol: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        
        Stock stock = findStock(symbol);
        if (stock == null) {
            System.out.println("Error: Stock symbol '" + symbol + "' not found in the market.");
            return;
        }

        System.out.printf("Stock: %s (%s) | Current Price: $%,.2f\n", 
                stock.getSymbol(), stock.getCompanyName(), stock.getCurrentPrice());
        System.out.printf("Available Cash Balance: $%,.2f\n", currentUser.getBalance());
        
        int qty = readIntInput(scanner, "Enter quantity to buy: ", 1, 1000000);
        
        // Attempt buy
        currentUser.buyStock(stock, qty);
    }

    /**
     * Executes the flow to sell a stock.
     */
    private static void sellStockFlow(Scanner scanner) {
        System.out.println("\n--- Sell Stock ---");
        System.out.print("Enter Stock Symbol: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        
        Stock stock = findStock(symbol);
        if (stock == null) {
            System.out.println("Error: Stock symbol '" + symbol + "' not found in the market.");
            return;
        }

        Portfolio holding = currentUser.getHolding(symbol);
        if (holding == null) {
            System.out.println("Error: You do not own any shares of " + symbol);
            return;
        }

        System.out.printf("Stock: %s (%s) | Current Price: $%,.2f\n", 
                stock.getSymbol(), stock.getCompanyName(), stock.getCurrentPrice());
        System.out.printf("Owned Shares: %d | Average Cost: $%,.2f\n", 
                holding.getQuantity(), holding.getAverageBuyPrice());
        
        int qty = readIntInput(scanner, "Enter quantity to sell: ", 1, holding.getQuantity());
        
        // Attempt sell
        currentUser.sellStock(stock, qty);
    }

    /**
     * Displays details of user's portfolio, holdings, and total values.
     */
    private static void displayPortfolio() {
        System.out.println("\n" + "=".repeat(110));
        System.out.printf(" PORTFOLIO SUMMARY FOR %s\n", currentUser.getName().toUpperCase());
        System.out.println("=".repeat(110));
        
        ArrayList<Portfolio> holdings = currentUser.getPortfolio();
        if (holdings.isEmpty()) {
            System.out.println("  Your portfolio is currently empty. Buy some stocks to get started!");
        } else {
            System.out.printf(" %-6s | %-25s | %8s | %9s | %9s | %9s | %-16s\n",
                    "SYMBOL", "COMPANY NAME", "SHARES", "AVG COST", "CURR PRICE", "VALUE", "PROFIT / LOSS");
            System.out.println("-".repeat(110));
            
            for (Portfolio h : holdings) {
                double pl = h.getProfitLoss();
                double plPct = h.getProfitLossPercentage();
                String plSign = pl >= 0.0 ? "+" : "";
                String plStr = String.format("%s$%,.2f (%s%.2f%%)", plSign, pl, plSign, plPct);
                
                System.out.printf(" %-6s | %-25s | %8d | $%,8.2f | $%,8.2f | $%,8.2f | %-16s\n",
                        h.getStock().getSymbol(),
                        h.getStock().getCompanyName(),
                        h.getQuantity(),
                        h.getAverageBuyPrice(),
                        h.getStock().getCurrentPrice(),
                        h.getHoldingValue(),
                        plStr);
            }
        }
        
        double portfolioValue = currentUser.getPortfolioValue();
        double cash = currentUser.getBalance();
        double totalAssets = currentUser.getTotalAssets();

        System.out.println("=".repeat(110));
        System.out.printf(" Cash Balance:      $%,15.2f\n", cash);
        System.out.printf(" Portfolio Value:   $%,15.2f\n", portfolioValue);
        System.out.printf(" Total Net Assets:  $%,15.2f\n", totalAssets);
        System.out.println("=".repeat(110));
    }

    /**
     * Displays all transaction history records.
     */
    private static void displayTransactionHistory() {
        System.out.println("\n" + "=".repeat(75));
        System.out.println(" TRANSACTION HISTORY");
        System.out.println("=".repeat(75));
        
        ArrayList<Transaction> history = currentUser.getTransactionHistory();
        if (history.isEmpty()) {
            System.out.println("  No transactions recorded yet.");
        } else {
            System.out.printf(" %-19s | %-4s | %-6s | %8s | %8s | %10s\n",
                    "DATE TIME", "TYPE", "SYMBOL", "SHARES", "PRICE", "TOTAL AMT");
            System.out.println("-".repeat(75));
            for (Transaction tx : history) {
                System.out.printf(" %-19s | %-4s | %-6s | %8d | $%,8.2f | $%,10.2f\n",
                        tx.getFormattedTimestamp(),
                        tx.getType(),
                        tx.getSymbol(),
                        tx.getQuantity(),
                        tx.getPricePerShare(),
                        tx.getTotalAmount());
            }
        }
        System.out.println("=".repeat(75));
    }

    /**
     * Simulates stock price movements based on a small random float.
     * Keeps prices moving up or down in regular steps.
     *
     * @param maxChangePct Maximum percentage change (e.g. 0.02 for 2%)
     */
    static void simulatePriceTicks(double maxChangePct) {
        for (Stock stock : marketStocks) {
            double changePercent = (random.nextDouble() * 2 * maxChangePct) - maxChangePct;
            stock.simulatePriceChange(changePercent);
        }
    }

    /**
     * Advanced simulation showing volatile market adjustments (news/events).
     */
    static void simulateMarketVolatility() {
        simulatePriceTicks(0.08);
    }

    /**
     * Helper to locate stock by symbol in stock list.
     */
    static Stock findStock(String symbol) {
        for (Stock stock : marketStocks) {
            if (stock.getSymbol().equalsIgnoreCase(symbol)) {
                return stock;
            }
        }
        return null;
    }

    /**
     * Checks whether any saved investor data exists for the active storage back-end.
     * Also falls back to checking the legacy single-file format for migration.
     */
    private static boolean hasSavedData() {
        // Check via active PortfolioManager back-end
        if (portfolioManager.hasSavedData()) return true;
        // Legacy single-file fallback (migrate on next save)
        File legacyFile = new File(DATA_FILE);
        return legacyFile.exists() && legacyFile.isFile();
    }

    /**
     * Persists the investor's full state via the active PortfolioManager back-end.
     *
     * @return {@code true} if the save succeeded
     */
    static boolean saveUserData() {
        return portfolioManager.save(currentUser, marketStocks);
    }

    /**
     * Loads saved investor state via the active PortfolioManager back-end.
     * Falls back to the legacy single-file if the primary back-end has no data.
     *
     * @return {@code true} if loading succeeded
     */
    private static boolean loadUserData() {
        // Try the chosen back-end first
        Investor loaded = portfolioManager.load(marketStocks);
        if (loaded != null) {
            currentUser = loaded;
            return true;
        }
        // Legacy single-file migration attempt
        return loadLegacyData();
    }

    /**
     * Reads the old-format {@code portfolio_data.txt} so existing saves are not lost
     * when the user first switches to the new PortfolioManager.
     */
    private static boolean loadLegacyData() {
        File legacyFile = new File(DATA_FILE);
        if (!legacyFile.exists()) return false;
        try (java.io.BufferedReader reader =
                new java.io.BufferedReader(new java.io.FileReader(legacyFile))) {

            String name = reader.readLine();
            if (name == null || name.isEmpty()) return false;
            double balance = Double.parseDouble(reader.readLine());
            currentUser = new Investor(name, balance);

            String line = reader.readLine();
            if (line == null) return true;
            int marketSize = Integer.parseInt(line);
            for (int i = 0; i < marketSize; i++) {
                String[] parts = reader.readLine().split(",");
                Stock stock = findStock(parts[0]);
                if (stock != null) {
                    stock.setPreviousPrice(Double.parseDouble(parts[2]));
                    stock.setCurrentPrice(Double.parseDouble(parts[1]));
                }
            }

            line = reader.readLine();
            if (line == null) return true;
            int portfolioSize = Integer.parseInt(line);
            for (int i = 0; i < portfolioSize; i++) {
                String[] parts = reader.readLine().split(",");
                Stock stock = findStock(parts[0]);
                if (stock != null) {
                    currentUser.getPortfolio().add(
                            new Portfolio(stock, Integer.parseInt(parts[1]),
                                    Double.parseDouble(parts[2])));
                }
            }

            line = reader.readLine();
            if (line == null) return true;
            int txSize = Integer.parseInt(line);
            for (int i = 0; i < txSize; i++) {
                String[] parts = reader.readLine().split(",");
                currentUser.getTransactionHistory().add(
                        new Transaction(LocalDateTime.parse(parts[0]),
                                parts[1], parts[2],
                                Integer.parseInt(parts[3]),
                                Double.parseDouble(parts[4])));
            }

            System.out.println("[Migration] Legacy portfolio_data.txt loaded. "
                    + "It will be re-saved in the new format on next save.");
            return true;
        } catch (Exception e) {
            System.err.println("Legacy load error: " + e.getMessage());
            return false;
        }
    }

    // --- Helper Validation Input Methods ---

    private static int readIntInput(Scanner scanner, String prompt, int min, int max) {
        int val;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                val = Integer.parseInt(input);
                if (val >= min && val <= max) {
                    break;
                } else {
                    System.out.printf("Please enter a value between %d and %d.\n", min, max);
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid whole number.");
            }
        }
        return val;
    }

    private static double readDoubleInput(Scanner scanner, String prompt, double min, double max, double defaultVal) {
        double val;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return defaultVal;
            }
            try {
                val = Double.parseDouble(input);
                if (val >= min && val <= max) {
                    break;
                } else {
                    System.out.printf("Please enter a value between $%,.2f and $%,.2f.\n", min, max);
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid decimal number.");
            }
        }
        return val;
    }

    private static void printHeader(String title) {
        System.out.println("\n" + "#".repeat(title.length() + 8));
        System.out.println("##  " + title + "  ##");
        System.out.println("#".repeat(title.length() + 8) + "\n");
    }
}

/**
 * Beautiful, light-themed Swing GUI Dashboard with Slate aesthetics.
 */
class StockTradingPlatformGUI extends JFrame {
    private JLabel investorInfoLabel;
    private JComboBox<String> stockCombo;
    private JLabel stockPriceLabel;
    private JLabel ownedSharesLabel;
    private JLabel availableCashLabel;
    private JTextField quantityField;
    private JLabel tradeStatusLabel;
    
    private JTable marketTable;
    private DefaultTableModel marketTableModel;
    
    private JTable portfolioTable;
    private DefaultTableModel portfolioTableModel;
    
    private JTable historyTable;
    private DefaultTableModel historyTableModel;
    
    private JLabel portfolioCashLabel;
    private JLabel portfolioValLabel;
    private JLabel portfolioProfitLabel;
    private JLabel portfolioNetAssetsLabel;

    private JCheckBox autoTickCheckbox;
    private javax.swing.Timer autoTickTimer;

    public StockTradingPlatformGUI() {
        setTitle("Apex Stock Trading Platform");
        setSize(1020, 700);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        // Slate Light theme colors
        Color bgLight = new Color(242, 242, 247);
        Color panelLight = Color.WHITE;
        Color textDark = new Color(30, 30, 30);
        Color textMuted = new Color(100, 100, 105);
        Color brandBorderColor = new Color(30, 41, 59); // Highlighting border matching the slate navy headings

        // Window closing save verification
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                int exitChoice = JOptionPane.showConfirmDialog(StockTradingPlatformGUI.this,
                        "Would you like to save before exiting?",
                        "Exit Platform",
                        JOptionPane.YES_NO_CANCEL_OPTION,
                        JOptionPane.QUESTION_MESSAGE);
                if (exitChoice == JOptionPane.YES_OPTION) {
                    StockTradingPlatform.saveUserData();
                    System.exit(0);
                } else if (exitChoice == JOptionPane.NO_OPTION) {
                    System.exit(0);
                }
            }
        });

        // Main Layout
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(bgLight);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // ----------------- North Panel (Header) -----------------
        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        headerPanel.setBackground(new Color(30, 41, 59)); // Slate Navy Blue Heading
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)
        ));

        JLabel titleLabel = new JLabel("APEX STOCK TRADING DASHBOARD");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(Color.WHITE); // White text for slate-navy background

        investorInfoLabel = new JLabel();
        investorInfoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        investorInfoLabel.setForeground(new Color(203, 213, 225)); // Muted light slate/gray

        headerPanel.add(titleLabel);
        headerPanel.add(investorInfoLabel);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // ----------------- Center Panel (Tabbed Pane) -----------------
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabbedPane.setBackground(bgLight);
        tabbedPane.setForeground(textDark);

        CustomCellRenderer cellRenderer = new CustomCellRenderer();

        // TAB 1: MARKET STOCKS
        JPanel marketPanel = new JPanel(new BorderLayout(10, 10));
        marketPanel.setBackground(panelLight);
        marketPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] marketCols = {"Symbol", "Company Name", "Current Price", "Previous Price", "Day Change"};
        marketTableModel = new DefaultTableModel(marketCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        marketTable = new JTable(marketTableModel);
        styleTable(marketTable, cellRenderer);
        JScrollPane marketScroll = new JScrollPane(marketTable);
        marketScroll.getViewport().setBackground(panelLight);
        marketScroll.setBorder(BorderFactory.createLineBorder(brandBorderColor, 1)); // Highlighting border matching headings
        marketPanel.add(marketScroll, BorderLayout.CENTER);

        // Control buttons for market
        JPanel marketControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        marketControls.setBackground(panelLight);
        
        JButton volBtn = new JButton("Simulate News Event (Volatility)");
        volBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat color rendering under Windows L&F
        volBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        volBtn.setBackground(new Color(230, 230, 235));
        volBtn.setForeground(textDark);
        volBtn.setFocusPainted(false);
        volBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1), // Highlight border
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        volBtn.addActionListener(e -> {
            StockTradingPlatform.simulateMarketVolatility();
            refreshAll();
            JOptionPane.showMessageDialog(this, "Economic volatility simulated! Prices adjusted.", "Market Event", JOptionPane.INFORMATION_MESSAGE);
        });

        autoTickCheckbox = new JCheckBox("Enable Auto-Ticks (Every 5s)");
        autoTickCheckbox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        autoTickCheckbox.setForeground(textDark);
        autoTickCheckbox.setBackground(panelLight);
        autoTickCheckbox.addActionListener(e -> {
            if (autoTickCheckbox.isSelected()) {
                autoTickTimer.start();
            } else {
                autoTickTimer.stop();
            }
        });

        marketControls.add(volBtn);
        marketControls.add(autoTickCheckbox);
        marketPanel.add(marketControls, BorderLayout.SOUTH);

        tabbedPane.addTab("Stock Market", marketPanel);

        // TAB 2: BUY & SELL
        JPanel tradePanel = new JPanel(new GridBagLayout());
        tradePanel.setBackground(panelLight);
        tradePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1), // Highlighting border matching headings
                BorderFactory.createEmptyBorder(25, 25, 25, 25)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new java.awt.Insets(12, 12, 12, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel selectLabel = new JLabel("Select Stock Symbol:");
        selectLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        selectLabel.setForeground(textDark);
        gbc.gridx = 0; gbc.gridy = 0;
        tradePanel.add(selectLabel, gbc);

        stockCombo = new JComboBox<>();
        stockCombo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        stockCombo.setBackground(Color.WHITE);
        stockCombo.setForeground(textDark);
        for (Stock stock : StockTradingPlatform.marketStocks) {
            stockCombo.addItem(stock.getSymbol());
        }
        stockCombo.addActionListener(e -> updateTradeTabInfo());
        gbc.gridx = 1; gbc.gridy = 0;
        tradePanel.add(stockCombo, gbc);

        stockPriceLabel = new JLabel("Current Price: $0.00");
        stockPriceLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        stockPriceLabel.setForeground(textDark);
        gbc.gridx = 0; gbc.gridy = 1;
        tradePanel.add(stockPriceLabel, gbc);

        ownedSharesLabel = new JLabel("Shares Owned: 0");
        ownedSharesLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        ownedSharesLabel.setForeground(textMuted);
        gbc.gridx = 1; gbc.gridy = 1;
        tradePanel.add(ownedSharesLabel, gbc);

        JLabel qtyLabel = new JLabel("Enter Quantity:");
        qtyLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        qtyLabel.setForeground(textDark);
        gbc.gridx = 0; gbc.gridy = 2;
        tradePanel.add(qtyLabel, gbc);

        quantityField = new JTextField(10);
        quantityField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        quantityField.setBackground(Color.WHITE);
        quantityField.setForeground(textDark);
        quantityField.setCaretColor(textDark);
        quantityField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1), // Highlight border
                BorderFactory.createEmptyBorder(6, 6, 6, 6)
        ));
        gbc.gridx = 1; gbc.gridy = 2;
        tradePanel.add(quantityField, gbc);

        availableCashLabel = new JLabel("Available Cash Balance: $0.00");
        availableCashLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        availableCashLabel.setForeground(textMuted);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        tradePanel.add(availableCashLabel, gbc);

        JPanel tradeButtons = new JPanel(new GridLayout(1, 2, 20, 0));
        tradeButtons.setBackground(panelLight);

        JButton buyBtn = new JButton("BUY SHARES");
        buyBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat color rendering under Windows L&F
        buyBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        buyBtn.setBackground(new Color(0, 135, 60)); // Clear Green
        buyBtn.setForeground(Color.WHITE);
        buyBtn.setFocusPainted(false);
        buyBtn.addActionListener(e -> executeTrade(true));

        JButton sellBtn = new JButton("SELL SHARES");
        sellBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat color rendering under Windows L&F
        sellBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sellBtn.setBackground(new Color(210, 30, 30)); // Clear Red
        sellBtn.setForeground(Color.WHITE);
        sellBtn.setFocusPainted(false);
        sellBtn.addActionListener(e -> executeTrade(false));

        tradeButtons.add(buyBtn);
        tradeButtons.add(sellBtn);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        tradePanel.add(tradeButtons, gbc);

        tradeStatusLabel = new JLabel(" ");
        tradeStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tradeStatusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        tradePanel.add(tradeStatusLabel, gbc);

        tabbedPane.addTab("Trade Stocks", tradePanel);

        // TAB 3: PORTFOLIO DETAILS
        JPanel portfolioPanel = new JPanel(new BorderLayout(10, 10));
        portfolioPanel.setBackground(panelLight);
        portfolioPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] portCols = {"Symbol", "Company Name", "Shares Owned", "Avg Cost", "Current Price", "Holding Value", "Profit / Loss"};
        portfolioTableModel = new DefaultTableModel(portCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        portfolioTable = new JTable(portfolioTableModel);
        styleTable(portfolioTable, cellRenderer);
        JScrollPane portScroll = new JScrollPane(portfolioTable);
        portScroll.getViewport().setBackground(panelLight);
        portScroll.setBorder(BorderFactory.createLineBorder(brandBorderColor, 1)); // Highlighting border matching headings
        portfolioPanel.add(portScroll, BorderLayout.CENTER);

        // Portfolio footer metrics
        JPanel portFooter = new JPanel(new GridLayout(2, 2, 10, 6));
        portFooter.setBackground(panelLight);
        portFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1), // Highlighting border matching headings
                BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));

        portfolioCashLabel = new JLabel("Cash Balance: $0.00");
        portfolioCashLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        portfolioCashLabel.setForeground(textDark);

        portfolioValLabel = new JLabel("Portfolio Value: $0.00");
        portfolioValLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        portfolioValLabel.setForeground(textDark);

        portfolioProfitLabel = new JLabel("Net Profit/Loss: $0.00");
        portfolioProfitLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        portfolioProfitLabel.setForeground(textDark);

        portfolioNetAssetsLabel = new JLabel("Total Net Assets: $0.00");
        portfolioNetAssetsLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        portfolioNetAssetsLabel.setForeground(textDark);

        portFooter.add(portfolioCashLabel);
        portFooter.add(portfolioValLabel);
        portFooter.add(portfolioProfitLabel);
        portFooter.add(portfolioNetAssetsLabel);
        portfolioPanel.add(portFooter, BorderLayout.SOUTH);

        tabbedPane.addTab("My Portfolio", portfolioPanel);

        // TAB 4: TRANSACTION HISTORY
        JPanel historyPanel = new JPanel(new BorderLayout(10, 10));
        historyPanel.setBackground(panelLight);
        historyPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] histCols = {"Date & Time", "Type", "Symbol", "Shares", "Price", "Total Amount"};
        historyTableModel = new DefaultTableModel(histCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        historyTable = new JTable(historyTableModel);
        styleTable(historyTable, cellRenderer);
        JScrollPane histScroll = new JScrollPane(historyTable);
        histScroll.getViewport().setBackground(panelLight);
        histScroll.setBorder(BorderFactory.createLineBorder(brandBorderColor, 1)); // Highlighting border matching headings
        historyPanel.add(histScroll, BorderLayout.CENTER);

        tabbedPane.addTab("Transaction History", historyPanel);

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        // ----------------- South Panel (Footer) -----------------
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 5));
        footerPanel.setBackground(panelLight);
        footerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, brandBorderColor), // Highlight border line
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        JButton saveBtn = new JButton("Save Data");
        saveBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat color rendering under Windows L&F
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        saveBtn.setBackground(new Color(230, 230, 235));
        saveBtn.setForeground(textDark);
        saveBtn.setFocusPainted(false);
        saveBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brandBorderColor, 1), // Highlight border
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        saveBtn.addActionListener(e -> {
            if (StockTradingPlatform.saveUserData()) {
                JOptionPane.showMessageDialog(this, "Portfolio saved successfully!", "Save Data", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save portfolio data.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton exitBtn = new JButton("Exit Platform");
        exitBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat color rendering under Windows L&F
        exitBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        exitBtn.setBackground(new Color(220, 38, 38)); // High-visibility bright warning red
        exitBtn.setForeground(Color.WHITE);
        exitBtn.setFocusPainted(false);
        exitBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(185, 28, 28), 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        exitBtn.addActionListener(e -> {
            processWindowEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING));
        });

        footerPanel.add(saveBtn);
        footerPanel.add(exitBtn);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Auto tick timer
        autoTickTimer = new javax.swing.Timer(5000, e -> {
            StockTradingPlatform.simulatePriceTicks(0.015);
            refreshAll();
        });

        refreshAll();
    }

    private void styleTable(JTable table, CustomCellRenderer renderer) {
        table.setBackground(Color.WHITE);
        table.setForeground(new Color(30, 30, 30));
        table.setGridColor(new Color(230, 230, 235));
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionBackground(new Color(0, 122, 255));
        table.setSelectionForeground(Color.WHITE);
        table.setDefaultRenderer(Object.class, renderer);

        // Styled header renderer with slate navy backgrounds and white text
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                label.setBackground(new Color(30, 41, 59)); // Slate Navy Blue
                label.setForeground(Color.WHITE);          // White text for high visibility
                label.setFont(new Font("Segoe UI", Font.BOLD, 13));
                label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(218, 218, 222)));
                label.setHorizontalAlignment(JLabel.CENTER);
                return label;
            }
        });
    }

    public void refreshAll() {
        Investor user = StockTradingPlatform.currentUser;
        if (user == null) return;

        // Header
        double cash = user.getBalance();
        double portfolioValue = user.getPortfolioValue();
        double totalAssets = user.getTotalAssets();
        investorInfoLabel.setText(String.format("Investor Name: %-15s |  Cash Wallet: $%,.2f  |  Portfolio Value: $%,.2f  |  Total Assets: $%,.2f",
                user.getName(), cash, portfolioValue, totalAssets));

        // Market Table
        marketTableModel.setRowCount(0);
        for (Stock stock : StockTradingPlatform.marketStocks) {
            double changePercent = stock.getPriceChangePercentage();
            String changeSign = changePercent >= 0.0 ? "+" : "";
            String changeStr = String.format("%s%.2f%%", changeSign, changePercent);
            marketTableModel.addRow(new Object[]{
                stock.getSymbol(),
                stock.getCompanyName(),
                String.format("$%,.2f", stock.getCurrentPrice()),
                String.format("$%,.2f", stock.getPreviousPrice()),
                changeStr
            });
        }

        // Portfolio Table
        portfolioTableModel.setRowCount(0);
        double totalCost = 0.0;
        for (Portfolio h : user.getPortfolio()) {
            double pl = h.getProfitLoss();
            double plPct = h.getProfitLossPercentage();
            String plSign = pl >= 0.0 ? "+" : "";
            String plStr = String.format("%s$%,.2f (%s%.2f%%)", plSign, pl, plSign, plPct);
            totalCost += h.getTotalCost();

            portfolioTableModel.addRow(new Object[]{
                h.getStock().getSymbol(),
                h.getStock().getCompanyName(),
                h.getQuantity(),
                String.format("$%,.2f", h.getAverageBuyPrice()),
                String.format("$%,.2f", h.getStock().getCurrentPrice()),
                String.format("$%,.2f", h.getHoldingValue()),
                plStr
            });
        }

        // Portfolio Footer Metrics
        portfolioCashLabel.setText(String.format("Cash Balance: $%,.2f", cash));
        portfolioValLabel.setText(String.format("Portfolio Value: $%,.2f", portfolioValue));
        portfolioNetAssetsLabel.setText(String.format("Total Net Assets: $%,.2f", totalAssets));

        double netPL = portfolioValue - totalCost;
        double netPLPct = totalCost > 0.0 ? (netPL / totalCost) * 100.0 : 0.0;
        String netSign = netPL >= 0.0 ? "+" : "";
        portfolioProfitLabel.setText(String.format("Net Profit/Loss: %s$%,.2f (%s%.2f%%)", netSign, netPL, netSign, netPLPct));
        if (netPL >= 0.0) {
            portfolioProfitLabel.setForeground(new Color(0, 135, 60));
        } else {
            portfolioProfitLabel.setForeground(new Color(210, 30, 30));
        }

        // Transactions Table
        historyTableModel.setRowCount(0);
        for (Transaction tx : user.getTransactionHistory()) {
            historyTableModel.addRow(new Object[]{
                tx.getFormattedTimestamp(),
                tx.getType(),
                tx.getSymbol(),
                tx.getQuantity(),
                String.format("$%,.2f", tx.getPricePerShare()),
                String.format("$%,.2f", tx.getTotalAmount())
            });
        }

        // Update trade elements
        updateTradeTabInfo();
    }

    private void updateTradeTabInfo() {
        Investor user = StockTradingPlatform.currentUser;
        if (user == null) return;

        String symbol = (String) stockCombo.getSelectedItem();
        if (symbol == null) return;
        
        Stock stock = StockTradingPlatform.findStock(symbol);
        if (stock != null) {
            stockPriceLabel.setText(String.format("Current Price: $%,.2f", stock.getCurrentPrice()));
            Portfolio holding = user.getHolding(symbol);
            int owned = holding != null ? holding.getQuantity() : 0;
            ownedSharesLabel.setText("Shares Owned: " + owned);
            availableCashLabel.setText(String.format("Available Cash Balance: $%,.2f", user.getBalance()));
        }
    }

    private void executeTrade(boolean isBuy) {
        Investor user = StockTradingPlatform.currentUser;
        if (user == null) return;

        String symbol = (String) stockCombo.getSelectedItem();
        if (symbol == null) return;

        Stock stock = StockTradingPlatform.findStock(symbol);
        if (stock == null) return;

        String qtyText = quantityField.getText().trim();
        int qty;
        try {
            qty = Integer.parseInt(qtyText);
            if (qty <= 0) {
                tradeStatusLabel.setForeground(new Color(210, 30, 30));
                tradeStatusLabel.setText("Quantity must be greater than zero.");
                return;
            }
        } catch (NumberFormatException e) {
            tradeStatusLabel.setForeground(new Color(210, 30, 30));
            tradeStatusLabel.setText("Invalid quantity. Please enter a whole number.");
            return;
        }

        if (isBuy) {
            double cost = stock.getCurrentPrice() * qty;
            if (user.getBalance() < cost) {
                tradeStatusLabel.setForeground(new Color(210, 30, 30));
                tradeStatusLabel.setText(String.format("Insufficient balance. Required: $%,.2f", cost));
            } else {
                user.buyStock(stock, qty);
                tradeStatusLabel.setForeground(new Color(0, 135, 60));
                tradeStatusLabel.setText(String.format("Successfully bought %d shares of %s!", qty, symbol));
                quantityField.setText("");
                StockTradingPlatform.saveUserData();
                refreshAll();
            }
        } else {
            Portfolio holding = user.getHolding(symbol);
            if (holding == null) {
                tradeStatusLabel.setForeground(new Color(210, 30, 30));
                tradeStatusLabel.setText("You do not own any shares of " + symbol);
            } else if (holding.getQuantity() < qty) {
                tradeStatusLabel.setForeground(new Color(210, 30, 30));
                tradeStatusLabel.setText(String.format("Insufficient shares. You only own %d.", holding.getQuantity()));
            } else {
                user.sellStock(stock, qty);
                tradeStatusLabel.setForeground(new Color(0, 135, 60));
                tradeStatusLabel.setText(String.format("Successfully sold %d shares of %s!", qty, symbol));
                quantityField.setText("");
                StockTradingPlatform.saveUserData();
                refreshAll();
            }
        }
    }
}

/**
 * Custom cell renderer for coloring stock performance indicators.
 */
class CustomCellRenderer extends DefaultTableCellRenderer {
    @Override
    public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        c.setForeground(new Color(30, 30, 30));
        c.setBackground(Color.WHITE);
        
        if (value != null) {
            String str = value.toString();
            if (str.startsWith("+")) {
                c.setForeground(new Color(0, 135, 60)); // Green
            } else if (str.startsWith("-") && !str.contains("$") && !str.equals("-")) {
                c.setForeground(new Color(210, 30, 30)); // Red
            } else if (str.contains("-$") || str.startsWith("-$") || (str.contains("(") && str.contains("-"))) {
                c.setForeground(new Color(210, 30, 30)); // Red
            }
        }
        
        if (isSelected) {
            c.setBackground(new Color(0, 122, 255));
            c.setForeground(Color.WHITE);
        }
        return c;
    }
}
