package insurance.service;

import insurance.datastore.DataStore;
import insurance.people.Person;
import insurance.people.User;
import insurance.policy.EnrolledPolicy;
import insurance.policy.HealthInsurancePolicy;
import insurance.policy.LifeInsurancePolicy;
import insurance.policy.VehicleInsurancePolicy;
import insurance.policy.InsurancePolicy;
import insurance.util.FileManager;

import java.time.LocalDate;
import java.util.InputMismatchException;
import java.util.Scanner;

public class EnrollmentService {

    /**
     * Enroll a user in a policy.
     * Generates a Policy Certificate and logs wallet transactions on success.
     * Returns true on successful enrollment, false on any failure.
     */
    public static boolean enroll(User mainUser, Person beneficiary, InsurancePolicy policy,
            double specificData, boolean isHighRisk, Scanner sc) {

        // ── High-risk check ────────────────────────────────────────────
        if (isHighRisk) {
            System.out.println("\n!!! ENROLLMENT DECLINED !!!");
            System.out.println("Based on the provided health/habit details, we cannot offer this policy.");
            System.out.println("Reason: High Risk Assessment (All negative factors present).");
            return false;
        }

        // ── Calculate premium ──────────────────────────────────────────
        double annualPremium;
        double monthlyPremium;

        try {
            annualPremium  = policy.calculatePremium(beneficiary.getAge(), specificData);
            monthlyPremium = annualPremium / 12.0;
        } catch (ArithmeticException e) {
            System.out.println("[ERROR] Premium calculation failed: " + e.getMessage());
            return false;
        } catch (Exception e) {
            System.out.println("[ERROR] Unexpected error during premium calculation: " + e.getMessage());
            return false;
        }

        // ── Personalized summary ───────────────────────────────────────
        System.out.println("\n========================================");
        System.out.println("         YOUR POLICY SUMMARY");
        System.out.println("========================================");
        System.out.println("Dear " + mainUser.getName() + ",");
        System.out.println();

        if (policy instanceof HealthInsurancePolicy) {
            System.out.println("You are enrolling in the \"" + policy.getPolicyName() + "\" health insurance plan.");
            System.out.println("This policy provides comprehensive health coverage of INR "
                    + String.format("%.0f", policy.getCoverageAmount())
                    + " for " + beneficiary.getName() + ".");
            System.out.println("Whether it's hospitalization, surgeries, or day-care procedures,");
            System.out.println("you are fully protected. Your peace of mind is our priority.");

        } else if (policy instanceof LifeInsurancePolicy) {
            System.out.println("You are enrolling in the \"" + policy.getPolicyName() + "\" life insurance plan.");
            System.out.println("Your family will receive a guaranteed payout of INR "
                    + String.format("%.0f", policy.getCoverageAmount())
                    + " secured under " + beneficiary.getName() + "'s name.");
            System.out.println("No matter what life brings, your loved ones will always be financially secure.");

        } else if (policy instanceof VehicleInsurancePolicy) {
            System.out.println("You are enrolling in the \"" + policy.getPolicyName() + "\" vehicle insurance plan.");
            System.out.println("Your vehicle is protected with coverage up to INR "
                    + String.format("%.0f", policy.getCoverageAmount()) + ".");
            System.out.println("From accidents to theft, you can drive with complete confidence.");

        } else {
            System.out.println("You are enrolling in the \"" + policy.getPolicyName() + "\" insurance plan.");
            System.out.println("Coverage provided: INR " + String.format("%.0f", policy.getCoverageAmount()) + ".");
        }

        System.out.println();
        System.out.println("--- PAYMENT BREAKDOWN ---");
        System.out.printf("  Annual Premium  : INR %.2f%n", annualPremium);
        System.out.printf("  Monthly Payment : INR %.2f / month%n", monthlyPremium);
        System.out.println("  Policy Duration : 1 Year (Auto-renewable)");
        System.out.println("  Start Date      : " + LocalDate.now());
        System.out.println("  End Date        : " + LocalDate.now().plusYears(1));
        System.out.println("-----------------------------------------");
        System.out.printf("  Your Wallet Balance : INR %.2f%n", mainUser.getWalletBalance());
        System.out.println("=========================================");

        // ── Claim process info ─────────────────────────────────────────
        System.out.println("\n--- CLAIM PROCESS ---");
        System.out.println("1. Login > File a Claim > Enter Policy ID & Amount.");
        System.out.println("2. Upload necessary documents.");
        System.out.println("3. Admin reviews and approves within 48 hours.");

        // ── Payment method selection ───────────────────────────────────
        System.out.println("\n--- SELECT PAYMENT METHOD ---");
        System.out.println("1. Wallet (Balance: INR " + String.format("%.2f", mainUser.getWalletBalance()) + ")");
        System.out.println("2. Add Money to Wallet");
        System.out.println("3. Cancel Enrollment");
        System.out.print("Select Payment Method: ");

        int payChoice;
        try {
            payChoice = sc.nextInt();
        } catch (InputMismatchException e) {
            System.out.println("[ERROR] Invalid input. Please enter a number.");
            sc.nextLine(); // flush
            return false;
        }

        if (payChoice == 3) {
            System.out.println("Enrollment cancelled by user.");
            return false;
        }

        if (payChoice == 2) {
            System.out.print("Enter amount to add to Wallet (INR): ");
            double topUp;
            try {
                topUp = sc.nextDouble();
            } catch (InputMismatchException e) {
                System.out.println("[ERROR] Invalid amount entered.");
                sc.nextLine();
                return false;
            }

            if (topUp <= 0) {
                System.out.println("[ERROR] Amount must be positive. Enrollment cancelled.");
                return false;
            }

            mainUser.addToWallet(topUp);
            System.out.printf("Wallet topped up! New Balance: INR %.2f%n", mainUser.getWalletBalance());

            // Log wallet credit
            FileManager.appendWalletTransaction(
                    mainUser, "CREDIT", topUp, "Manual Top-Up", mainUser.getWalletBalance());
        }

        // ── Payment confirmation ───────────────────────────────────────
        System.out.println("\nPayment Amount: INR " + String.format("%.2f", annualPremium) + " (Annual)");
        System.out.print("Confirm payment from Wallet? (1. Yes / 2. No): ");

        int confirm;
        try {
            confirm = sc.nextInt();
        } catch (InputMismatchException e) {
            System.out.println("[ERROR] Invalid input for confirmation.");
            sc.nextLine();
            return false;
        }

        if (confirm != 1) {
            System.out.println("Payment not confirmed. Enrollment cancelled.");
            return false;
        }

        // ── Wallet deduction ───────────────────────────────────────────
        boolean paymentSuccess = mainUser.deductFromWallet(annualPremium);

        if (!paymentSuccess) {
            System.out.println("\n!!! PAYMENT FAILED !!!");
            System.out.printf(
                    "Insufficient Wallet Balance. Required: INR %.2f | Available: INR %.2f%n",
                    annualPremium, mainUser.getWalletBalance());
            System.out.println("Please add money to your wallet (Option 2) and try again.");
            return false;
        }

        // ── Processing animation ───────────────────────────────────────
        System.out.print("\nProcessing Payment");
        for (int i = 0; i < 3; i++) {
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // restore interrupt flag
            }
            System.out.print(".");
        }
        System.out.println(" DONE!");

