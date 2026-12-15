package BANK_SYSTEM;

import java.sql.*;
import java.util.Set;

public class database_manager {
    private static final Set<String> TYPES = Set.of("current_bal", "savings_bal", "fixed_bal");
    private static final String URL = "jdbc:mysql://localhost:3306/banking_customer_data";

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, "root", "");
    }

    // package-private so Account can check its type name when it is created
    static void checkType(String type) {
        if (!TYPES.contains(type))
            throw new IllegalArgumentException("No such account type: " + type);
    }

    public static String clean(String owner) {
        if (owner == null) throw new IllegalArgumentException("Owner is required");
        return owner.trim().toLowerCase();
    }

    public static void create_user(String owner) throws SQLException {
        String sql = "INSERT INTO customers (owner) VALUES (?)";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clean(owner));
            ps.executeUpdate();   // throws SQLException if the name is taken
        }
    }

    public static boolean open_account(String owner, String type) throws SQLException {
        checkType(type);
        String sql = "UPDATE customers SET `" + type + "` = 0 WHERE owner = ? AND `" + type + "` IS NULL";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clean(owner));
            return ps.executeUpdate() == 1;
        }
    }

    public static long getbalance(String owner, String type) throws SQLException {
        checkType(type);
        String sql = "SELECT `" + type + "` FROM customers WHERE owner = ?";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clean(owner));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("No user " + owner);
                long value = rs.getLong(1);
                if (rs.wasNull()) throw new IllegalStateException("No " + type + " account");
                return value;
            }
        }
    }

    public static void update_balance(String owner, String type, long newBalance) throws SQLException {
        checkType(type);
        String sql = "UPDATE customers SET `" + type + "` = ? WHERE owner = ?";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, newBalance);
            ps.setString(2, clean(owner));
            if (ps.executeUpdate() == 0)
                throw new IllegalArgumentException("No user " + owner);
        }
    }
}