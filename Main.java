package BANK_SYSTEM;

import java.sql.SQLException;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        // Hi guys so this is a demo of the database
        try {
            database_manager.create_user("al");
        } catch (SQLException e) {
            System.out.println("create_user: " + e.getMessage()); // e.g. alice already exists
        }
        current_account current = new current_account(0); // overdraft limit of 0
        Saving_accounts savings = new Saving_accounts();
        fixe_deposit_account fixed = new fixe_deposit_account();
        Thread t1 = new Thread(() -> System.out.println("result: " + savings.deposit("al", 500)));
        Thread t2 = new Thread(() -> System.out.println("result: " + current.deposit("al", 500)));
        Thread t3 = new Thread(() -> System.out.println("result: " + fixed.deposit("al", 500)));
        t1.start();
        t1.join();
        t2.start();
        t2.join();
        t3.start();
        t3.join();
        System.out.println("done");
    }

}