        // Generate transaction ID
        String txnId = "TXN" + System.currentTimeMillis();

        System.out.println("\n--- PAYMENT SUCCESSFUL ---");
        System.out.printf("Amount Paid     : INR %.2f%n", annualPremium);
        System.out.printf("Wallet Balance  : INR %.2f  (Remaining)%n", mainUser.getWalletBalance());
        System.out.println("Transaction ID  : " + txnId);

        // ── Create EnrolledPolicy object ───────────────────────────────
        EnrolledPolicy enrolledPolicy = new EnrolledPolicy(
                policy.getPolicyId(),
                policy.getPolicyName(),
                monthlyPremium,
                LocalDate.now(),
                1,
                policy.getCoverageAmount());

        mainUser.enrollPolicy(enrolledPolicy);
        policy.incrementEnrollment();

        // ── Record enrollment globally for admin ───────────────────────
        String pType = policy instanceof VehicleInsurancePolicy ? "Vehicle"
                : policy instanceof HealthInsurancePolicy ? "Health" : "Life";

        DataStore.enrollments.add(new DataStore.EnrollmentRecord(
                mainUser, policy.getPolicyId(), policy.getPolicyName(), pType, annualPremium));

        // ── Log wallet DEBIT transaction ───────────────────────────────
        FileManager.appendWalletTransaction(
                mainUser,
                "DEBIT",
                annualPremium,
                "Policy Premium - " + policy.getPolicyId(),
                mainUser.getWalletBalance());

        // ── Generate Policy Certificate ────────────────────────────────
        FileManager.generatePolicyCertificate(
                mainUser,
                beneficiary.getName(),
                enrolledPolicy,
                annualPremium,
                monthlyPremium,
                txnId,
                pType);

        System.out.println("\n!!! CONGRATULATIONS !!!");
        System.out.println("Policy Enrolled Successfully for " + beneficiary.getName() + "!");
        System.out.println("Linked to Account Holder: " + mainUser.getName());
        System.out.println("\nYour documents (Certificate & Wallet Statement) have been saved in the");
        System.out.println("'user_documents/" + mainUser.getUsername() + "/' folder. Keep them safe as proof of insurance!");
        return true;
    }
}
