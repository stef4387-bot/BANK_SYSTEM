package BANK_SYSTEM;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;

public class Account {
    protected final String type;
    private static final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    protected Account(String type) {
        this.type = type;
    }

    private static Object lockFor(String owner, String type) {
        return locks.computeIfAbsent(owner + ":" + type, k -> new Object());
    }
    
    protected long minimumBalance() {
    return 0;//Lowest balance an a/c may reach.
}
    private long change(String customer, long delta) {
        String name = database_manager.clean(customer);
        try {
            synchronized (lockFor(name, type)) {
                long total = database_manager.getbalance(name, type) + delta;
                if (total < minimumBalance()) {    
                    System.out.println("Insufficient funds");
                    return -1;
                }
                database_manager.update_balance(name, type, total);
                return total;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Please enter a valid user");
            return -1;
        } catch (IllegalStateException e) {
            System.out.println("You don't have this type of account");
            return -1;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return -1;
        }
    }

    public long deposit(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return -1;
        }
        return change(customer, amount);
    }

    public long withdraw(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return -1;
        }
        return change(customer, -amount);
    }
}
