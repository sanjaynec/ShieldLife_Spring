package insurance.system;

import java.util.Scanner;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import insurance.claim.*;
import insurance.datastore.DataStore;
import insurance.people.*;
import insurance.policy.*;
import insurance.service.*;
import insurance.util.FileManager;

public class Dashboard {

    static Scanner sc = new Scanner(System.in);

    // ----------------------------------------
    // USER MENU
    // ----------------------------------------

    public static void userMenu(User user) {

        while (true) {

            String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy  HH:mm:ss"));
            System.out.println("\n===== USER DASHBOARD =====");
            System.out.println("  Date & Time  : " + now);
            System.out.println("  Hello, " + user.getName() + "!");
            System.out.printf("  Wallet       : INR %.2f%n", user.getWalletBalance());
            System.out.println("---------------------------");
            System.out.println("1. View Available Policies");
            System.out.println("2. Enroll in Policy");
            System.out.println("3. View My Enrollments");
            System.out.println("4. File a Claim");
            System.out.println("5. View My Claims");
            System.out.println("6. Add Money to Wallet");
            System.out.println("7. Export My Bills");
            System.out.println("8. Logout");

            System.out.print("Enter choice: ");
            int choice;
            try {
                choice = sc.nextInt();
            } catch (InputMismatchException e) {
                System.out.println("[ERROR] Please enter a valid number.");
                sc.nextLine();
                continue;
            }

            switch (choice) {

                case 1:
                    viewPoliciesByType();
                    break;

                case 2:
                    handleEnrollment(user);
                    break;

                case 3:
                    user.viewEnrolledPolicies();
                    break;

                case 4:
                    System.out.print("Enter Policy ID for Claim: ");
                    String cpid = sc.next();
                    System.out.print("Enter Claim Amount: ");
                    double amt = sc.nextDouble();
                    ClaimService.fileClaim(user, cpid, amt);
                    break;

                case 5:
                    ClaimService.viewUserClaims(user);
                    break;

                case 6:
                    System.out.print("Enter amount to add to Wallet (INR): ");
                    try {
                        double topUp = sc.nextDouble();
                        if (topUp > 0) {
                            user.addToWallet(topUp);
                            System.out.printf("Wallet topped up! New Balance: INR %.2f%n", user.getWalletBalance());
                            FileManager.appendWalletTransaction(
                                    user, "CREDIT", topUp, "Manual Top-Up", user.getWalletBalance());
                        } else {
                            System.out.println("[ERROR] Amount must be positive.");
                        }
                    } catch (InputMismatchException e) {
                        System.out.println("[ERROR] Invalid amount. Please enter a number.");
                        sc.nextLine();
                    }
                    break;

                case 7:
                    exportUserBills(user);
                    break;

                case 8:
                    System.out.println("Logging out...");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    private static void viewPoliciesByType() {
        System.out.println("\n--- SELECT POLICY TYPE ---");
        System.out.println("1. Vehicle Insurance");
        System.out.println("2. Health Insurance");
        System.out.println("3. Life Insurance");
        System.out.println("4. Show All");
        System.out.print("Choice: ");
        int typeChoice = sc.nextInt();

        System.out.println("\n--- SORT OPTIONS ---");
        System.out.println("1. Default");
        System.out.println("2. Sort by Rating (High to Low)");
        System.out.println("3. Sort by Premium (Low to High)");
        System.out.print("Choice: ");
        int sortChoice = sc.nextInt();

        if (sortChoice == 2)
            PolicyService.sortByRating();
        else if (sortChoice == 3)
            PolicyService.sortByPremium();

        if (typeChoice == 1)
            PolicyService.filterByType("Vehicle");
        else if (typeChoice == 2)
            PolicyService.filterByType("Health");
        else if (typeChoice == 3)
            PolicyService.filterByType("Life");
        else
            PolicyService.showAllPolicies();
    }

    // ---------------- INDIVIDUAL ENROLLMENT LOGIC ----------------

    private static void handleEnrollment(User user) {

        // 1. Filter by Type First
        System.out.println("\n--- START ENROLLMENT ---");
        System.out.println("Which type of policy do you want to enroll in?");
        System.out.println("1. Vehicle Insurance");
        System.out.println("2. Health Insurance");
        System.out.println("3. Life Insurance");
        System.out.print("Choice: ");
        int typeChoice = sc.nextInt();

        String typeFilter = "";
        if (typeChoice == 1)
            typeFilter = "Vehicle";
        else if (typeChoice == 2)
            typeFilter = "Health";
        else if (typeChoice == 3)
            typeFilter = "Life";
        else {
            System.out.println("Invalid Type.");
            return;
        }

        // 2. Show Filtered List and Map to Original Index
        System.out.println("\n--- AVAILABLE " + typeFilter.toUpperCase() + " POLICIES ---");
        ArrayList<InsurancePolicy> allPolicies = DataStore.policies;
        ArrayList<InsurancePolicy> filteredList = new ArrayList<>();

        int displayIndex = 1;
        for (InsurancePolicy p : allPolicies) {
            boolean match = false;
            if (typeFilter.equals("Vehicle") && p instanceof VehicleInsurancePolicy)
                match = true;
            else if (typeFilter.equals("Health") && p instanceof HealthInsurancePolicy)
                match = true;
            else if (typeFilter.equals("Life") && p instanceof LifeInsurancePolicy)
                match = true;

            if (match) {
                System.out.println(displayIndex + ". " + p.getPolicyName() + " (Rating: "
                        + String.format("%.1f", p.getRating()) + " | Enrolled: " + p.getEnrolledCount() + ")");
                filteredList.add(p);
                displayIndex++;
            }
        }

        if (filteredList.isEmpty()) {
            System.out.println("No policies available for this type.");
            return;
        }

        System.out.print("Select Policy Number: ");
        int selection = sc.nextInt();

        if (selection < 1 || selection > filteredList.size()) {
            System.out.println("Invalid Selection.");
            return;
        }

        InsurancePolicy selectedPolicy = filteredList.get(selection - 1);
        System.out.println("\n--- SELECTED POLICY DETAILS ---");
        selectedPolicy.displayFullDetails();
        System.out.println("\nProceeding to Enrollment...");

        Person beneficiary = user; // Default to user (owner)
        double specificData = 0.0;
        boolean isHighRisk = false;

        // 3. Logic Split based on Policy Type
        if (selectedPolicy instanceof VehicleInsurancePolicy) {

            // Cast to access specific fields
            VehicleInsurancePolicy vp = (VehicleInsurancePolicy) selectedPolicy;

            System.out.println("\n--- ENTER VEHICLE DETAILS ---");
            System.out.println("Select User Vehicle Type:");
            System.out.println("1. Car");
            System.out.println("2. Bike");
            System.out.println("3. Other");
            System.out.print("Choice: ");
            int vChoice = sc.nextInt();

            String userVType = "Other";
            if (vChoice == 1)
                userVType = "Car";
            else if (vChoice == 2)
                userVType = "Bike";

            String policyName = vp.getPolicyName().toLowerCase();
            boolean mismatch = false;

            if (policyName.contains("car") && !userVType.equals("Car"))
                mismatch = true;
            if (policyName.contains("bike") && !userVType.equals("Bike"))
                mismatch = true;

            if (mismatch) {
                System.out.println("\n!!! ERROR: Policy Mismatch !!!");
                System.out.println("This policy (" + vp.getPolicyName() + ") is only applicable for "
                        + (policyName.contains("car") ? "Cars" : "Bikes") + ".");
                System.out.println("Insurance for " + userVType + " will be added soon!");
                return; // Abort enrollment
            }

            System.out.print("Enter " + userVType + " Number (e.g., TS09EA1234): ");
            @SuppressWarnings("unused")
            String regNum = sc.next();

            System.out.print("Any accidents in the last year? (yes/no): ");
            String accident = sc.next();

            System.out.print("Enter Estimated Vehicle Value (INR): ");
            double value = sc.nextDouble(); // Factor = Value

            // --- Premium Calculation Display ---
            double calculatedPremium = vp.getBasePremium() + (value * 0.02);
            double accidentLoad = 0;

            if (accident.equalsIgnoreCase("yes")) {
                accidentLoad = 5000; // Penalty
                calculatedPremium += accidentLoad;
            }

            System.out.println("\n--- PREMIUM BREAKDOWN ---");
            System.out.println("Base Premium: INR " + vp.getBasePremium());
            System.out.println("Value Cover (2%): INR " + (value * 0.02));
            if (accidentLoad > 0) {
                System.out.println("Accident History Load: INR " + accidentLoad);
            }
            System.out.println("-------------------------");

            // We pass the EXTRA LOAD (CalculatedPremium - BasePremium) as the 'factor'
            specificData = calculatedPremium - vp.getBasePremium();

        } else {
            // Health or Life -> Relates to a Person (Self or Family)

            System.out.println("\nWho is this policy for?");
            System.out.println("1. Myself");
            System.out.println("2. Family Member");
            System.out.print("Selection: ");
            int beneficiaryChoice = sc.nextInt();

            if (beneficiaryChoice == 1) {
                beneficiary = user;
                sc.nextLine(); // consume leftover newline to prevent scanner skip
            } else if (beneficiaryChoice == 2) {
                // New Family Member Logic
                System.out.println("\n--- ENTER FAMILY MEMBER DETAILS ---");
                System.out.print("Name: ");
                sc.nextLine(); // consume newline
                String fName = sc.nextLine();

                System.out.print("Age: ");
                int fAge = sc.nextInt();

                System.out.print("Gender: ");
                String fGender = sc.next();

                System.out.print("Phone: ");
                String fPhone = sc.next();

                // Create an anonymous subclass of Person
                beneficiary = new Person("FAM" + System.currentTimeMillis(), fName, fAge, fGender, fPhone) {
                };
                user.addFamilyMember(beneficiary);

            } else {
                System.out.println("Invalid Option.");
                return;
            }

            // --- DETAILED QUESTIONNAIRE (PolicyBazaar Style) ---
            if (selectedPolicy instanceof HealthInsurancePolicy) {
                System.out.println("\n--- HEALTH QUESTIONS ---");
                double riskCost = 0;
                int riskFactors = 0;

                System.out.print("1. Do " + (beneficiaryChoice == 1 ? "you" : "they")
                        + " have any pre-existing diseases (Diabetes, BP, Asthama)? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 5000;
                    riskFactors++;
                }

                System.out.print("2. Do " + (beneficiaryChoice == 1 ? "you" : "they")
                        + " smoke or consume alcohol? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 3000;
                    riskFactors++;
                }

                System.out.print("3. Any surgeries in the last 3 years? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 2000;
                    riskFactors++;
                }

                if (riskFactors == 3)
                    isHighRisk = true;
                specificData = riskCost; // Total extra premium to add

            } else {
                // Life Policy Questions
                System.out.println("\n--- LIFE INSURANCE QUESTIONS ---");
                double riskCost = 0;
                int riskFactors = 0;

                System.out.print("1. Do " + (beneficiaryChoice == 1 ? "you" : "they")
                        + " smoke or use tobacco products? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 6000;
                    riskFactors++;
                }

                System.out.print("2. Are " + (beneficiaryChoice == 1 ? "you" : "they")
                        + " employed in a hazardous occupation (Mining, Construction)? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 4000;
                    riskFactors++;
                }

                System.out.print("3. Any family history of critical illness? (1. Yes / 2. No): ");
                if (sc.nextInt() == 1) {
                    riskCost += 2500;
                    riskFactors++;
                }

                if (riskFactors == 3)
                    isHighRisk = true;
                specificData = riskCost;
            }
        }

        // 4. Proceed to Enroll - pass shared scanner to avoid dual-scanner buffering
        // issue
        boolean success = EnrollmentService.enroll(user, beneficiary, selectedPolicy, specificData, isHighRisk, sc);

        if (!success) {
            System.out.println("Returning to dashboard due to enrollment failure.");
        }
    }

    // ----------------------------------------
    // ADMIN MENU
    // ----------------------------------------

    public static void adminMenu(Admin admin) {

        while (true) {

            String nowA = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy  HH:mm:ss"));
            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("  Date & Time  : " + nowA);
            System.out.println("  Admin        : " + admin.getName() + " (" + admin.getRole() + ")");
            System.out.println("---------------------------");
            System.out.println("1. View System Policies");
            System.out.println("2. Add New Policy");
            System.out.println("3. View User Claims");
            System.out.println("4. Update Claim Status");
            System.out.println("5. View Enrollment Details");
            System.out.println("6. Export Registration Records (CSV)");
            System.out.println("7. Export Claims Report");
            System.out.println("8. Export Enrollments Report");
            System.out.println("9. Logout");

            System.out.print("Enter choice: ");
            int choice;
            try {
                choice = sc.nextInt();
            } catch (InputMismatchException e) {
                System.out.println("[ERROR] Please enter a valid number.");
                sc.nextLine();
                continue;
            }

            switch (choice) {

                case 1:
                    viewRestrictedPolicies(admin);
                    break;

                case 2:
                    System.out.println("Feature not implemented in this version.");
                    break;

                case 3:
                    viewRestrictedClaims(admin);
                    break;

                case 4:
                    System.out.print("Enter Claim ID: ");
                    String cid = sc.next();
                    System.out.print("Enter New Status (Approved/Rejected/Pending): ");
                    String status = sc.next();
                    ClaimService.updateClaimStatus(cid, status);
                    break;

                case 5:
                    viewEnrollmentDetails(admin);
                    break;

                case 6:
                    exportAdminRecords(admin);
                    break;

                case 7:
                    exportClaimsReport(admin);
                    break;

                case 8:
                    exportEnrollmentsReport(admin);
                    break;

                case 9:
                    System.out.println("Admin Logging out...");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    private static void viewRestrictedPolicies(Admin admin) {
        System.out.println("\n--- POLICIES ---");
        boolean found = false;
        String role = admin.getRole();

        for (InsurancePolicy p : DataStore.policies) {
            boolean canView = role.equals("ALL");
            if (!canView) {
                if (role.equals("Health") && p instanceof HealthInsurancePolicy)
                    canView = true;
                else if (role.equals("Life") && p instanceof LifeInsurancePolicy)
                    canView = true;
                else if (role.equals("Vehicle") && p instanceof VehicleInsurancePolicy)
                    canView = true;
            }
            if (canView) {
                p.displayBasicInfo();
                found = true;
            }
        }

        if (!found)
            System.out.println("No policies found.");
    }

    private static void viewRestrictedClaims(Admin admin) {
        System.out.println("\n--- CLAIMS ---");
        boolean found = false;
        String role = admin.getRole();

        for (Claim c : DataStore.claims) {
            boolean canView = false;
            if (role.equals("ALL")) {
                canView = true;
            } else {
                for (InsurancePolicy p : DataStore.policies) {
                    if (p.getPolicyId().equals(c.getPolicyId())) {
                        if (role.equals("Health") && p instanceof HealthInsurancePolicy)
                            canView = true;
                        else if (role.equals("Life") && p instanceof LifeInsurancePolicy)
                            canView = true;
                        else if (role.equals("Vehicle") && p instanceof VehicleInsurancePolicy)
                            canView = true;
                        break;
                    }
                }
            }
            if (canView) {
                c.displayClaim();
                found = true;
            }
        }

        if (!found)
            System.out.println("No claims found.");
    }

    // ----------------------------------------
    // ADMIN - VIEW ENROLLMENT DETAILS
    // ----------------------------------------

    private static void viewEnrollmentDetails(Admin admin) {
        System.out.println("\n===== ENROLLMENT DETAILS =====");

        // Collect matching enrollments
        ArrayList<DataStore.EnrollmentRecord> filtered = new ArrayList<>();
        String role = admin.getRole();
        for (DataStore.EnrollmentRecord rec : DataStore.enrollments) {
            if (role.equals("ALL") || role.equals(rec.policyType)) {
                filtered.add(rec);
            }
        }

        // Summary count
        System.out.println("Total Enrollments : " + filtered.size());
        System.out.println("---------------------------------------------------");

        if (filtered.isEmpty()) {
            System.out.println("No enrollments found for your domain.");
            return;
        }

        // Per-enrollment details
        int index = 1;
        for (DataStore.EnrollmentRecord rec : filtered) {
            System.out.println("\n[" + index + "] Enrollment Record");
            System.out.println("  User Name      : " + rec.user.getName());
            System.out.println("  User Phone     : " + rec.user.getPhone());
            System.out.println("  User ID        : " + rec.user.getId());
            System.out.println("  Policy Type    : " + rec.policyType);
            System.out.println("  Policy Name    : " + rec.policyName);
            System.out.println("  Policy ID      : " + rec.policyId);
            System.out.printf("  Premium Paid   : INR %.2f (annual)%n", rec.premiumPaid);
            System.out.println("---------------------------------------------------");
            index++;
        }
    }

    // ----------------------------------------
    // EXPORT FUNCTIONS
    // ----------------------------------------

    private static void exportUserBills(User user) {
        FileManager.exportUserBills(user);
    }

    /**
     * Helper: Ask admin for a date range (start and end date).
     * Returns a LocalDate[2] array: [0]=startDate, [1]=endDate.
     * Returns null if admin cancels or enters invalid input.
     */
    private static LocalDate[] askDateRange() {
        System.out.println("\n--- ENTER DATE RANGE ---");
        System.out.println("  Format: yyyy-MM-dd  (e.g. 2026-01-01)");

        System.out.print("  Start Date : ");
        String startStr = sc.next();
        System.out.print("  End Date   : ");
        String endStr = sc.next();

        try {
            LocalDate startDate = LocalDate.parse(startStr);
            LocalDate endDate   = LocalDate.parse(endStr);

            if (startDate.isAfter(endDate)) {
                System.out.println("[ERROR] Start date cannot be after end date.");
                return null;
            }

            System.out.println("  Range: " + startDate + " to " + endDate);
            return new LocalDate[]{ startDate, endDate };

        } catch (DateTimeParseException e) {
            System.out.println("[ERROR] Invalid date format. Please use yyyy-MM-dd.");
            return null;
        }
    }

    /**
     * Helper: Check if a policy matches an admin's role.
     */
    private static boolean policyMatchesRole(String policyId, String role) {
        if (role.equals("ALL")) return true;
        for (InsurancePolicy p : DataStore.policies) {
            if (p.getPolicyId().equals(policyId)) {
                if (role.equals("Health")  && p instanceof HealthInsurancePolicy)  return true;
                if (role.equals("Life")    && p instanceof LifeInsurancePolicy)    return true;
                if (role.equals("Vehicle") && p instanceof VehicleInsurancePolicy) return true;
                return false;
            }
        }
        return false;
    }

    // ----------------------------------------
    // ADMIN - EXPORT REGISTRATION RECORDS (CSV)
    // ----------------------------------------

    private static void exportAdminRecords(Admin admin) {
        LocalDate[] range = askDateRange();
        if (range == null) return;

        String role = admin.getRole();
        ArrayList<String[]> records = new ArrayList<>();

        for (DataStore.EnrollmentRecord rec : DataStore.enrollments) {
            // Role filter: each admin only sees their policy type
            if (!role.equals("ALL") && !role.equals(rec.policyType)) continue;

            // Date range filter
            if (rec.enrollDate.isBefore(range[0]) || rec.enrollDate.isAfter(range[1])) continue;

            records.add(new String[]{
                rec.user.getName(),
                rec.user.getId(),
                rec.user.getPhone(),
                rec.policyName,
                rec.policyType,
                rec.policyId,
                String.format("%.2f", rec.premiumPaid)
            });
        }

        if (records.isEmpty()) {
            System.out.println("[INFO] No enrollment records found for " + role
                    + " policies in the given date range.");
            return;
        }

        FileManager.exportAdminRecords(records, admin.getName());
    }

    // ----------------------------------------
    // ADMIN - EXPORT CLAIMS REPORT
    // ----------------------------------------

    private static void exportClaimsReport(Admin admin) {
        LocalDate[] range = askDateRange();
        if (range == null) return;

        String role = admin.getRole();
        ArrayList<Claim> filtered = new ArrayList<>();

        for (Claim c : DataStore.claims) {
            // Role filter
            if (!policyMatchesRole(c.getPolicyId(), role)) continue;

            // Date range filter
            if (c.getDate().isBefore(range[0]) || c.getDate().isAfter(range[1])) continue;

            filtered.add(c);
        }

        if (filtered.isEmpty()) {
            System.out.println("[INFO] No claims found for " + role
                    + " policies in the given date range.");
            return;
        }

        FileManager.exportClaimsReport(filtered, admin.getName());
    }

    // ----------------------------------------
    // ADMIN - EXPORT ENROLLMENTS REPORT
    // ----------------------------------------

    private static void exportEnrollmentsReport(Admin admin) {
        LocalDate[] range = askDateRange();
        if (range == null) return;

        String role = admin.getRole();
        ArrayList<DataStore.EnrollmentRecord> filtered = new ArrayList<>();

        for (DataStore.EnrollmentRecord rec : DataStore.enrollments) {
            // Role filter
            if (!role.equals("ALL") && !role.equals(rec.policyType)) continue;

            // Date range filter
            if (rec.enrollDate.isBefore(range[0]) || rec.enrollDate.isAfter(range[1])) continue;

            filtered.add(rec);
        }

        if (filtered.isEmpty()) {
            System.out.println("[INFO] No enrollments found for " + role
                    + " policies in the given date range.");
            return;
        }

        FileManager.exportEnrollmentsReport(filtered, admin.getName());
    }
}
