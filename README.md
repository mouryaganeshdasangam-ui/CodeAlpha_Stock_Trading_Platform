# Stock Trading Platform

A complete, feature-rich Java Stock Trading Platform built with Object-Oriented Programming (OOP) principles, supporting both a Swing GUI and a CLI interface. The application lets users view real-time market data, buy/sell stocks, manage cash balances, view portfolio net assets, trace transaction histories, and simulate market volatility. Portfolio data is persisted via a pluggable **dual storage back-end** — plain CSV files (default, no dependencies) or a **SQLite relational database**.

---

## Table of Contents
1. [OOP Concepts Explained](#1-oop-concepts-explained)
2. [Project Architecture & Classes](#2-project-architecture--classes)
3. [Features & Design Decisions](#3-features--design-decisions)
4. [File Persistence Structure](#4-file-persistence-structure)
5. [SQLite Database Mode](#5-sqlite-database-mode)
6. [Compilation & Execution Steps](#6-compilation--execution-steps)
7. [Sample Input & Output Sessions](#7-sample-input--output-sessions)

---

## 1. OOP Concepts Explained

This application is built from the ground up using core Object-Oriented Programming (OOP) principles:

### A. Classes & Objects
- **Class**: A class is a blueprint or template from which individual objects are created. For example, `Stock.java` acts as a template defining what data (symbol, companyName, currentPrice) and behaviors (simulatePriceChange()) a stock should have.
- **Object**: An object is a concrete instance of a class. When the platform is run, we instantiate objects like `new Stock("AAPL", "Apple Inc.", 185.50)`, which occupy memory and maintain their own individual state.

### B. Encapsulation
- **Encapsulation** is the mechanism of wrapping data (variables) and code acting on the data (methods) together as a single unit. 
- In this project, all class properties (e.g., `symbol`, `balance`, `portfolio`, `quantity`) are declared as `private`.
- We restrict direct external access to these variables and expose them only through public **Getter** and **Setter** methods.
- This allows us to perform validation (e.g., in `Stock.setCurrentPrice(double)`, we prevent negative or zero stock prices, and in `Investor.setBalance(double)`, we prevent negative balances).

### C. Constructors
- A **Constructor** is a special block of code that is called when an instance of an object is created. It has the same name as the class and initializes the object's fields.
- Overloading is demonstrated in `Transaction.java` with two constructors:
  1. A constructor accepting four arguments (`type`, `symbol`, `quantity`, `pricePerShare`) which automatically captures the current time using `LocalDateTime.now()`.
  2. A constructor accepting five arguments, including a custom `LocalDateTime`, which is used when loading transaction logs from file persistence.

### D. Composition
- **Composition** is a design technique where one class contains a reference to an instance of another class (a "has-a" relationship).
- The `Portfolio` class demonstrates composition because it does not simply store a stock symbol string; it holds a reference to a `Stock` object:
  ```java
  public class Portfolio {
      private Stock stock; // Composition: Portfolio HAS-A Stock
      private int quantity;
      ...
  }
  ```
- This design permits changes in a stock's current price in the market to automatically propagate and reflect inside the holding's current value calculations.

---

## 2. Project Architecture & Classes

The project consists of 6 files:

```
Stock Trading Platform/
│
├── Stock.java                  # Individual stock properties & price simulation
├── Portfolio.java              # Represents shares owned, cost basis, and P/L
├── Transaction.java            # Represents a single logged buy/sell action
├── Investor.java               # Investor profile, wallet balance, and trading logic
├── PortfolioManager.java       # Dual-mode persistence layer (File I/O + SQLite)
└── StockTradingPlatform.java   # Main orchestration, input validations, menu loop & GUI
```

### Class and Method Breakdown

#### 1. `Stock`
Represents an individual security traded on the market.
* **Fields**:
  * `symbol`: Unique code (e.g., `MSFT`).
  * `companyName`: Name of the corporation.
  * `currentPrice`: Current trade value.
  * `previousPrice`: Price of the security prior to the latest simulation.
* **Methods**:
  * `simulatePriceChange(double percentageChange)`: Modifies `currentPrice` and sets `previousPrice` to keep track of the tick direction.
  * `getPriceChangePercentage()`: Computes percentage deviation between current and previous price.

#### 2. `Portfolio`
Represents an investor's ownership of a stock.
* **Fields**:
  * `stock`: Reference to the `Stock` object.
  * `quantity`: Number of shares owned.
  * `averageBuyPrice`: Weighted average cost basis.
* **Methods**:
  * `getHoldingValue()`: Returns `quantity * stock.getCurrentPrice()`.
  * `getTotalCost()`: Returns `quantity * averageBuyPrice`.
  * `getProfitLoss()`: Returns `getHoldingValue() - getTotalCost()`.
  * `getProfitLossPercentage()`: Returns `(getProfitLoss() / getTotalCost()) * 100`.
  * `buyMore(int additionalQty, double buyPrice)`: Calculates a new weighted average buy price when additional shares are acquired.
  * `sellSome(int sellQty)`: Decreases the quantity of shares.

#### 3. `Transaction`
Represents a historical transaction record for the audit log.
* **Fields**:
  * `timestamp`: Date and time of the trade.
  * `type`: "BUY" or "SELL".
  * `symbol`: Stock ticker.
  * `quantity`: Number of shares.
  * `pricePerShare`: Trade price per share.
  * `totalAmount`: `quantity * pricePerShare`.
* **Methods**:
  * `getFormattedTimestamp()`: Converts `LocalDateTime` to a clean `yyyy-MM-dd HH:mm:ss` format.

#### 4. `Investor`
Maintains investor data and executes core business logic.
* **Fields**:
  * `name`: Investor's name.
  * `balance`: Cash wallet.
  * `portfolio`: `ArrayList` of `Portfolio` objects.
  * `transactionHistory`: `ArrayList` of `Transaction` logs.
* **Methods**:
  * `buyStock(Stock stock, int quantity)`: Validates cash balance. If valid, deducts funds, updates or creates a `Portfolio` holding, and appends a `Transaction` log.
  * `sellStock(Stock stock, int quantity)`: Validates that the investor owns the stock and has sufficient shares. If valid, credits cash, decreases holding, removes holding if quantity is zero, and logs the transaction.
  * `getPortfolioValue()`: Sums the current value of all holdings.
  * `getTotalAssets()`: Returns `cash balance + portfolio value`.

#### 5. `PortfolioManager`
Dedicated persistence layer. Supports two interchangeable back-ends:
* **File I/O** (default) — writes three separate CSV files: `investor.csv`, `portfolio.csv`, `transactions.csv`.
* **SQLite** — writes a single `trading_platform.db` relational database (requires `sqlite-jdbc-3.53.1.0.jar` on the classpath). Auto-falls back to File I/O if the driver is absent.
* **Methods**: `save(investor, marketStocks)`, `load(marketStocks)`, `hasSavedData()`, `printStorageInfo()`.

#### 6. `StockTradingPlatform`
Orchestrates execution. Contains the static entry point `main`, the interactive menu, input sanitizers, GUI launcher, and delegates all persistence calls to `PortfolioManager`.
* **Methods**:
  * `readIntInput(...)` / `readDoubleInput(...)`: Ensures the user cannot crash the program by inputting invalid types or out-of-range inputs.
  * `simulatePriceTicks(double maxChangePct)`: Fluctuates market prices by a small percentage.
  * `simulateMarketVolatility()`: Triggers larger stock price swings (up to 8% in either direction).
  * `saveUserData()` / `loadUserData()`: Delegates to `PortfolioManager`; falls back to legacy `portfolio_data.txt` for migration.

---

## 3. Features & Design Decisions

1. **Robust Input Validation**: The scanner loop uses try-catch statements to block letters when numbers are required and rejects out-of-bounds inputs.
2. **Cost-Averaging Logic**: When multiple buy transactions occur on the same stock at different prices, the system dynamically calculates the new weighted average buy price (cost basis) to accurately compute profit/loss.
3. **Double-Sided Ticks**: Every time the user displays market data, prices undergo a micro-fluctuation (±1.5%) to mirror a live marketplace.
4. **Market Volatility Option**: Users can trigger macroeconomic events causing sudden ±8% shifts.
5. **Session Persistence**: Saving records the investor's cash, portfolio, complete transaction logs, and the *exact prices of the market stocks* so that P/L metrics aren't broken on restarts.

---

## 4. File Persistence Structure

Two storage back-ends are available. The active mode is chosen at every startup.

### Mode 1 — File I/O (CSV, default — no extra dependencies)

Three separate human-readable CSV files are created in the project folder:

| File | Contents |
|---|---|
| `investor.csv` | Investor name, cash balance, and all market prices |
| `portfolio.csv` | One line per stock holding: symbol, quantity, average buy price |
| `transactions.csv` | Full transaction history: timestamp, type, symbol, qty, price |

**Sample `investor.csv`:**
```
# investor.csv — Apex Stock Trading Platform
# name,balance
Alex Mercer,13162.6000
MARKET,AAPL,183.7400,185.5000
MARKET,MSFT,423.8600,420.2000
...
```

**Sample `portfolio.csv`:**
```
# portfolio.csv — Apex Stock Trading Platform
# symbol,quantity,averageBuyPrice
AAPL,10,183.7400
```

**Sample `transactions.csv`:**
```
# transactions.csv — Apex Stock Trading Platform
# timestamp,type,symbol,quantity,pricePerShare
2026-06-05T10:45:00,BUY,AAPL,10,183.7400
```

---

## 5. SQLite Database Mode

When the `sqlite-jdbc-3.53.1.0.jar` is on the classpath, users can select **Option 2 (SQLite)** at startup. A single `trading_platform.db` file is created with four tables:

| Table | Purpose |
|---|---|
| `investors` | Stores investor name and cash balance (single-user, `id = 1`) |
| `market_prices` | Current and previous price for every market stock |
| `holdings` | Active portfolio positions (symbol, qty, avg cost) |
| `transactions` | Immutable append-only transaction ledger |

Key properties:
- **Atomic writes** — all changes are committed inside a single SQL transaction; rolled back on any error.
- **Append-only transactions** — only new trades are inserted; existing rows are never rewritten.
- **Auto-fallback** — if the JDBC driver JAR is missing, the application silently switches to File I/O and notifies the user.

---

## 6. Compilation & Execution Steps

Follow these terminal steps inside the project folder:

### A. Compile — File I/O mode (no extra JARs needed)
```powershell
javac -encoding UTF-8 *.java
```

### B. Compile — with SQLite support
The `sqlite-jdbc-3.53.1.0.jar` is already downloaded into the project folder.
```powershell
javac -encoding UTF-8 -cp ".;sqlite-jdbc-3.53.1.0.jar" *.java
```

### C. Run — File I/O mode
```powershell
java StockTradingPlatform
```

### D. Run — with SQLite support
```powershell
java -cp ".;sqlite-jdbc-3.53.1.0.jar" StockTradingPlatform
```

Upon startup you will be prompted in order:

1. **Storage mode** — `1` for CSV File I/O (default) · `2` for SQLite Database
2. **Interface mode** — `1` for GUI (default) · `2` for CLI

> **Tip:** Always compile with the SQLite JAR on the classpath. The JAR does no harm if you choose File I/O at runtime.

---

## 7. Sample Input & Output Sessions

### Scenario A: Starting a New Profile
```
##################################################
##  WELCOME TO THE APEX STOCK TRADING PLATFORM  ##
##################################################

Select Data Storage Mode:
  1. File I/O  — CSV files  [Default]
  2. SQLite Database         [requires sqlite-jdbc JAR]
Choose storage option (1-2, Default 1): 1
[PortfolioManager] Storage back-end: File I/O (CSV)

Select Interface Mode:
  1. Graphical User Interface (GUI) Mode  [Recommended]
  2. Command Line Interface (CLI) Mode
Choose option (1-2, Default 1): 2

Initializing console CLI Mode...
No saved data found. Setting up a new trading account.

--- Create New Account ---
Enter your Name: Alex Mercer
Enter initial cash deposit (Default $10,000): 15000

Welcome, Alex Mercer! Your account is active with a cash balance of $15,000.00.
```

### Scenario B: Viewing the Dashboard Menu
```
=======================================================
  APEX STOCK TRADING DASHBOARD | Cash: $15,000.00
  Storage Mode: FILE_IO
=======================================================
  1. View Market Data (Simulates Ticks)
  2. Buy Stock
  3. Sell Stock
  4. View Portfolio Details
  5. View Transaction History
  6. Simulate Market Volatility (News Event)
  7. Save Portfolio Data
  8. Show Storage File Locations
  9. Save and Exit
=======================================================
Choose an option (1-9):
```

### Scenario C: Purchasing Stocks
```
Choose an option (1-9): 2

--- Buy Stock ---
Enter Stock Symbol: AAPL
Stock: AAPL (Apple Inc.) | Current Price: $183.74
Available Cash Balance: $15,000.00
Enter quantity to buy: 10
Success: Bought 10 shares of AAPL (Apple Inc.) at $183.74 per share.
```

### Scenario D: Checking Portfolio Details
```
==============================================================================================================
 PORTFOLIO SUMMARY FOR ALEX MERCER
==============================================================================================================
 SYMBOL | COMPANY NAME              |   SHARES |  AVG COST | CURR PRICE |    VALUE | PROFIT / LOSS
--------------------------------------------------------------------------------------------------------------
 AAPL   | Apple Inc.                |       10 | $  183.74 | $  183.74 | $1,837.40 | +$0.00 (+0.00%)
==============================================================================================================
 Cash Balance:      $      13,162.60
 Portfolio Value:   $       1,837.40
 Total Net Assets:  $      15,000.00
==============================================================================================================
```

### Scenario E: Selling Stocks with Validation Check
```
Choose an option (1-9): 3

--- Sell Stock ---
Enter Stock Symbol: AAPL
Stock: AAPL (Apple Inc.) | Current Price: $183.74
Owned Shares: 10 | Average Cost: $183.74
Enter quantity to sell: 15
Error: Insufficient shares. You own 10 shares, but tried to sell 15.
```

### Scenario F: Saving with SQLite back-end
```
Choose storage option (1-2, Default 1): 2
[PortfolioManager] Storage back-end: SQLite (trading_platform.db)

...

Choose an option (1-9): 7
Portfolio data saved successfully (SQLITE mode).
```
