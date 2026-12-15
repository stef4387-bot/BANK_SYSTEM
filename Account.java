package BANK_SYSTEM;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;

public abstract class Account {
    // Returned by deposit / withdraw / change when an operation fails.
    // It is not -1 because an overdrawn current account can have a real balance of -1.
    // Always test with == FAILED or != FAILED, never with < 0.
    public static final long FAILED = Long.MIN_VALUE;

    protected final String type;
    private static final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    protected Account(String type) {
        database_manager.checkType(type); // fail fast if a subclass uses a wrong column name
        this.type = type;
    }

    protected static Object lockFor(String owner, String type) {
        return locks.computeIfAbsent(owner + ":" + type, k -> new Object());
    }

    protected long minimumBalance() {
        return 0; // Lowest balance an a/c may reach.
    }

    // Opens this type of account for a customer who already exists
    public boolean open(String customer) {
        try {
            String name = database_manager.clean(customer);
            if (database_manager.open_account(name, type)) {
                return true;
            }
            System.out.println("Could not open: user not found or already has this account");
        } catch (IllegalArgumentException e) {
            System.out.println("Please enter a valid user");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return false;
    }

    protected long change(String customer, long delta) {
        try {
            String name = database_manager.clean(customer);
            synchronized (lockFor(name, type)) {
                long total = database_manager.getbalance(name, type) + delta;
                if (total < minimumBalance()) {
                    System.out.println("Insufficient funds");
                    return FAILED;
                }
                database_manager.update_balance(name, type, total);
                return total;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Please enter a valid user");
            return FAILED;
        } catch (IllegalStateException e) {
            System.out.println("You don't have this type of account");
            return FAILED;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return FAILED;
        }
    }

    public long deposit(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return FAILED;
        }
        return change(customer, amount);
    }

    public long withdraw(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return FAILED;
        }
        return change(customer, -amount);
    }
}
