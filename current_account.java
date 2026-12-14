package BANK_SYSTEM;

public class current_account extends Account {

    private static final long MONTHLY_FEE = 100;

    private final long overdraftLimit;

    public current_account(long overdraftLimit) {
        super("current_bal");
        this.overdraftLimit = overdraftLimit;
    }

    @Override
    protected long minimumBalance() {
        return -overdraftLimit;
    }

    @Override
    public long calculateInterest(String customer) {
        return 0;
    }

    public long chargeMonthlyFee(String customer) {
        return withdraw(customer, MONTHLY_FEE);
    }

    public long getOverdraftLimit() {
        return overdraftLimit;
    }
}