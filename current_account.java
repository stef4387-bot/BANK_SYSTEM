package BANK_SYSTEM;

public class current_account extends Account {

    private long overdraftLimit;

    public current_account(long overdraftLimit) {
        super("Current");

        if (overdraftLimit < 0) {
            throw new IllegalArgumentException("Overdraft limit cannot be negative.");
        }

        this.overdraftLimit = overdraftLimit;
    }

    @Override
    public long withdraw(String customer, long amount) {

        if (amount <= 0) {
            System.out.println("Please enter a valid amount");
            return -1;
        }

        return changeBalance(customer, -amount, -overdraftLimit);
    }

    public long getOverdraftLimit() {

        return overdraftLimit;
    }

    public long calculateInterest() {

        return 0;
    }
}
