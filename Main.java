package BANK_SYSTEM;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        // Hi guys so this is a demo of the database
        current_account current = new current_account();
        Thread t1 = new Thread(() -> current.deposit("alice", 500));
        t1.start();
        t1.join();
        System.out.println("done");
    }

}
