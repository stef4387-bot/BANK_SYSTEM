package BANK_SYSTEM;

import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class fixe_deposit_account extends Account {
    private static final int MAX_WITHDRAWALS = 3;

    // Kept per customer (the old int fields were shared by every customer).
    // In memory only, so these reset when the program stops.
    private static final Set<String> deposited = ConcurrentHashMap.newKeySet();
    private static final Set<String> interestDone = ConcurrentHashMap.newKeySet();
    private static final Map<String, Integer> withdrawals = new ConcurrentHashMap<>();

    public fixe_deposit_account() {
        super("fixed_bal"); // must match the column name in the database
    }

    // Calculates AND pays the interest, once per customer. Returns the interest paid, or FAILED.
    public long calculateInterest(String customer, int months) throws SQLException {
        if (months <= 0) {
            System.out.println("Please enter a valid number of months");
            return FAILED;
        }
        String name = database_manager.clean(customer);
        synchronized (lockFor(name, type)) {
            if (interestDone.contains(name)) {
                System.out.println("Interest already calculated for this account.");
                return FAILED;
            }

            long balance;
            try {
                balance = database_manager.getbalance(name, type);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter a valid user");
                return FAILED;
            } catch (IllegalStateException e) {
                System.out.println("You don't have this type of account");
                return FAILED;
            }

            int interestRate;
            if (months < 12) {
                interestRate = 3; // 3% interest rate for less than 12 months
            } else if (months < 24) {
                interestRate = 4; // 4% interest rate for 12 to 24 months
            } else {
                interestRate = 5; // 5% interest rate for more than 24 months
            }

            long interest = balance * interestRate * months / 1200;

            if (change(name, interest) == FAILED) {
                return FAILED; // do not use up the one-time interest if it failed
            }
            interestDone.add(name);
            return interest;
        }
    }

    @Override
    public long withdraw(String customer, long amount) {
        String name = database_manager.clean(customer);
        synchronized (lockFor(name, type)) {
            int used = withdrawals.getOrDefault(name, 0);
            if (used >= MAX_WITHDRAWALS) {
                System.out.println("Withdrawal not allowed limit reached.");
                return FAILED;
            }
            long total = super.withdraw(name, amount);
            if (total != FAILED) {
                withdrawals.put(name, used + 1); // only successful withdrawals count
            }
            return total;
        }
    }

    @Override
    public long deposit(String customer, long amount) {
        String name = database_manager.clean(customer);
        synchronized (lockFor(name, type)) {
            if (deposited.contains(name)) {
                System.out.println("Deposit not allowed after the first deposit.");
                return FAILED;
            }
            long total = super.deposit(name, amount);
            if (total != FAILED) {
                deposited.add(name); // only a successful deposit uses up the one allowed
            }
            return total;
        }
    }
}
