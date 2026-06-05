import java.sql.*;

/**
 * Quick verification utility — confirms SQLite JDBC driver is
 * installed and can open a real in-memory database.
 * Run with:
 *   javac -cp ".;sqlite-jdbc-3.53.1.0.jar" CheckSQLite.java
 *   java  -cp ".;sqlite-jdbc-3.53.1.0.jar" CheckSQLite
 */
public class CheckSQLite {
    public static void main(String[] args) {
        System.out.println("=== SQLite JDBC Installation Check ===\n");

        // 1. Check driver class is loadable
        try {
            Class<?> driverClass = Class.forName("org.sqlite.JDBC");
            System.out.println("[OK] Driver class found   : " + driverClass.getName());
        } catch (ClassNotFoundException e) {
            System.out.println("[FAIL] Driver class NOT found.");
            System.out.println("       Make sure sqlite-jdbc-3.53.1.0.jar is in the classpath.");
            return;
        }

        // 2. Open an in-memory SQLite database
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            System.out.println("[OK] In-memory DB opened  : jdbc:sqlite::memory:");

            // 3. Run a simple SQL statement
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE TABLE test (id INTEGER PRIMARY KEY, value TEXT)");
                stmt.executeUpdate("INSERT INTO test VALUES (1, 'Hello from SQLite!')");
                try (ResultSet rs = stmt.executeQuery("SELECT value FROM test WHERE id = 1")) {
                    if (rs.next()) {
                        System.out.println("[OK] SQL query result     : " + rs.getString("value"));
                    }
                }
            }

            // 4. Print driver version
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("[OK] JDBC driver version  : "
                    + meta.getDriverName() + " " + meta.getDriverVersion());
            System.out.println("[OK] SQLite library ver   : "
                    + meta.getDatabaseProductVersion());

        } catch (SQLException e) {
            System.out.println("[FAIL] Could not connect to SQLite: " + e.getMessage());
            return;
        }

        System.out.println("\n✔  SQLite JDBC is correctly installed and working.");
        System.out.println("   You can safely choose Option 2 (SQLite) at platform startup.\n");
    }
}
