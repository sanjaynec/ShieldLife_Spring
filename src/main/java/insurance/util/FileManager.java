package insurance.util;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import insurance.claim.Claim;
import insurance.datastore.DataStore;
import insurance.people.User;
import insurance.policy.EnrolledPolicy;

/**
 * FileManager — Centralised file I/O utility.
 *
 *  OUTPUT FILES:
 *    user_documents/<username>/  — Per-user folder
 *        <username>_<policyId>_certificate.txt  — Policy proof certificate (TXT)
 *        <username>_wallet_statement.txt         — Wallet ledger (TXT)
 *        <username>_bills.txt                    — Detailed bill (TXT)
 *
 *    admin_documents/                            — Admin reports folder
 *        admin_records.csv                       — Admin enrollment export (CSV)
 *        claims_report.txt                       — All claims report (TXT)
 *        enrollments_report.txt                  — All enrollments report (TXT)
 *
 *  BOX WIDTH = 62 chars inner content
 */
public class FileManager {

    // ── Directories ──────────────────────────────────────────────────
    private static final String USER_DOCS_DIR  = "user_documents";
    private static final String ADMIN_DOCS_DIR = "admin_documents";

    // ── Box layout constants ──────────────────────────────────────────
    private static final int    INNER      = 60;
    private static final String TOP        = "╔══════════════════════════════════════════════════════════════╗";
    private static final String BOT        = "╚══════════════════════════════════════════════════════════════╝";
    private static final String DIV        = "╠══════════════════════════════════════════════════════════════╣";
    private static final String MID        = "╟──────────────────────────────────────────────────────────────╢";
    private static final String BLANK      = "║                                                              ║";

    // Ensure base folders exist on class load
    static {
        try {
            Files.createDirectories(Paths.get(USER_DOCS_DIR));
            Files.createDirectories(Paths.get(ADMIN_DOCS_DIR));
        } catch (IOException e) {
            System.out.println("[FileManager] Warning: Could not create documents folder: " + e.getMessage());
        }
    }

    /**
     * Returns the per-user document folder path and ensures it exists.
     * e.g. user_documents/sanjitsu/
     */
    private static String getUserDir(User user) {
        String userDir = USER_DOCS_DIR + File.separator + user.getUsername();
        new File(userDir).mkdirs();
        return userDir;
    }

    /** Left-justify value inside box row, total inner width = INNER */
    private static String row(String prefix, String value) {
        int remaining = INNER - prefix.length();
        if (remaining < 0) remaining = 0;
        String v = String.format("%-" + remaining + "s", value);
        if (v.length() > remaining) v = v.substring(0, remaining);
        return "║" + prefix + v + "║";
    }

    // ═══════════════════════════════════════════════════════════════════
    //  1. POLICY CERTIFICATE  — TXT (proof of enrollment)
    // ═══════════════════════════════════════════════════════════════════

