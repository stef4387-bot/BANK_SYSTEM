package BANK_SYSTEM;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A savings account: meant for keeping money, not for daily spending.
 * - Deposits must be at least MIN_DEPOSIT
 * - MIN_BALANCE cannot be withdrawn
 * - Only MAX_WITHDRAWALS withdrawals are allowed per month
 * - Interest is tiered and can be added once per month
 */
public class Saving_accounts extends Account {
    private static final long MIN_DEPOSIT = 100;
    private static final long MIN_BALANCE = 1000;
    private static final int MAX_WITHDRAWALS = 4;

    // Kept in memory (shared by all objects), so these reset when the program stops
    private static final Map<String, List<String>> history = new HashMap<>();
    private static final Map<String, Integer> withdrawals = new HashMap<>(); // key: name + month
    private static final Map<String, YearMonth> lastInterest = new HashMap<>();
    private static final Object LOCK = new Object();

    public Saving_accounts() {
        super("savings_bal");
    }

    // Opens a savings account for a customer who already exists
    public boolean open(String customer) {
        String name = database_manager.clean(customer);
        try {
            if (database_manager.open_account(name, type)) {
                record(name, "Savings account opened");
                return true;
            }
            System.out.println("Could not open: user not found or already has a savings account");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public long deposit(String customer, long amount) {
        String name = database_manager.clean(customer);
        synchronized (LOCK) {
            if (amount < MIN_DEPOSIT) {
                return reject(name, "Minimum deposit is " + MIN_DEPOSIT);
            }
            long total = super.deposit(name, amount);
            if (total >= 0) {
                record(name, "Deposit of " + amount + ", balance " + total);
            }
            return total;
        }
    }

    @Override
    public long withdraw(String customer, long amount) {
        String name = database_manager.clean(customer);
        synchronized (LOCK) {
            if (amount <= 0) {
                return reject(name, "Please enter a valid amount");
            } // reject if amount is less than or equal to 0

            long balance = getBalance(name);
            if (balance < 0) {
                return -1;
            }

            String key = name + ":" + YearMonth.now();// creates unique identifier
            int used = withdrawals.getOrDefault(key, 0);//
            if (used >= MAX_WITHDRAWALS) {
                return reject(name, "Monthly limit of " + MAX_WITHDRAWALS + " withdrawals reached");
            } // reject if limitation is reached

            long available = Math.max(0, balance - MIN_BALANCE);// return available amount
            if (amount > available) {
                return reject(name, "Insufficient funds. You can withdraw up to " + available
                        + " (minimum balance is " + MIN_BALANCE + ")");
            } // reject if balance is less that minimum

            long total = super.withdraw(name, amount);
            // update withdrawal count and record transaction
            if (total >= 0) {
                withdrawals.put(key, used + 1);
                record(name, "Withdrawal of " + amount + ", balance " + total);
            }
            return total;
        }
    }

    // returns rate depending on your amount
    public double getInterestRate(long balance) {
        if (balance < MIN_BALANCE)
            return 0.0;
        if (balance < 50_000)
            return 0.03;
        if (balance < 200_000)
            return 0.04;
        return 0.05;
    }

    // One month of interest, rounded down to a whole number
    public long calculateInterest(String customer) {
        long balance = getBalance(database_manager.clean(customer));
        if (balance < 0) {
            return FAILED;
        }
        return (long) (balance * getInterestRate(balance) / 12);
    }

    // Pays the monthly interest into the account
    public long addInterest(String customer) {
        String name = database_manager.clean(customer);
        synchronized (LOCK) {
            YearMonth month = YearMonth.now();
            if (month.equals(lastInterest.get(name))) {
                return reject(name, "Interest has already been added this month");
            }

            long interest = calculateInterest(name);
            if (interest <= 0) {
                return reject(name, "No interest earned");
            }

            // super.deposit, because interest may be less than MIN_DEPOSIT
            long total = super.deposit(name, interest);
            if (total >= 0) {
                lastInterest.put(name, month);
                record(name, "Interest of " + interest + ", balance " + total);
            }
            return total;
        }
    }

    public void displayAccount(String customer) {
        String name = database_manager.clean(customer);
        synchronized (LOCK) {
            long balance = getBalance(name);
            if (balance < 0) {
                return;
            }
            int used = withdrawals.getOrDefault(name + ":" + YearMonth.now(), 0);

            System.out.println("----- SAVINGS ACCOUNT -----");
            System.out.println("Owner: " + name);
            System.out.println("Balance: " + balance);
            System.out.println("Available to withdraw: " + Math.max(0, balance - MIN_BALANCE));
            System.out.println("Interest rate: " + Math.round(getInterestRate(balance) * 100) + "% per year");
            System.out.println("Withdrawals left this month: " + (MAX_WITHDRAWALS - used));
            System.out.println("History:");
            for (String entry : history.getOrDefault(name, List.of())) {
                System.out.println("  " + entry);
            }
        }
    }

    // Returns -1 and prints the reason if the balance cannot be read
    private long getBalance(String name) {
        try {
            return database_manager.getbalance(name, type);
        } catch (IllegalArgumentException e) {
            System.out.println("Please enter a valid user");
        } catch (IllegalStateException e) {
            System.out.println("You don't have this type of account");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return FAILED;
    }

    private long reject(String name, String reason) {
        System.out.println(reason);
        record(name, "REJECTED: " + reason);
        return FAILED;
    }

    private void record(String name, String message) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        synchronized (LOCK) {
            // get the customer's list and if its not there make it first.
            history.computeIfAbsent(name, k -> new ArrayList<>()).add(time + "  " + message);
        }

    }
}
