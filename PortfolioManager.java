import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * PortfolioManager — Dedicated Persistence Layer for the Stock Trading Platform.
 *
 * <p>Supports two storage back-ends (selected at startup):
 * <ol>
 *   <li><b>File I/O (default)</b>  — Three separate CSV files:
 *       <ul>
 *         <li>{@code investor.csv}   – investor name and cash balance</li>
 *         <li>{@code portfolio.csv}  – current stock holdings</li>
 *         <li>{@code transactions.csv} – full transaction history</li>
 *       </ul>
 *   </li>
 *   <li><b>SQLite Database</b> — Single {@code trading_platform.db} file (requires
 *       {@code sqlite-jdbc-*.jar} on the class-path). If the JDBC driver is not found the
 *       manager falls back to file I/O automatically.</li>
 * </ol>
 *
 * <p>Both modes share the same public API so the rest of the application never needs to
 * know which back-end is active.
 */
public class PortfolioManager {

    // ── File I/O paths ────────────────────────────────────────────────────────
    private static final String INVESTOR_FILE    = "investor.csv";
    private static final String PORTFOLIO_FILE   = "portfolio.csv";
    private static final String TRANSACTION_FILE = "transactions.csv";

    // ── SQLite path ───────────────────────────────────────────────────────────
    private static final String SQLITE_DB_PATH   = "trading_platform.db";
    private static final String SQLITE_DRIVER    = "org.sqlite.JDBC";
    private static final String SQLITE_URL       = "jdbc:sqlite:" + SQLITE_DB_PATH;

    // ── Storage mode ──────────────────────────────────────────────────────────
    public enum StorageMode { FILE_IO, SQLITE }