    public static void generatePolicyCertificate(
            User user,
            String beneficiaryName,
            EnrolledPolicy ep,
            double annualPremium,
            double monthlyPrem,
            String txnId,
            String policyType) {

        String userDir = getUserDir(user);

        String filename = userDir + File.separator
                + user.getUsername() + "_" + ep.getPolicyId() + "_certificate.txt";

        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {

            pw.println(TOP);
            pw.println(row("     ", "   INSURANCE POLICY CERTIFICATE"));
            pw.println(row("         ", "   ShieldLife Insurance Pvt. Ltd."));
            pw.println(DIV);
            pw.println(BLANK);
            pw.println(row("  Certificate No  : ", txnId));
            pw.println(row("  Issued On       : ", now));
            pw.println(row("  Policy Type     : ", policyType + " Insurance"));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  POLICYHOLDER DETAILS"));
            pw.println(MID);
            pw.println(row("  Name            : ", user.getName()));
            pw.println(row("  User ID         : ", user.getId()));
            pw.println(row("  Phone           : ", user.getPhone()));
            pw.println(row("  Gender          : ", user.getGender()));
            pw.println(row("  Username        : ", user.getUsername()));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  BENEFICIARY / INSURED PERSON"));
            pw.println(MID);
            pw.println(row("  Beneficiary     : ", beneficiaryName));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  POLICY DETAILS"));
            pw.println(MID);
            pw.println(row("  Policy ID       : ", ep.getPolicyId()));
            pw.println(row("  Policy Name     : ", ep.getPolicyName()));
            pw.println(row("  Coverage Amount : ", "INR " + String.format("%,.2f", ep.getTotalCoverage())));
            pw.println(row("  Status          : ", ep.getStatus()));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  VALIDITY PERIOD"));
            pw.println(MID);
            pw.println(row("  Start Date      : ", ep.getStartDate().toString()));
            pw.println(row("  End Date        : ", ep.getEndDate().toString()));
            pw.println(row("  Duration        : ", "1 Year (Auto-renewable)"));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  PAYMENT DETAILS"));
            pw.println(MID);
            pw.println(row("  Annual Premium  : ", "INR " + String.format("%,.2f", annualPremium)));
            pw.println(row("  Monthly Premium : ", "INR " + String.format("%,.2f", monthlyPrem)));
            pw.println(row("  Payment Mode    : ", "Wallet (Online)"));
            pw.println(row("  Transaction ID  : ", txnId));
            pw.println(row("  Payment Date    : ", now));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  HOW TO FILE A CLAIM"));
            pw.println(MID);
            pw.println(row("  ", "  1. Login > File a Claim > Enter Policy ID & Amount."));
            pw.println(row("  ", "  2. Attach supporting documents (medical/police report)."));
            pw.println(row("  ", "  3. Admin reviews & responds within 48 hours."));
            pw.println(row("  ", "  Helpline: 1800-XXX-XXXX  |  support@shieldlife.in"));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  DECLARATION"));
            pw.println(MID);
            pw.println(row("  ", "  This certificate is valid proof of insurance coverage."));
            pw.println(row("  ", "  Keep this document safe for all future claims."));
            pw.println(BLANK);
            pw.println(row("  Authorised Signatory : ", "ShieldLife Insurance Pvt. Ltd."));
            pw.println(BLANK);
            pw.println(row("  [DIGITAL SEAL]       ", "          [COMPANY STAMP]"));
            pw.println(BLANK);
            pw.println(BOT);

            System.out.println("[CERTIFICATE] Saved -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not write certificate: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  2. WALLET STATEMENT  — TXT (transaction ledger)
    // ═══════════════════════════════════════════════════════════════════

    public static void appendWalletTransaction(
            User user,
            String transactionType,
            double amount,
            String reason,
            double balanceAfter) {

        String userDir = getUserDir(user);

        String filename = userDir + File.separator
                + user.getUsername() + "_wallet_statement.txt";

        boolean isNewFile = !new File(filename).exists();

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename, true)))) {

            if (isNewFile) {
                pw.println("╔══════════════════════════════════════════════════════════════════════╗");
                pw.println("║           WALLET STATEMENT  —  ShieldLife Insurance                  ║");
                pw.println("╠══════════════════════════════════════════════════════════════════════╣");
                pw.printf( "║  Account Holder : %-51s║%n", user.getName());
                pw.printf( "║  User ID        : %-51s║%n", user.getId());
                pw.printf( "║  Username       : %-51s║%n", user.getUsername());
                pw.printf( "║  Phone          : %-51s║%n", user.getPhone());
                pw.println("╚══════════════════════════════════════════════════════════════════════╝");
                pw.println();
                pw.println("  ──────────────────────────────────────────────────────────────────────");
                pw.printf( "  %-19s  %-6s  %-14s  %-20s  %s%n",
                        "DATE & TIME", "TYPE", "AMOUNT (INR)", "REASON", "BALANCE (INR)");
                pw.println("  ──────────────────────────────────────────────────────────────────────");
            }

            String dateStr = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));

            pw.printf("  %-19s  %-6s  %-14s  %-20s  %.2f%n",
                    dateStr,
                    transactionType,
                    String.format("%.2f", amount),
                    reason,
                    balanceAfter);

            System.out.println("[WALLET] Transaction logged -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not update wallet statement: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  3. USER BILL EXPORT  — TXT (real detailed bill with timestamp)
    // ═══════════════════════════════════════════════════════════════════

    public static void exportUserBills(User user) {

        String userDir = getUserDir(user);

        String filename = userDir + File.separator + user.getUsername() + "_bills.txt";

        if (user.getEnrolledPolicies() == null || user.getEnrolledPolicies().isEmpty()) {
            System.out.println("[BILL] No enrolled policies found. Nothing to export.");
            return;
        }

        String billDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        String billTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String billDateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));
        String billNo = "BILL" + System.currentTimeMillis();

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {

            // ── Header ───────────────────────────────────────────────
            pw.println(TOP);
            pw.println(row("     ", "     INSURANCE BILL STATEMENT"));
            pw.println(row("         ", "     ShieldLife Insurance Pvt. Ltd."));
            pw.println(row("  ", "  CIN: U66000MH2024PTC123456  |  IRDAI Reg: 567"));
            pw.println(DIV);
            pw.println(row("  Bill No         : ", billNo));
            pw.println(row("  Bill Date       : ", billDate));
            pw.println(row("  Bill Time       : ", billTime));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  CUSTOMER DETAILS"));
            pw.println(MID);
            pw.println(row("  Name            : ", user.getName()));
            pw.println(row("  User ID         : ", user.getId()));
            pw.println(row("  Phone           : ", user.getPhone()));
            pw.println(row("  Gender          : ", user.getGender()));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(row("  ", "  POLICY DETAILS"));
            pw.println(MID);

            // ── Policy line items ─────────────────────────────────────
            int srNo = 1;
            double totalAnnual = 0;
            double totalMonthly = 0;

            for (EnrolledPolicy ep : user.getEnrolledPolicies()) {
                double monthly  = ep.getPremiumAmount();
                double annual   = monthly * 12;
                totalAnnual    += annual;
                totalMonthly   += monthly;

                pw.println(row("  [" + srNo++ + "] Policy Name    : ", ep.getPolicyName()));
                pw.println(row("      Policy ID       : ", ep.getPolicyId()));
                pw.println(row("      Coverage        : ", "INR " + String.format("%,.2f", ep.getTotalCoverage())));
                pw.println(row("      Status          : ", ep.getStatus()));
                pw.println(row("      Valid From      : ", ep.getStartDate().toString()));
                pw.println(row("      Valid Until     : ", ep.getEndDate().toString()));
                pw.println(row("      Monthly Premium : ", "INR " + String.format("%,.2f", monthly)));
                pw.println(row("      Annual Premium  : ", "INR " + String.format("%,.2f", annual)));
                pw.println(MID);
            }

            // ── Totals ────────────────────────────────────────────────
            pw.println(row("  TOTAL POLICIES         : ", String.valueOf(user.getEnrolledPolicies().size())));
            pw.println(row("  TOTAL MONTHLY PREMIUM  : ", "INR " + String.format("%,.2f", totalMonthly)));
            pw.println(row("  TOTAL ANNUAL PREMIUM   : ", "INR " + String.format("%,.2f", totalAnnual)));
            pw.println(row("  GST (18%)              : ", "INR " + String.format("%,.2f", totalAnnual * 0.18)));
            pw.println(row("  GRAND TOTAL (Annual)   : ", "INR " + String.format("%,.2f", totalAnnual * 1.18)));
            pw.println(DIV);
            pw.println(row("  CURRENT WALLET BALANCE : ", "INR " + String.format("%,.2f", user.getWalletBalance())));
            pw.println(BLANK);
            pw.println(row("  Payment Mode    : ", "Wallet (Online)"));
            pw.println(row("  Generated On    : ", billDateTime));
            pw.println(BLANK);
            pw.println(row("  ", "  This is a computer-generated bill. No signature required."));
            pw.println(row("  ", "  For queries: 1800-XXX-XXXX | support@shieldlife.in"));
            pw.println(BLANK);
            pw.println(BOT);

            System.out.println("[BILL] Bill exported -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not write bill: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  4. ADMIN ENROLLMENT EXPORT  — CSV
    // ═══════════════════════════════════════════════════════════════════

    /**
     * @param records  list of string arrays: { userName, userId, phone,
     *                 policyName, policyType, policyId, premium }
     * @param adminName name of the admin exporting
     */
    public static void exportAdminRecords(List<String[]> records, String adminName) {

        new File(ADMIN_DOCS_DIR).mkdirs();

        String filename = ADMIN_DOCS_DIR + File.separator + "admin_records.csv";
        String exportedOn = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {

            // Metadata header rows (commented so CSV tools can skip)
            pw.println("# ShieldLife Insurance — Admin Enrollment Export");
            pw.println("# Exported By: " + adminName);
            pw.println("# Exported On: " + exportedOn);
            pw.println("# Total Records: " + records.size());
            pw.println();

            // Column headers
            pw.println("Sr No,User Name,User ID,Phone,Policy Name,Policy Type,Policy ID,Annual Premium (INR)");

            // Data rows
            int i = 1;
            for (String[] rec : records) {
                pw.printf("%d,%s,%s,%s,%s,%s,%s,%s%n",
                        i++,
                        csvSafe(rec[0]),   // User Name
                        csvSafe(rec[1]),   // User ID
                        csvSafe(rec[2]),   // Phone
                        csvSafe(rec[3]),   // Policy Name
                        csvSafe(rec[4]),   // Policy Type
                        csvSafe(rec[5]),   // Policy ID
                        csvSafe(rec[6]));  // Premium
            }

            System.out.println("[ADMIN] Records exported -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not write admin CSV: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  5. ADMIN CLAIMS REPORT  — TXT
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Exports all claims (or role-filtered claims) as a formatted TXT report
     * into admin_documents/claims_report.txt
     */
    public static void exportClaimsReport(ArrayList<Claim> claims, String adminName) {

        new File(ADMIN_DOCS_DIR).mkdirs();

        String filename = ADMIN_DOCS_DIR + File.separator + "claims_report.txt";
        String exportedOn = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {

            pw.println(TOP);
            pw.println(row("     ", "     CLAIMS REPORT"));
            pw.println(row("         ", "     ShieldLife Insurance Pvt. Ltd."));
            pw.println(DIV);
            pw.println(row("  Exported By     : ", adminName));
            pw.println(row("  Exported On     : ", exportedOn));
            pw.println(row("  Total Claims    : ", String.valueOf(claims.size())));
            pw.println(BLANK);

            if (claims.isEmpty()) {
                pw.println(MID);
                pw.println(row("  ", "  No claims found."));
            } else {
                int srNo = 1;
                for (Claim c : claims) {
                    pw.println(MID);
                    pw.println(row("  [" + srNo++ + "] Claim ID      : ", c.getClaimId()));
                    pw.println(row("      User ID         : ", c.getUserId()));
                    pw.println(row("      Policy ID       : ", c.getPolicyId()));
                    pw.println(row("      Claim Amount    : ", "INR " + String.format("%,.2f", c.getClaimAmount())));
                    pw.println(row("      Status          : ", c.getStatus()));
                    pw.println(row("      Filed On        : ", String.valueOf(c.getDate())));
                }
            }

            pw.println(BLANK);
            pw.println(BOT);

            System.out.println("[ADMIN] Claims report exported -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not write claims report: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  6. ADMIN ENROLLMENTS REPORT  — TXT
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Exports all enrollments (or role-filtered) as a formatted TXT report
     * into admin_documents/enrollments_report.txt
     */
    public static void exportEnrollmentsReport(
            ArrayList<DataStore.EnrollmentRecord> records, String adminName) {

        new File(ADMIN_DOCS_DIR).mkdirs();

        String filename = ADMIN_DOCS_DIR + File.separator + "enrollments_report.txt";
        String exportedOn = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));

        double totalPremium = 0;
        for (DataStore.EnrollmentRecord r : records) {
            totalPremium += r.premiumPaid;
        }

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {

            pw.println(TOP);
            pw.println(row("     ", "     ENROLLMENTS REPORT"));
            pw.println(row("         ", "     ShieldLife Insurance Pvt. Ltd."));
            pw.println(DIV);
            pw.println(row("  Exported By     : ", adminName));
            pw.println(row("  Exported On     : ", exportedOn));
            pw.println(row("  Total Records   : ", String.valueOf(records.size())));
            pw.println(row("  Total Premium   : ", "INR " + String.format("%,.2f", totalPremium)));
            pw.println(BLANK);

            if (records.isEmpty()) {
                pw.println(MID);
                pw.println(row("  ", "  No enrollments found."));
            } else {
                int srNo = 1;
                for (DataStore.EnrollmentRecord rec : records) {
                    pw.println(MID);
                    pw.println(row("  [" + srNo++ + "] User Name      : ", rec.user.getName()));
                    pw.println(row("      User ID         : ", rec.user.getId()));
                    pw.println(row("      Phone           : ", rec.user.getPhone()));
                    pw.println(row("      Policy Name     : ", rec.policyName));
                    pw.println(row("      Policy ID       : ", rec.policyId));
                    pw.println(row("      Policy Type     : ", rec.policyType));
                    pw.println(row("      Premium Paid    : ", "INR " + String.format("%,.2f", rec.premiumPaid)));
                }
            }

            pw.println(BLANK);
            pw.println(BOT);

            System.out.println("[ADMIN] Enrollments report exported -> " + filename);

        } catch (IOException e) {
            System.out.println("[ERROR] Could not write enrollments report: " + e.getMessage());
        }
    }

    /** Wrap value in quotes if it contains comma, quote, or newline */
    private static String csvSafe(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
