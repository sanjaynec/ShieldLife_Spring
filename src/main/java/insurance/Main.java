package insurance;

import java.util.Scanner;
import java.util.InputMismatchException;

import insurance.people.*;
import insurance.auth.*;
import insurance.system.Dashboard;

public class Main {

    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        insurance.datastore.DataStore.loadData();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            insurance.datastore.DataStore.saveData();
        }));

        while (true) {

            System.out.println("\n===== INSURANCE SYSTEM =====");
            System.out.println("1. User Register");
            System.out.println("2. User Login");
            System.out.println("3. Admin Login");
            System.out.println("4. Exit");

            System.out.print("Enter choice: ");
            int choice;
            try {
                choice = sc.nextInt();
            } catch (InputMismatchException e) {
                System.out.println("[ERROR] Invalid input. Please enter a number (1-4).");
                sc.nextLine(); // flush bad token
                continue;
            }

            switch (choice) {

                case 1:
                    registerUser();
                    break;

                case 2:
                    userLogin();
                    break;

                case 3:
                    adminLogin();
                    break;

                case 4:
                    System.out.println("Saving data and exiting system...");
                    insurance.datastore.DataStore.saveData();
                    System.exit(0);

                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // ---------------- REGISTER ----------------

    static void registerUser() {

        System.out.println("\n--- NEW USER REGISTRATION ---");

        // Generate a simple ID or ask (using timestamp for uniqueness in this simple
        // version)
        String id = "U" + System.currentTimeMillis() % 10000;

        System.out.print("Enter Full Name: ");
        sc.nextLine(); // consume newline
        String name = sc.nextLine();

        System.out.print("Enter Age: ");
        int age = sc.nextInt();

        System.out.print("Enter Gender: ");
        String gender = sc.next();

        System.out.print("Enter Phone: ");
        String phone = sc.next();

        System.out.print("Enter Username: ");
        String uname = sc.next();

        System.out.print("Enter Password: ");
        String pass = sc.next();

        User user = new User(id, name, age, gender, phone, uname, pass);
        UserAuth.register(user);
    }

    // ---------------- USER LOGIN ----------------

    static void userLogin() {

        System.out.print("Username: ");
        String uname = sc.next();

        System.out.print("Password: ");
        String pass = sc.next();

        User user = UserAuth.login(uname, pass);

        if (user == null) {
            System.out.println("Invalid login credentials!");
            return;
        }

        System.out.println("Login successful!");

        // Delegate to Dashboard in system package
        Dashboard.userMenu(user);
    }

    // ---------------- ADMIN LOGIN ----------------

    static void adminLogin() {

        System.out.print("Username: ");
        String uname = sc.next();

        System.out.print("Password: ");
        String pass = sc.next();

        Admin admin = AdminAuth.login(uname, pass);

        if (admin == null) {
            System.out.println("Invalid admin login!");
            return;
        }

        System.out.println("Admin login successful!");

        // Delegate to Dashboard
        Dashboard.adminMenu(admin);
    }
}
