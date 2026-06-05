# 📈 Apex Stock Trading Platform

<div align="center">

![Java](https://img.shields.io/badge/Java-21+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![OOP](https://img.shields.io/badge/Paradigm-OOP-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)
![Storage](https://img.shields.io/badge/Storage-CSV%20%7C%20SQLite-lightgrey?style=for-the-badge)

A complete, feature-rich Java Stock Trading Platform built with **Object-Oriented Programming (OOP)** principles, supporting both a **Swing GUI** and a **CLI** interface.

</div>

---

## 📋 Table of Contents

1. [Project Overview](#-project-overview)
2. [Key Features](#-key-features)
3. [OOP Concepts Explained](#-oop-concepts-explained)
4. [Project Architecture & Classes](#-project-architecture--classes)
5. [File Persistence Structure](#-file-persistence-structure)
6. [SQLite Database Mode](#-sqlite-database-mode)
7. [Compilation & Execution](#-compilation--execution)
8. [Sample Sessions](#-sample-sessions)
9. [Project Structure](#-project-structure)

---

## 🌐 Project Overview

The **Apex Stock Trading Platform** is an educational Java application that simulates a real-world stock trading environment. Users can:

- 📊 **View real-time market data** with simulated price ticks
- 💹 **Buy and sell stocks** with balance and quantity validation
- 💰 **Manage a cash wallet** and track total net assets
- 📁 **View portfolio details** including cost basis, P&L, and holdings value
- 🧾 **Trace full transaction histories** with timestamps
- 🌪️ **Trigger market volatility events** to simulate economic news
- 💾 **Persist all data** across sessions via a pluggable dual storage back-end

Portfolio data is persisted via a **pluggable dual storage back-end**:
- **File I/O** — plain CSV files (default, zero external dependencies)
- **SQLite** — a relational database via `sqlite-jdbc` JAR

---

## ✨ Key Features

| Feature | Description |
|---|---|
| 🔄 **Live Price Simulation** | Every market view triggers ±1.5% micro-fluctuations, mirroring a live marketplace |
| 📉 **Market Volatility Events** | Simulate macroeconomic shocks with ±8% sudden price swings |
| ⚖️ **Cost-Averaging Logic** | Weighted average buy price recalculated on each additional purchase |
| ✅ **Robust Input Validation** | Prevents crashes from non-numeric input and out-of-range values via try-catch loops |
| 💾 **Dual Persistence Modes** | Seamlessly switch between CSV File I/O and SQLite with auto-fallback |
| 🖥️ **Dual Interface Modes** | Choose between a graphical Swing GUI or a text-based CLI |
| 🔁 **Session Continuity** | Saves and restores investor profile, portfolio, transaction log, and market prices |

---

## 🧠 OOP Concepts Explained

This application is built from the ground up using the four core OOP principles:

---

### A. Classes & Objects

> A **class** is a blueprint; an **object** is a concrete instance of that blueprint.

- `Stock.java` acts as a template defining what data (`symbol`, `companyName`, `currentPrice`) and behaviors (`simulatePriceChange()`) a stock should have.
- At runtime, we create instances like `new Stock("AAPL", "Apple Inc.", 185.50)`, each occupying its own memory and maintaining its own state.

---

### B. Encapsulation

> **Encapsulation** wraps data and methods into a single unit and controls access through a well-defined interface.

- All class properties — `symbol`, `balance`, `portfolio`, `quantity` — are declared **`private`**.
- External access is controlled exclusively through **public getter and setter methods**.
- Validation logic lives inside setters:
  - `Stock.setCurrentPrice(double)` — prevents zero or negative prices.
  - `Investor.setBalance(double)` — prevents negative cash balances.

---

### C. Constructors

> A **constructor** initializes a new object. **Overloaded constructors** allow the same class to be built in multiple ways.

`Transaction.java` demonstrates constructor overloading with two constructors:

| Constructor | Arguments | Use Case |
|---|---|---|
| 4-arg | `type, symbol, quantity, pricePerShare` | New live trade — timestamp captured via `LocalDateTime.now()` |
| 5-arg | `type, symbol, quantity, pricePerShare, timestamp` | Loading historical records from persistent storage |

---

### D. Composition

> **Composition** ("has-a" relationship) means one class contains an instance of another class as a field.

`Portfolio` does not just store a stock ticker string — it holds a **direct reference** to a `Stock` object:

```java
public class Portfolio {
    private Stock stock; // Composition: Portfolio HAS-A Stock
    private int quantity;
    // ...
}
```

This means when the market's `Stock` price changes, every `Portfolio` holding referencing that stock automatically reflects the updated value — no manual syncing required.

---

## 🏗️ Project Architecture & Classes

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

---

### 📦 Class & Method Breakdown

#### 1. `Stock.java`
Represents an individual security traded on the market.

| Field / Method | Type | Description |
|---|---|---|
| `symbol` | `String` | Unique ticker code (e.g., `AAPL`) |
| `companyName` | `String` | Full corporation name |
| `currentPrice` | `double` | Current trade value |
| `previousPrice` | `double` | Price before the latest tick |
| `simulatePriceChange(double pct)` | `void` | Applies a percentage change; stores old price |
| `getPriceChangePercentage()` | `double` | Computes % deviation between current and previous price |

---

#### 2. `Portfolio.java`
Represents an investor's ownership stake in a single stock.

| Field / Method | Type | Description |
|---|---|---|
| `stock` | `Stock` | Reference to the `Stock` object *(Composition)* |
| `quantity` | `int` | Number of shares held |
| `averageBuyPrice` | `double` | Weighted average cost basis |
| `getHoldingValue()` | `double` | `quantity × currentPrice` |
| `getTotalCost()` | `double` | `quantity × averageBuyPrice` |
| `getProfitLoss()` | `double` | `holdingValue − totalCost` |
| `getProfitLossPercentage()` | `double` | `(profitLoss / totalCost) × 100` |
| `buyMore(int qty, double price)` | `void` | Recalculates weighted average buy price |
| `sellSome(int qty)` | `void` | Decrements share count |

---

#### 3. `Transaction.java`
An immutable record of a single buy or sell event.

| Field / Method | Type | Description |
|---|---|---|
| `timestamp` | `LocalDateTime` | Date and time of the trade |
| `type` | `String` | `"BUY"` or `"SELL"` |
| `symbol` | `String` | Stock ticker |
| `quantity` | `int` | Number of shares traded |
| `pricePerShare` | `double` | Trade price per share |
| `totalAmount` | `double` | `quantity × pricePerShare` |
| `getFormattedTimestamp()` | `String` | Returns `yyyy-MM-dd HH:mm:ss` string |

---

#### 4. `Investor.java`
Maintains the investor profile and executes all core business logic.

| Field / Method | Type | Description |
|---|---|---|
| `name` | `String` | Investor's display name |
| `balance` | `double` | Available cash |
| `portfolio` | `ArrayList<Portfolio>` | All active stock holdings |
| `transactionHistory` | `ArrayList<Transaction>` | Audit log of all trades |
| `buyStock(Stock s, int qty)` | `void` | Validates balance → deducts cash → updates/creates holding → logs transaction |
| `sellStock(Stock s, int qty)` | `void` | Validates ownership → credits cash → reduces/removes holding → logs transaction |
| `getPortfolioValue()` | `double` | Sum of all holding values |
| `getTotalAssets()` | `double` | `cash balance + portfolio value` |

---

#### 5. `PortfolioManager.java`
The dedicated persistence layer with two interchangeable back-ends.

| Method | Description |
|---|---|
| `save(investor, marketStocks)` | Persists full state to active back-end |
| `load(marketStocks)` | Restores state from active back-end |
| `hasSavedData()` | Checks whether a prior save file/database exists |
| `printStorageInfo()` | Displays active mode and file/db path |

**Auto-Fallback**: If the `sqlite-jdbc` JAR is absent at runtime, the manager silently switches to File I/O and notifies the user.

---

#### 6. `StockTradingPlatform.java`
The main orchestrator — contains the entry point, menu loop, GUI launcher, and input sanitizers.

| Method | Description |
|---|---|
| `readIntInput(...)` | Ensures integer input is within valid range; blocks non-numeric input |
| `readDoubleInput(...)` | Same as above but for decimals |
| `simulatePriceTicks(double pct)` | Micro-fluctuates market prices by up to ±1.5% |
| `simulateMarketVolatility()` | Triggers ±8% swings across all market stocks |
| `saveUserData()` | Delegates save call to `PortfolioManager` |
| `loadUserData()` | Delegates load call; handles legacy `portfolio_data.txt` migration |

---

## 💾 File Persistence Structure

### Mode 1 — File I/O (CSV) *(Default — no extra dependencies)*

Three human-readable CSV files are created in the project directory:

| File | Contents |
|---|---|
| `investor.csv` | Investor name, cash balance, and all market prices |
| `portfolio.csv` | One row per stock holding: symbol, quantity, average buy price |
| `transactions.csv` | Full trade history: timestamp, type, symbol, qty, price |

**`investor.csv`**
```
# investor.csv — Apex Stock Trading Platform
# name,balance
Alex Mercer,13162.6000
MARKET,AAPL,183.7400,185.5000
MARKET,MSFT,423.8600,420.2000
```

**`portfolio.csv`**
```
# portfolio.csv — Apex Stock Trading Platform
# symbol,quantity,averageBuyPrice
AAPL,10,183.7400
```

**`transactions.csv`**
```
# transactions.csv — Apex Stock Trading Platform
# timestamp,type,symbol,quantity,pricePerShare
2026-06-05T10:45:00,BUY,AAPL,10,183.7400
```

---

## 🗄️ SQLite Database Mode

When `sqlite-jdbc-3.53.1.0.jar` is on the classpath, users can select **Option 2** at startup. A single `trading_platform.db` file is created with four normalized tables:

| Table | Purpose |
|---|---|
| `investors` | Investor name and cash balance (single-user, `id = 1`) |
| `market_prices` | Current and previous price for every tracked stock |
| `holdings` | Active portfolio positions (symbol, qty, avg cost) |
| `transactions` | Immutable, append-only transaction ledger |

**Key properties:**
- ⚛️ **Atomic writes** — all changes committed inside a single SQL transaction; rolled back on any error.
- 📝 **Append-only transactions** — existing rows are never modified; only new trades are inserted.
- 🔄 **Auto-fallback** — missing JAR causes silent downgrade to File I/O with a user notification.

---

## ⚙️ Compilation & Execution

### Prerequisites

- **Java JDK 21+** installed and `javac` / `java` on your system `PATH`.
- *(Optional)* `sqlite-jdbc-3.53.1.0.jar` placed in the project folder for SQLite mode.

---

### Step 1 — Navigate to the Project Folder

```powershell
cd "C:\...\Stock Trading Platform"
```

---

### Step 2 — Compile

#### File I/O mode (no extra JARs needed)
```powershell
javac -encoding UTF-8 *.java
```

#### With SQLite support *(recommended)*
```powershell
javac -encoding UTF-8 -cp ".;sqlite-jdbc-3.53.1.0.jar" *.java
```

> **Tip:** Always compile with the SQLite JAR on the classpath. It does no harm if you choose File I/O at runtime.

---

### Step 3 — Run

#### File I/O mode
```powershell
java StockTradingPlatform
```

#### With SQLite support
```powershell
java -cp ".;sqlite-jdbc-3.53.1.0.jar" StockTradingPlatform
```

---

### Step 4 — Startup Prompts

Upon launch you will be prompted to choose two options:

```
1. Storage Mode  →  1 = CSV File I/O (default)  |  2 = SQLite Database
2. Interface Mode  →  1 = GUI (default)  |  2 = CLI
```

---

## 🎬 Sample Sessions

### 🆕 Starting a New Profile (CLI)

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

---

### 📊 Dashboard Menu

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

---

### 💰 Purchasing Stocks

```
Choose an option (1-9): 2

--- Buy Stock ---
Enter Stock Symbol: AAPL
Stock: AAPL (Apple Inc.) | Current Price: $183.74
Available Cash Balance: $15,000.00
Enter quantity to buy: 10
Success: Bought 10 shares of AAPL (Apple Inc.) at $183.74 per share.
```

---

### 📈 Portfolio Details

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

---

### ⚠️ Sell Validation

```
Choose an option (1-9): 3

--- Sell Stock ---
Enter Stock Symbol: AAPL
Stock: AAPL (Apple Inc.) | Current Price: $183.74
Owned Shares: 10 | Average Cost: $183.74
Enter quantity to sell: 15
Error: Insufficient shares. You own 10 shares, but tried to sell 15.
```

---

### 🗄️ Saving with SQLite

```
Choose storage option (1-2, Default 1): 2
[PortfolioManager] Storage back-end: SQLite (trading_platform.db)

...

Choose an option (1-9): 7
Portfolio data saved successfully (SQLITE mode).
```

---

## 📁 Project Structure

```
Stock Trading Platform/
│
├── Stock.java                    # Market security model
├── Portfolio.java                # Investor holding model (Composition with Stock)
├── Transaction.java              # Immutable trade record model
├── Investor.java                 # Core business logic — buy, sell, balance
├── PortfolioManager.java         # Persistence layer — CSV and SQLite back-ends
├── StockTradingPlatform.java     # Entry point, menu orchestration, GUI launcher
│
├── sqlite-jdbc-3.53.1.0.jar      # (Optional) SQLite JDBC driver
│
├── investor.csv                  # [Auto-generated] Investor state (File I/O mode)
├── portfolio.csv                 # [Auto-generated] Holdings (File I/O mode)
├── transactions.csv              # [Auto-generated] Trade history (File I/O mode)
├── trading_platform.db           # [Auto-generated] Full database (SQLite mode)
│
└── README.md                     # This file
```

---

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature-name`
3. Commit your changes: `git commit -m "Add: your feature description"`
4. Push to your branch: `git push origin feature/your-feature-name`
5. Open a Pull Request

---

## 📄 License

This project is licensed under the **MIT License** — free to use, modify, and distribute with attribution.

---

<div align="center">
  Built with ☕ Java · Designed to teach OOP principles through hands-on simulation
</div>