    private StorageMode activeMode;

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates a PortfolioManager and binds it to the requested storage mode.
     * If {@link StorageMode#SQLITE} is requested but the JDBC driver is not available,
     * the manager automatically falls back to {@link StorageMode#FILE_IO} and prints a
     * notice.
     *
     * @param preferred the desired storage back-end
     */
    public PortfolioManager(StorageMode preferred) {
        if (preferred == StorageMode.SQLITE) {
            if (isSqliteAvailable()) {
                activeMode = StorageMode.SQLITE;
                initSqliteSchema();
                System.out.println("[PortfolioManager] Storage back-end: SQLite (" + SQLITE_DB_PATH + ")");
            } else {
                activeMode = StorageMode.FILE_IO;
                System.out.println("[PortfolioManager] SQLite driver not found — falling back to File I/O.");
            }
        } else {
            activeMode = StorageMode.FILE_IO;
            System.out.println("[PortfolioManager] Storage back-end: File I/O (CSV)");
        }
    }

    /** Returns the storage mode that is currently active. */
    public StorageMode getActiveMode() {
        return activeMode;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Public API — used by StockTradingPlatform
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Returns {@code true} if any saved investor data exists for the active back-end.
     */
    public boolean hasSavedData() {
        if (activeMode == StorageMode.SQLITE) {
            return sqliteHasSavedData();
        }
        return new File(INVESTOR_FILE).exists();
    }

    /**
     * Persists the investor's full state (profile, portfolio, transaction history)
     * and the current market stock prices.
     *
     * @param investor     the current investor
     * @param marketStocks the live market stock list
     * @return {@code true} if the save operation succeeded
     */
    public boolean save(Investor investor, ArrayList<Stock> marketStocks) {
        if (activeMode == StorageMode.SQLITE) {
            return sqliteSave(investor, marketStocks);
        }
        return fileSave(investor, marketStocks);
    }

    /**
     * Loads previously saved investor state and restores market prices.
     *
     * @param marketStocks the live market stock list (prices will be updated in-place)
     * @return the loaded {@link Investor}, or {@code null} if loading failed
     */
    public Investor load(ArrayList<Stock> marketStocks) {
        if (activeMode == StorageMode.SQLITE) {
            return sqliteLoad(marketStocks);
        }
        return fileLoad(marketStocks);
    }

    // =========================================================================
    //  FILE I/O BACK-END
    // =========================================================================

    /**
     * Saves investor data using three separate CSV files.
     */
    private boolean fileSave(Investor investor, ArrayList<Stock> marketStocks) {
        try {
            // 1. investor.csv  — name, balance, plus market prices
            try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(INVESTOR_FILE)))) {
                pw.println("# investor.csv — Apex Stock Trading Platform");
                pw.println("# name,balance");
                pw.printf("%s,%.4f%n", escapeCSV(investor.getName()), investor.getBalance());

                pw.println("# market_prices: symbol,currentPrice,previousPrice");
                for (Stock s : marketStocks) {
                    pw.printf("MARKET,%s,%.4f,%.4f%n",
                            s.getSymbol(), s.getCurrentPrice(), s.getPreviousPrice());
                }
            }

            // 2. portfolio.csv — one holding per line
            try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(PORTFOLIO_FILE)))) {
                pw.println("# portfolio.csv — Apex Stock Trading Platform");
                pw.println("# symbol,quantity,averageBuyPrice");
                for (Portfolio h : investor.getPortfolio()) {
                    pw.printf("%s,%d,%.4f%n",
                            h.getStock().getSymbol(), h.getQuantity(), h.getAverageBuyPrice());
                }
            }

            // 3. transactions.csv — one transaction per line
            try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(TRANSACTION_FILE)))) {
                pw.println("# transactions.csv — Apex Stock Trading Platform");
                pw.println("# timestamp,type,symbol,quantity,pricePerShare");
                for (Transaction tx : investor.getTransactionHistory()) {
                    pw.printf("%s,%s,%s,%d,%.4f%n",
                            tx.getTimestamp().toString(),
                            tx.getType(),
                            tx.getSymbol(),
                            tx.getQuantity(),
                            tx.getPricePerShare());
                }
            }

            return true;
        } catch (IOException e) {
            System.err.println("[PortfolioManager] File save error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Loads investor data from CSV files.
     */
    private Investor fileLoad(ArrayList<Stock> marketStocks) {
        try {
            // ── 1. investor.csv ────────────────────────────────────────────
            String investorName = null;
            double balance      = 0.0;

            try (BufferedReader br = new BufferedReader(new FileReader(INVESTOR_FILE))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("#") || line.isEmpty()) continue;

                    if (line.startsWith("MARKET,")) {
                        // market price line: MARKET,symbol,current,previous
                        String[] parts = line.split(",");
                        String symbol = parts[1].trim();
                        double current  = Double.parseDouble(parts[2].trim());
                        double previous = Double.parseDouble(parts[3].trim());
                        for (Stock s : marketStocks) {
                            if (s.getSymbol().equalsIgnoreCase(symbol)) {
                                s.setPreviousPrice(previous);
                                s.setCurrentPrice(current);
                                break;
                            }
                        }
                    } else {
                        // first non-comment, non-MARKET line is: name,balance
                        String[] parts = line.split(",", 2);
                        investorName = unescapeCSV(parts[0].trim());
                        balance      = Double.parseDouble(parts[1].trim());
                    }
                }
            }

            if (investorName == null || investorName.isEmpty()) return null;
            Investor investor = new Investor(investorName, balance);

            // ── 2. portfolio.csv ───────────────────────────────────────────
            File pf = new File(PORTFOLIO_FILE);
            if (pf.exists()) {
                try (BufferedReader br = new BufferedReader(new FileReader(pf))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("#") || line.isEmpty()) continue;
                        String[] parts = line.split(",");
                        String symbol  = parts[0].trim();
                        int qty        = Integer.parseInt(parts[1].trim());
                        double avgP    = Double.parseDouble(parts[2].trim());
                        for (Stock s : marketStocks) {
                            if (s.getSymbol().equalsIgnoreCase(symbol)) {
                                investor.getPortfolio().add(new Portfolio(s, qty, avgP));
                                break;
                            }
                        }
                    }
                }
            }

            // ── 3. transactions.csv ────────────────────────────────────────
            File tf = new File(TRANSACTION_FILE);
            if (tf.exists()) {
                try (BufferedReader br = new BufferedReader(new FileReader(tf))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("#") || line.isEmpty()) continue;
                        String[] parts     = line.split(",");
                        LocalDateTime ts   = LocalDateTime.parse(parts[0].trim());
                        String type        = parts[1].trim();
                        String symbol      = parts[2].trim();
                        int qty            = Integer.parseInt(parts[3].trim());
                        double pricePS     = Double.parseDouble(parts[4].trim());
                        investor.getTransactionHistory()
                                .add(new Transaction(ts, type, symbol, qty, pricePS));
                    }
                }
            }

            return investor;

        } catch (Exception e) {
            System.err.println("[PortfolioManager] File load error: " + e.getMessage());
            return null;
        }
    }

    // =========================================================================
    //  SQLITE BACK-END
    // =========================================================================

    /** Checks whether the SQLite JDBC driver is on the class-path. */
    private boolean isSqliteAvailable() {
        try {
            Class.forName(SQLITE_DRIVER);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** Returns {@code true} if the SQLite DB has at least one investor record. */
    private boolean sqliteHasSavedData() {
        try (Connection conn = DriverManager.getConnection(SQLITE_URL);
             Statement  stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(
                    "SELECT COUNT(*) FROM investors WHERE id = 1");
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Creates the three tables ({@code investors}, {@code holdings}, {@code transactions})
     * and the {@code market_prices} table if they do not already exist.
     */
    private void initSqliteSchema() {
        try (Connection conn = DriverManager.getConnection(SQLITE_URL);
             Statement  stmt = conn.createStatement()) {

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS investors (" +
                "  id      INTEGER PRIMARY KEY," +
                "  name    TEXT    NOT NULL," +
                "  balance REAL    NOT NULL" +
                ")");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS market_prices (" +
                "  symbol         TEXT PRIMARY KEY," +
                "  current_price  REAL NOT NULL," +
                "  previous_price REAL NOT NULL" +
                ")");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS holdings (" +
                "  id              INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  investor_id     INTEGER NOT NULL," +
                "  symbol          TEXT    NOT NULL," +
                "  quantity        INTEGER NOT NULL," +
                "  avg_buy_price   REAL    NOT NULL," +
                "  UNIQUE(investor_id, symbol)," +
                "  FOREIGN KEY (investor_id) REFERENCES investors(id)" +
                ")");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS transactions (" +
                "  id              INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  investor_id     INTEGER NOT NULL," +
                "  timestamp       TEXT    NOT NULL," +
                "  type            TEXT    NOT NULL," +
                "  symbol          TEXT    NOT NULL," +
                "  quantity        INTEGER NOT NULL," +
                "  price_per_share REAL    NOT NULL," +
                "  FOREIGN KEY (investor_id) REFERENCES investors(id)" +
                ")");

        } catch (SQLException e) {
            System.err.println("[PortfolioManager] SQLite schema init error: " + e.getMessage());
        }
    }

    /** Saves all data to the SQLite database inside a single transaction for atomicity. */
    private boolean sqliteSave(Investor investor, ArrayList<Stock> marketStocks) {
        try (Connection conn = DriverManager.getConnection(SQLITE_URL)) {
            conn.setAutoCommit(false);
            try {
                // ── Upsert investor (id = 1 for single-user mode) ──────────
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO investors (id, name, balance) VALUES (1, ?, ?)" +
                        " ON CONFLICT(id) DO UPDATE SET name = excluded.name, balance = excluded.balance")) {
                    ps.setString(1, investor.getName());
                    ps.setDouble(2, investor.getBalance());
                    ps.executeUpdate();
                }

                // ── Market prices ──────────────────────────────────────────
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO market_prices (symbol, current_price, previous_price) VALUES (?, ?, ?)" +
                        " ON CONFLICT(symbol) DO UPDATE SET current_price = excluded.current_price," +
                        " previous_price = excluded.previous_price")) {
                    for (Stock s : marketStocks) {
                        ps.setString(1, s.getSymbol());
                        ps.setDouble(2, s.getCurrentPrice());
                        ps.setDouble(3, s.getPreviousPrice());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // ── Holdings — replace all for this investor ───────────────
                try (PreparedStatement del = conn.prepareStatement(
                        "DELETE FROM holdings WHERE investor_id = 1")) {
                    del.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO holdings (investor_id, symbol, quantity, avg_buy_price)" +
                        " VALUES (1, ?, ?, ?)")) {
                    for (Portfolio h : investor.getPortfolio()) {
                        ps.setString(1, h.getStock().getSymbol());
                        ps.setInt   (2, h.getQuantity());
                        ps.setDouble(3, h.getAverageBuyPrice());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // ── Transactions — append only new ones ────────────────────
                // We store count in DB to find where new records start
                int existingCount = 0;
                try (Statement  st = conn.createStatement();
                     ResultSet  rs = st.executeQuery(
                        "SELECT COUNT(*) FROM transactions WHERE investor_id = 1")) {
                    if (rs.next()) existingCount = rs.getInt(1);
                }
                ArrayList<Transaction> history = investor.getTransactionHistory();
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO transactions (investor_id, timestamp, type, symbol, quantity, price_per_share)" +
                        " VALUES (1, ?, ?, ?, ?, ?)")) {
                    for (int i = existingCount; i < history.size(); i++) {
                        Transaction tx = history.get(i);
                        ps.setString(1, tx.getTimestamp().toString());
                        ps.setString(2, tx.getType());
                        ps.setString(3, tx.getSymbol());
                        ps.setInt   (4, tx.getQuantity());
                        ps.setDouble(5, tx.getPricePerShare());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[PortfolioManager] SQLite save error — rolled back: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.err.println("[PortfolioManager] SQLite connection error: " + e.getMessage());
            return false;
        }
    }

    /** Loads all data from the SQLite database and returns a fully populated {@link Investor}. */
    private Investor sqliteLoad(ArrayList<Stock> marketStocks) {
        try (Connection conn = DriverManager.getConnection(SQLITE_URL)) {
            // ── Investor profile ───────────────────────────────────────────
            String investorName = null;
            double balance = 0.0;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT name, balance FROM investors WHERE id = 1")) {
                if (rs.next()) {
                    investorName = rs.getString("name");
                    balance      = rs.getDouble("balance");
                }
            }
            if (investorName == null) return null;
            Investor investor = new Investor(investorName, balance);

            // ── Market prices ──────────────────────────────────────────────
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT symbol, current_price, previous_price FROM market_prices")) {
                while (rs.next()) {
                    String sym      = rs.getString("symbol");
                    double current  = rs.getDouble("current_price");
                    double previous = rs.getDouble("previous_price");
                    for (Stock s : marketStocks) {
                        if (s.getSymbol().equalsIgnoreCase(sym)) {
                            s.setPreviousPrice(previous);
                            s.setCurrentPrice(current);
                            break;
                        }
                    }
                }
            }

            // ── Holdings ───────────────────────────────────────────────────
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT symbol, quantity, avg_buy_price FROM holdings WHERE investor_id = 1")) {
                while (rs.next()) {
                    String sym  = rs.getString("symbol");
                    int    qty  = rs.getInt("quantity");
                    double avgP = rs.getDouble("avg_buy_price");
                    for (Stock s : marketStocks) {
                        if (s.getSymbol().equalsIgnoreCase(sym)) {
                            investor.getPortfolio().add(new Portfolio(s, qty, avgP));
                            break;
                        }
                    }
                }
            }

            // ── Transactions ───────────────────────────────────────────────
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT timestamp, type, symbol, quantity, price_per_share" +
                         " FROM transactions WHERE investor_id = 1 ORDER BY id ASC")) {
                while (rs.next()) {
                    LocalDateTime ts = LocalDateTime.parse(rs.getString("timestamp"));
                    String type      = rs.getString("type");
                    String sym       = rs.getString("symbol");
                    int    qty       = rs.getInt("quantity");
                    double price     = rs.getDouble("price_per_share");
                    investor.getTransactionHistory()
                            .add(new Transaction(ts, type, sym, qty, price));
                }
            }

            return investor;

        } catch (Exception e) {
            System.err.println("[PortfolioManager] SQLite load error: " + e.getMessage());
            return null;
        }
    }

    // =========================================================================
    //  CSV Helpers
    // =========================================================================

    /** Wraps a value in quotes if it contains a comma. */
    private static String escapeCSV(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Strips surrounding quotes added by {@link #escapeCSV}. */
    private static String unescapeCSV(String value) {
        if (value != null && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }

    // =========================================================================
    //  Utility
    // =========================================================================

    /**
     * Prints a summary of all save files (or DB path) managed by this instance.
     */
    public void printStorageInfo() {
        System.out.println("\n=== Storage Information ===");
        System.out.println("Active Mode : " + activeMode);
        if (activeMode == StorageMode.FILE_IO) {
            System.out.println("  Investor  : " + new File(INVESTOR_FILE).getAbsolutePath());
            System.out.println("  Portfolio : " + new File(PORTFOLIO_FILE).getAbsolutePath());
            System.out.println("  Transactions: " + new File(TRANSACTION_FILE).getAbsolutePath());
        } else {
            System.out.println("  Database  : " + new File(SQLITE_DB_PATH).getAbsolutePath());
        }
        System.out.println("===========================\n");
    }
}
