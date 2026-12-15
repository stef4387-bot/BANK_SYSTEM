package BANK_SYSTEM;

import java.sql.SQLException;

public class current_account extends Account {

    private static final Object LOCK = new Object();
    private final long overdraftLimit;

    public current_account(long overdraftLimit) {
        super("current_bal");
        this.overdraftLimit = overdraftLimit;
    }

    private long adjust(String customer, long delta) {
        String name = database_manager.clean(customer);
        synchronized (LOCK) {
            try {
                long total = database_manager.getbalance(name, type) + delta;
                if (total < -overdraftLimit) {
                    System.out.println("Insufficient funds");
                    return FAILED;
                }
                database_manager.update_balance(name, type, total);
                return total;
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
    }

    @Override
    public long deposit(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return FAILED;
        }
        return adjust(customer, amount);
    }

    @Override
    public long withdraw(String customer, long amount) {
        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return FAILED;
        }
        return adjust(customer, -amount);
    }
}