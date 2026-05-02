package insurance.controller;

import insurance.datastore.DataStore;
import insurance.people.User;
import insurance.policy.EnrolledPolicy;
import insurance.util.FileManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private User getUser(String userId) {
        for (User u : DataStore.users) {
            if (u.getId().equals(userId)) {
                return u;
            }
        }
        return null;
    }

    private String readFile(String filepath) {
        try {
            return new String(Files.readAllBytes(Paths.get(filepath)));
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Generates a bills document from the DataStore.enrollments list (since User objects
     * don't store enrollments directly in the Spring Boot version).
     */
    private void generateBillsFromEnrollments(User user) {
        List<DataStore.EnrollmentRecord> userEnrollments = new ArrayList<>();
        for (DataStore.EnrollmentRecord rec : DataStore.enrollments) {
            if (rec.user.getId().equals(user.getId())) {
                userEnrollments.add(rec);
            }
        }
        if (userEnrollments.isEmpty()) return;

        String userDir = "user_documents" + File.separator + user.getUsername();
        new File(userDir).mkdirs();
        String filename = userDir + File.separator + user.getUsername() + "_bills.txt";

        String billDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        String billTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String billDateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"));
        String billNo = "BILL" + System.currentTimeMillis();

        String TOP = "╔══════════════════════════════════════════════════════════════╗";
        String BOT = "╚══════════════════════════════════════════════════════════════╝";
        String DIV = "╠══════════════════════════════════════════════════════════════╣";
        String MID = "╟──────────────────────────────────────────────────────────────╢";
        String BLANK = "║                                                              ║";
        int INNER = 60;

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {
            pw.println(TOP);
            pw.println(boxRow("     ", "     INSURANCE BILL STATEMENT", INNER));
            pw.println(boxRow("         ", "     ShieldLife Insurance Pvt. Ltd.", INNER));
            pw.println(boxRow("  ", "  CIN: U66000MH2024PTC123456  |  IRDAI Reg: 567", INNER));
            pw.println(DIV);
            pw.println(boxRow("  Bill No         : ", billNo, INNER));
            pw.println(boxRow("  Bill Date       : ", billDate, INNER));
            pw.println(boxRow("  Bill Time       : ", billTime, INNER));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(boxRow("  ", "  CUSTOMER DETAILS", INNER));
            pw.println(MID);
            pw.println(boxRow("  Name            : ", user.getName(), INNER));
            pw.println(boxRow("  User ID         : ", user.getId(), INNER));
            pw.println(boxRow("  Phone           : ", user.getPhone(), INNER));
            pw.println(boxRow("  Gender          : ", user.getGender(), INNER));
            pw.println(BLANK);
            pw.println(MID);
            pw.println(boxRow("  ", "  POLICY DETAILS", INNER));
            pw.println(MID);

            int srNo = 1;
            double totalAnnual = 0;
            double totalMonthly = 0;
            for (DataStore.EnrollmentRecord rec : userEnrollments) {
                double monthly = rec.premiumPaid;
                double annual = monthly * 12;
                totalAnnual += annual;
                totalMonthly += monthly;
                pw.println(boxRow("  [" + srNo++ + "] Policy Name    : ", rec.policyName, INNER));
                pw.println(boxRow("      Policy ID       : ", rec.policyId, INNER));
                pw.println(boxRow("      Policy Type     : ", rec.policyType, INNER));
                pw.println(boxRow("      Enrolled On     : ", rec.enrollDate.toString(), INNER));
                pw.println(boxRow("      Monthly Premium : ", "INR " + String.format("%,.2f", monthly), INNER));
                pw.println(boxRow("      Annual Premium  : ", "INR " + String.format("%,.2f", annual), INNER));
                pw.println(MID);
            }

            pw.println(boxRow("  TOTAL POLICIES         : ", String.valueOf(userEnrollments.size()), INNER));
            pw.println(boxRow("  TOTAL MONTHLY PREMIUM  : ", "INR " + String.format("%,.2f", totalMonthly), INNER));
            pw.println(boxRow("  TOTAL ANNUAL PREMIUM   : ", "INR " + String.format("%,.2f", totalAnnual), INNER));
            pw.println(boxRow("  GST (18%)              : ", "INR " + String.format("%,.2f", totalAnnual * 0.18), INNER));
            pw.println(boxRow("  GRAND TOTAL (Annual)   : ", "INR " + String.format("%,.2f", totalAnnual * 1.18), INNER));
            pw.println(DIV);
            pw.println(boxRow("  CURRENT WALLET BALANCE : ", "INR " + String.format("%,.2f", user.getWalletBalance()), INNER));
            pw.println(BLANK);
            pw.println(boxRow("  Payment Mode    : ", "Wallet (Online)", INNER));
            pw.println(boxRow("  Generated On    : ", billDateTime, INNER));
            pw.println(BLANK);
            pw.println(boxRow("  ", "  This is a computer-generated bill. No signature required.", INNER));
            pw.println(boxRow("  ", "  For queries: 1800-XXX-XXXX | support@shieldlife.in", INNER));
            pw.println(BLANK);
            pw.println(BOT);
        } catch (IOException e) {
            System.out.println("[ERROR] Could not write bill: " + e.getMessage());
        }
    }

    private String boxRow(String prefix, String value, int inner) {
        int remaining = inner - prefix.length();
        if (remaining < 0) remaining = 0;
        String v = String.format("%-" + remaining + "s", value);
        if (v.length() > remaining) v = v.substring(0, remaining);
        return "║" + prefix + v + "║";
    }

    @GetMapping("/bills")
    public ResponseEntity<Map<String, Object>> getBills(@RequestParam String userId) {
        User user = getUser(userId);
        Map<String, Object> response = new HashMap<>();

        if (user == null) {
            response.put("success", false);
            response.put("message", "User not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        // Check if user has any enrollments
        long count = DataStore.enrollments.stream().filter(r -> r.user.getId().equals(userId)).count();
        if (count == 0) {
            response.put("success", false);
            response.put("message", "No enrolled policies found. Enroll in a policy first.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        // Generate latest bill from enrollment records
        generateBillsFromEnrollments(user);

        String filename = "user_documents" + File.separator + user.getUsername() + File.separator + user.getUsername() + "_bills.txt";
        String content = readFile(filename);

        if (content != null) {
            response.put("success", true);
            response.put("content", content);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Could not generate bill document");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/wallet")
    public ResponseEntity<Map<String, Object>> getWalletStatement(@RequestParam String userId) {
        User user = getUser(userId);
        Map<String, Object> response = new HashMap<>();

        if (user == null) {
            response.put("success", false);
            response.put("message", "User not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        String filename = "user_documents" + File.separator + user.getUsername() + File.separator + user.getUsername() + "_wallet_statement.txt";
        String content = readFile(filename);

        if (content != null) {
            response.put("success", true);
            response.put("content", content);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Wallet statement not found. Add funds or enroll in a policy first.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @GetMapping("/certificate")
    public ResponseEntity<Map<String, Object>> getCertificate(@RequestParam String userId, @RequestParam String policyId) {
        User user = getUser(userId);
        Map<String, Object> response = new HashMap<>();

        if (user == null) {
            response.put("success", false);
            response.put("message", "User not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        String filename = "user_documents" + File.separator + user.getUsername() + File.separator + user.getUsername() + "_" + policyId + "_certificate.txt";
        String content = readFile(filename);

        if (content != null) {
            response.put("success", true);
            response.put("content", content);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Certificate not found for policy " + policyId + ".");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @GetMapping("/admin/claims-report")
    public ResponseEntity<Map<String, Object>> exportClaimsReport(@RequestParam(required = false, defaultValue = "ALL") String adminRole) {
        Map<String, Object> response = new HashMap<>();
        try {
            String dir = "admin_documents";
            new File(dir).mkdirs();
            String filename = dir + File.separator + "claims_report_" + System.currentTimeMillis() + ".csv";
            
            StringBuilder csv = new StringBuilder("Claim ID,User ID,Policy ID,Amount,Date,Status\n");
            for (insurance.claim.Claim c : DataStore.claims) {
                // Filter by role
                insurance.policy.InsurancePolicy pol = null;
                for (insurance.policy.InsurancePolicy p : DataStore.policies) {
                    if (p.getPolicyId().equals(c.getPolicyId())) {
                        pol = p; break;
                    }
                }
                if (pol != null && !adminRole.equals("ALL")) {
                    String type = "";
                    if (pol instanceof insurance.policy.VehicleInsurancePolicy) type = "Vehicle";
                    else if (pol instanceof insurance.policy.HealthInsurancePolicy) type = "Health";
                    else if (pol instanceof insurance.policy.LifeInsurancePolicy) type = "Life";
                    
                    if (!type.equalsIgnoreCase(adminRole)) continue;
                }
                
                csv.append(c.getClaimId()).append(",")
                   .append(c.getUserId()).append(",")
                   .append(c.getPolicyId()).append(",")
                   .append(c.getClaimAmount()).append(",")
                   .append(c.getDate()).append(",")
                   .append(c.getStatus()).append("\n");
            }
            
            Files.write(Paths.get(filename), csv.toString().getBytes());
            
            response.put("success", true);
            response.put("content", csv.toString());
            response.put("filename", "claims_report.csv");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to generate claims report");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/admin/enrollments-report")
    public ResponseEntity<Map<String, Object>> exportEnrollmentsReport(@RequestParam(required = false, defaultValue = "ALL") String adminRole) {
        Map<String, Object> response = new HashMap<>();
        try {
            String dir = "admin_documents";
            new File(dir).mkdirs();
            String filename = dir + File.separator + "enrollments_report_" + System.currentTimeMillis() + ".csv";
            
            StringBuilder csv = new StringBuilder("User ID,User Name,Policy ID,Policy Name,Type,Premium Paid,Installments Paid,Total Installments,Status\n");
            for (DataStore.EnrollmentRecord e : DataStore.enrollments) {
                if (!adminRole.equals("ALL") && !e.policyType.equalsIgnoreCase(adminRole)) {
                    continue;
                }
                csv.append(e.user.getId()).append(",")
                   .append(e.user.getName()).append(",")
                   .append(e.policyId).append(",")
                   .append(e.policyName).append(",")
                   .append(e.policyType).append(",")
                   .append(e.premiumPaid).append(",")
                   .append(e.installmentsPaid).append(",")
                   .append(e.totalInstallments).append(",")
                   .append(e.status).append("\n");
            }
            
            Files.write(Paths.get(filename), csv.toString().getBytes());
            
            response.put("success", true);
            response.put("content", csv.toString());
            response.put("filename", "enrollments_report.csv");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to generate enrollments report");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
