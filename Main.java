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
        Thread t1 = new Thread(() -> System.out.println("result: " + current.deposit("al", 500)));
        t1.start();
        t1.join();
        System.out.println("done");
    }

}
