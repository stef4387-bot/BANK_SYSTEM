package BANK_SYSTEM;

public class fixed_deposit_account extends Account {
    public fixed_deposit_account(){
        super("fixed_balance");
    }
    private static final long MINIMUM_BALANCE = 1000;
    private int check = 0,limit = 0,limit1 = 0;

    private int months(int months) {
        this.months = months;
        return months;
    }

    public long calculateInterest(String customer,int months) {
        long balance = getBalance(customer);
        long total = 0;
        int interestRate;
        if (months < 12) {
            interestRate = 3; // 3% interest rate for less than 12 months
        } else if (months < 24) {
            interestRate = 4; // 4% interest rate for 12 to 24 months
        } else {
            interestRate = 5; // 5% interest rate for more than 24 months
        }
        if(check === 0){
            check = 1;
            months(months);
            total = (balance * interestRate / 100 * months);
            change(customer, total);
        }
        else{
            System.out.println("Interest already calculated for this account.");
        }
        return total;
    }
    @Override
    protected long withdraw(String customer, long amount) {
        calculateInterest(customer, months);
        limit++;
        if(limit > 3){
            System.out.println("Withdrawal not allowed limit reached.");
            return 0;
        }
        return super.withdraw(customer, amount);
    }
    protected long deposit(String customer, long amount) {
        calculateInterest(customer, months);
        if (limit1 == 0) {
            limit1++;
            return super.deposit(customer, amount);
            
        }
        else {
            System.out.println("Deposit not allowed after the first deposit.");
            return 0;
        }
    }


    
    
}
