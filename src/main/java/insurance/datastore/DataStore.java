package insurance.datastore;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;


import insurance.claim.Claim;
import insurance.people.Admin;
import insurance.people.User;
import insurance.policy.*;


/**
 * DataStore — holds all runtime data and persists it as plain TXT files.
 *
 *  Data files (pipe-delimited, human-readable):
 *    users.txt        — registered users, wallet balance, enrolled policies, family members
 *    claims.txt       — all filed claims
 *    enrollments.txt  — enrollment records (admin reporting)
 *
 *  Admins & catalog policies are always hardcoded (they never change at runtime).
 *
 *  File format per section:
 *    Each record is one line; fields separated by pipe "|"
 *    Multi-value sub-records (enrolled policies, family members) use ";" as
 *    inner separator and "^" between fields within the sub-record.
 */
public class DataStore {

    // ── Directories & file names ──────────────────────────────────────
    private static final String DATA_DIR         = "data";
    private static final String CLAIMS_FILE      = DATA_DIR + File.separator + "claims.txt";
    private static final String ENROLLMENTS_FILE = DATA_DIR + File.separator + "enrollments.txt";

    // Ensure data folder exists on class load
    static {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            System.out.println("[DataStore] Warning: Could not create data folder: " + e.getMessage());
        }
    }

    // ── pipe separator ───────────────────────────────────────────────
    private static final String SEP   = "\\|";   // regex for split

    // ── inner enrollment record ──────────────────────────────────────
    public static class EnrollmentRecord implements java.io.Serializable {
        public User      user;
        public String    policyId;
        public String    policyName;
        public String    policyType;
        public double    premiumPaid;
        public LocalDate enrollDate;
        public int       totalInstallments;
        public int       installmentsPaid;
        public String    status; // ACTIVE, PENDING_PAYMENT, LAPSED
        public LocalDate nextDueDate;

        public EnrollmentRecord(User user, String policyId,
                                String policyName, String policyType,
                                double premiumPaid) {
            this.user              = user;
            this.policyId          = policyId;
            this.policyName        = policyName;
            this.policyType        = policyType;
            this.premiumPaid       = premiumPaid;
            this.enrollDate        = LocalDate.now();
            this.totalInstallments = 12; // Default to 1 year monthly
            this.installmentsPaid  = 0;
            this.status            = "PENDING_PAYMENT";
            this.nextDueDate       = LocalDate.now();
        }

        public EnrollmentRecord(User user, String policyId,
                                String policyName, String policyType,
                                double premiumPaid, LocalDate enrollDate,
                                int totalInstallments, int installmentsPaid,
                                String status, LocalDate nextDueDate) {
            this.user              = user;
            this.policyId          = policyId;
            this.policyName        = policyName;
            this.policyType        = policyType;
            this.premiumPaid       = premiumPaid;
            this.enrollDate        = enrollDate;
            this.totalInstallments = totalInstallments;
            this.installmentsPaid  = installmentsPaid;
            this.status            = status;
            this.nextDueDate       = nextDueDate;
        }
    }

    // ── live collections ─────────────────────────────────────────────
    public static ArrayList<User>             users       = new ArrayList<>();
    public static ArrayList<Admin>            admins      = new ArrayList<>();
    public static ArrayList<InsurancePolicy>  policies    = new ArrayList<>();
    public static ArrayList<InsurancePolicy>  pendingPolicies = new ArrayList<>();
    public static ArrayList<Claim>            claims      = new ArrayList<>();
    public static ArrayList<EnrollmentRecord> enrollments = new ArrayList<>();
    public static ArrayList<insurance.system.Bill> bills  = new ArrayList<>();

    private static final String BILLS_FILE = DATA_DIR + File.separator + "bills.txt";

    // ════════════════════════════════════════════════════════════════
    //  DEFAULT DATA  (admins + catalog policies — always from code)
    // ════════════════════════════════════════════════════════════════
    public static void initializeDefaultData() {

        // ── Admins ─────────────────────────────────────────────────
        admins.add(new Admin("A1","Super Admin",40,"Male","9999999999","admin","admin123","ALL"));
        admins.add(new Admin("A2","Health Manager",32,"Female","9876543210","healthmgr","health123","Health"));
        admins.add(new Admin("A3","Life Manager",45,"Male","9876543211","lifemgr","life123","Life"));
        admins.add(new Admin("A4","Vehicle Manager",38,"Female","9876543212","vehiclemgr","vehicle123","Vehicle"));

        // ── Vehicle policies ────────────────────────────────────────
        policies.add(new VehicleInsurancePolicy("V1","Car Shield Elite",8000,300000,4.3,
                "A premium comprehensive car insurance plan designed for luxury and mid-range vehicles. Covers damages from accidents, theft, fire, and natural calamities. Includes 24x7 roadside assistance and engine protection cover.",
                "50% No Claim Bonus (NCB) on renewal premium if no claims are made in the policy year.",
                "Car",true));
        policies.add(new VehicleInsurancePolicy("V2","Acko Drive Compre",6500,250000,4.5,
                "Digital-first car insurance with zero paperwork. Offers instant claim settlement for minor damages and doorstep pickup/drop for repairs. Ideal for city drivers looking for hassle-free processes.",
                "20% discount on renewal premium. Plus, receive a Rs.500 voucher for car servicing.",
                "Car",false));
        policies.add(new VehicleInsurancePolicy("V3","Tata AIG Auto Secure",9200,400000,4.7,
                "Trusted protection with a wide network of cashless garages. This plan specifically covers consumables and provides a courtesy car if yours is in the garage for more than 3 days.",
                "Accumulative No Claim Bonus up to 50%. Free annual vehicle inspection checkup worth Rs.1000.",
                "Car",true));
        policies.add(new VehicleInsurancePolicy("V4","Digit Car Standard",5500,200000,4.2,
                "Budget-friendly standard protection covering third-party liability and own damage. Simplified claims process via smartphone app video upload.",
                "15% NCB on renewal. Guaranteed flat tyre assistance renewed at no extra cost.",
                "Car",false));
        policies.add(new VehicleInsurancePolicy("V5","Bike Protect 360",1200,50000,4.1,
                "Essential two-wheeler coverage including protection against theft and accidental damage. Mandatory personal accident cover for owner-driver included.",
                "20% No Claim Bonus. Renewal discount of Rs.100 on the next premium.",
                "Bike",false));
        policies.add(new VehicleInsurancePolicy("V6","HDFC Ergo Two-Wheeler",2500,80000,4.6,
                "Multi-year policy option (3 Years) protecting you from annual premium hikes. Covers breakdown assistance and lost key replacement.",
                "Benefits from No Claim Bonus are locked for 3 years, regardless of small claims (up to Rs.2000).",
                "Bike",true));
        policies.add(new VehicleInsurancePolicy("V7","Bajaj Allianz Bike",1800,60000,4.4,
                "Comprehensive bike insurance with zero depreciation add-on, meaning you get full claim value without deductions for age/wear-and-tear of parts.",
                "35% NCB on Own Damage premium. Free helmet voucher on 4th claim-free renewal.",
                "Bike",true));

        // ── Health policies ─────────────────────────────────────────
        policies.add(new HealthInsurancePolicy("H1","Health Secure Plus",12000,500000,4.6,
                "All-in-one health plan covering hospitalization, pre/post hospitalization expenses, and day-care procedures. Includes maternity benefits after a 2-year waiting period.",
                "100% Cumulative Bonus: Coverage amount doubles for every claim-free year (up to 100% max).",
                true,true));
        policies.add(new HealthInsurancePolicy("H2","Niva Bupa ReAssure",15000,1000000,4.8,
                "Industry-leading plan offering unlimited recharge of sum insured. If you use up your cover, it refills automatically for the next claim in the same year (for different illness).",
                "ReAssure Forever: The unused base sum insured is carried forward to the next year, accumulating indefinitely.",
                true,true));
        policies.add(new HealthInsurancePolicy("H3","Star Senior Citizen Red",22000,500000,4.2,
                "Tailored specifically for senior citizens (Age 60+). Covers pre-existing diseases after just 1 year. Includes simplified claim processing and geriatric consultant access.",
                "Health Check-up benefit up to Rs.5000 for every claim-free year.",
                false,true));
        policies.add(new HealthInsurancePolicy("H4","Care Freedom Plan",9000,300000,4.0,
                "No pre-policy medical checkup required regardless of age. Covers diabetes and hypertension from day 1 with slightly higher copay. Good for those with history.",
                "Increase in Sum Insured by 10% for every claim-free year.",
                false,false));
        policies.add(new HealthInsurancePolicy("H5","Aditya Birla Active",11000,400000,4.5,
                "Promotes a healthy lifestyle. Earn HealthReturns by staying active (synced with fitness apps) which can be used to pay renewal premiums.",
                "Up to 30% discount on renewal premium based on Active Health score. 10% Cumulative Bonus on sum insured.",
                true,true));

        // ── Life policies ───────────────────────────────────────────
        policies.add(new LifeInsurancePolicy("L1","Life Protect Pro",15000,1000000,4.8,
                "A robust term life insurance plan securing your family's future. Guaranteed payout on death. Includes additional payout for accidental death.",
                "Return of Premium on Maturity: If you survive the policy term, 100% of premiums paid are returned to you.",
                25,true));
        policies.add(new LifeInsurancePolicy("L2","ICICI Pru iProtect",12000,5000000,4.7,
                "Pure protection term plan giving high life cover at very affordable rates. Includes terminal illness benefit where payout is accelerated if diagnosed.",
                "No Maturity Benefit (Pure Term Plan). However, lower premiums significantly save money compared to other investment plans.",
                30,false));
        policies.add(new LifeInsurancePolicy("L3","LIC Jeevan Umang",25000,2000000,4.9,
                "A whole-life assurance plan offering financial protection up to age 100. Provides annual survival benefits after premium paying term ends.",
                "Survival Benefit: 8% of Sum Assured paid annually until age 100. Maturity Benefit: Large lump sum + bonuses at age 100.",
                100,true));
        policies.add(new LifeInsurancePolicy("L4","HDFC Click 2 Protect",18000,7500000,4.6,
                "Documentation-light term plan. 3D Life option covers Death, Disease, and Disability. All future premiums waived if diagnosed with critical illness.",
                "No Claim Benefit normally nil (pure term), but Return of Premium variant returns all paid premiums at end of term.",
                40,true));
        policies.add(new LifeInsurancePolicy("L5","Max Life Smart Term",14000,10000000,4.5,
                "Flexible term plan allowing you to increase coverage at key life milestones (Marriage, Childbirth). Long coverage duration available.",
                "No monetary benefit if survived, but offers Premium Holiday option (skip paying for a year) after huge milestones without policy lapse.",
                35,false));
    }

    // ════════════════════════════════════════════════════════════════
    //  SAVE — writes claims.txt, enrollments.txt
    // ════════════════════════════════════════════════════════════════
    public static void saveData() {
        // Users are auto-saved to DB dynamically, but we update their wallets here
        for (User u : users) {
            DatabaseManager.updateUserWallet(u);
        }
        
        saveClaims();
        saveEnrollments();
        saveBills();
        System.out.println("[SAVE] Data saved to data files and SQLite database.");
    }

    private static void saveBills() {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(BILLS_FILE)))) {
            pw.println("# ShieldLife Bills Data File");
            pw.println("# Fields: billId|userId|policyId|policyName|amount|dueDate|status|type");
            for (insurance.system.Bill b : bills) {
                pw.println(
                    safe(b.getBillId())    + "|" +
                    safe(b.getUserId())    + "|" +
                    safe(b.getPolicyId())  + "|" +
                    safe(b.getPolicyName())+ "|" +
                    b.getAmount()          + "|" +
                    b.getDueDate()         + "|" +
                    safe(b.getStatus())    + "|" +
                    safe(b.getType())
                );
            }
        } catch (IOException e) {
            System.out.println("[SAVE ERROR] bills.txt: " + e.getMessage());
        }
    }

    // Format per line:
    //   id|name|age|gender|phone|username|password|walletBalance
    // This is now legacy format, used only for migration.

    // ── claims.txt ────────────────────────────────────────────────────
    // Format: claimId|userId|policyId|claimAmount|status|date
    private static void saveClaims() {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(CLAIMS_FILE)))) {
            pw.println("# ShieldLife Claims Data File");
            pw.println("# Fields: claimId|userId|policyId|claimAmount|status|date");
            for (Claim c : claims) {
                pw.println(
                    safe(c.getClaimId()) + "|" +
                    safe(c.getUserId())  + "|" +
                    safe(c.getPolicyId())+ "|" +
                    c.getClaimAmount()   + "|" +
                    safe(c.getStatus())  + "|" +
                    c.getDate()
                );
            }
        } catch (IOException e) {
            System.out.println("[SAVE ERROR] claims.txt: " + e.getMessage());
        }
    }

    // ── enrollments.txt ───────────────────────────────────────────────
    // Format: userId|userName|policyId|policyName|policyType|premiumPaid|enrollDate
    private static void saveEnrollments() {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(ENROLLMENTS_FILE)))) {
            pw.println("# ShieldLife Enrollments Data File");
            pw.println("# Fields: userId|userName|policyId|policyName|policyType|premiumPaid|enrollDate");
            for (EnrollmentRecord r : enrollments) {
                pw.println(
                    safe(r.user.getId())    + "|" +
                    safe(r.user.getName())  + "|" +
                    safe(r.policyId)        + "|" +
                    safe(r.policyName)      + "|" +
                    safe(r.policyType)      + "|" +
                    r.premiumPaid           + "|" +
                    r.enrollDate            + "|" +
                    r.totalInstallments     + "|" +
                    r.installmentsPaid      + "|" +
                    safe(r.status)          + "|" +
                    r.nextDueDate
                );
            }
        } catch (IOException e) {
            System.out.println("[SAVE ERROR] enrollments.txt: " + e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  LOAD — reads SQLite DB, claims.txt, enrollments.txt
    // ════════════════════════════════════════════════════════════════
    public static void loadData() {
        // Always reload catalog + admins from code
        initializeDefaultData();
        DatabaseManager.initializeDatabase();

        boolean anyLoaded = false;

        // Load users from DB
        users = DatabaseManager.loadAllUsers();
        if (!users.isEmpty()) anyLoaded = true;

        if (new File(CLAIMS_FILE).exists()) {
            loadClaims();
            anyLoaded = true;
        }
        if (new File(ENROLLMENTS_FILE).exists()) {
            loadEnrollments();
            anyLoaded = true;
        }
        if (new File(BILLS_FILE).exists()) {
            loadBills();
            anyLoaded = true;
        }

        if (anyLoaded) {
            System.out.println("[INFO] Data loaded from TXT files. ("
                    + users.size()       + " users, "
                    + enrollments.size() + " enrollments, "
                    + claims.size()      + " claims)");
        } else {
            System.out.println("[INFO] No saved data found. Starting fresh.");
        }
    }

    private static void loadClaims() {
        try (BufferedReader br = new BufferedReader(new FileReader(CLAIMS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("#") || line.isEmpty()) continue;
                String[] f = line.split(SEP, -1);
                if (f.length < 6) continue;
                Claim c = new Claim(f[0], f[1], f[2], parseDouble(f[3]));
                c.setStatus(f[4]);
                claims.add(c);
            }
        } catch (Exception e) {
            System.out.println("[LOAD ERROR] claims.txt: " + e.getMessage());
        }
    }

    private static void loadEnrollments() {
        try (BufferedReader br = new BufferedReader(new FileReader(ENROLLMENTS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                try {
                    line = line.trim();
                    if (line.startsWith("#") || line.isEmpty()) continue;
                    String[] f = line.split(SEP, -1);
                    if (f.length < 6) continue;
                    String uid = f[0];
                    // Find matching user
                    User matchUser = null;
                    for (User u : users) {
                        if (u.getId().equals(uid)) { matchUser = u; break; }
                    }
                    if (matchUser == null) continue;

                    // Parse date if present (7th field), else default to today
                    LocalDate enrollDate = LocalDate.now();
                    if (f.length >= 7 && !f[6].trim().isEmpty()) {
                        try {
                            enrollDate = LocalDate.parse(f[6].trim());
                        } catch (Exception ignored) { }
                    }

                    int totalIns = f.length >= 8 ? parseInt(f[7]) : 12;
                    int paidIns  = f.length >= 9 ? parseInt(f[8]) : 1;
                    String status = f.length >= 10 ? f[9] : "ACTIVE";
                    
                    LocalDate nextDue = null;
                    if (f.length >= 11 && !f[10].trim().isEmpty() && !f[10].trim().equalsIgnoreCase("null")) {
                        try {
                            nextDue = LocalDate.parse(f[10].trim());
                        } catch (Exception ignored) { }
                    } else if (!status.equals("FULLY_PAID")) {
                        nextDue = enrollDate.plusMonths(1);
                    }

                    enrollments.add(new EnrollmentRecord(
                            matchUser, f[2], f[3], f[4], parseDouble(f[5]), enrollDate, totalIns, paidIns, status, nextDue));
                } catch (Exception e) {
                    System.out.println("[LOAD LINE ERROR] enrollments.txt line: " + line + " -> " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.out.println("[LOAD CRITICAL ERROR] enrollments.txt: " + e.getMessage());
        }
    }

    private static void loadBills() {
        try (BufferedReader br = new BufferedReader(new FileReader(BILLS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                try {
                    line = line.trim();
                    if (line.startsWith("#") || line.isEmpty()) continue;
                    String[] f = line.split(SEP, -1);
                    if (f.length < 8) continue;
                    insurance.system.Bill b = new insurance.system.Bill(
                            f[0], f[1], f[2], f[3], parseDouble(f[4]), LocalDate.parse(f[5]), f[7]);
                    b.setStatus(f[6]);
                    bills.add(b);
                } catch (Exception e) {
                    System.out.println("[LOAD LINE ERROR] bills.txt line: " + line + " -> " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.out.println("[LOAD CRITICAL ERROR] bills.txt: " + e.getMessage());
        }
    }

    // ── helpers ───────────────────────────────────────────────────────

    /** Replace pipe | and ^ and semicolon ; in values to avoid format corruption */
    private static String safe(String s) {
        if (s == null) return "";
        return s.replace("|", "-").replace("^", "-").replace(";", ",");
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private static double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0.0; }
    }
}
