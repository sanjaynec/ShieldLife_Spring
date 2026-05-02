package insurance.controller;

import insurance.datastore.DataStore;
import insurance.datastore.DatabaseManager;
import insurance.people.User;
import insurance.policy.EnrolledPolicy;
import insurance.policy.InsurancePolicy;
import insurance.util.FileManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    @GetMapping
    public List<DataStore.EnrollmentRecord> getEnrollments(@RequestParam(required = false) String userId) {
        if (userId != null) {
            List<DataStore.EnrollmentRecord> userEnrollments = new ArrayList<>();
            for (DataStore.EnrollmentRecord record : DataStore.enrollments) {
                if (record.user.getId().equals(userId)) {
                    userEnrollments.add(record);
                }
            }
            return userEnrollments;
        }
        return DataStore.enrollments;
    }

    @GetMapping("/bills")
    public List<insurance.system.Bill> getBills(@RequestParam String userId) {
        List<insurance.system.Bill> userBills = new ArrayList<>();
        for (insurance.system.Bill b : DataStore.bills) {
            if (b.getUserId().equals(userId)) {
                userBills.add(b);
            }
        }
        return userBills;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> enroll(@RequestBody Map<String, String> payload) {
        String userId = payload.get("userId");
        String policyId = payload.get("policyId");

        Map<String, Object> response = new HashMap<>();

        User user = null;
        for (User u : DataStore.users) {
            if (u.getId().equals(userId)) {
                user = u;
                break;
            }
        }

        InsurancePolicy policy = null;
        for (InsurancePolicy p : DataStore.policies) {
            if (p.getPolicyId().equals(policyId)) {
                policy = p;
                break;
            }
        }

        if (user == null || policy == null) {
            response.put("success", false);
            response.put("message", "User or Policy not found");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Check if already enrolled
        for (DataStore.EnrollmentRecord er : DataStore.enrollments) {
            if (er.user.getId().equals(userId) && er.policyId.equals(policyId)) {
                response.put("success", false);
                response.put("message", "You are already enrolled in this policy");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
        }

        // Create enrollment in PENDING_PAYMENT state
        DataStore.EnrollmentRecord record = new DataStore.EnrollmentRecord(
                user,
                policy.getPolicyId(),
                policy.getPolicyName(),
                policy.getClass().getSimpleName().replace("InsurancePolicy", ""),
                policy.getBasePremium() / 12.0);
        DataStore.enrollments.add(record);

        // Create the first bill (Immediate payment for initial month)
        String billId = "BILL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        insurance.system.Bill firstBill = new insurance.system.Bill(
                billId, userId, policyId, policy.getPolicyName(),
                policy.getBasePremium() / 12.0, LocalDate.now(), "INITIAL");
        DataStore.bills.add(firstBill);

        // Save data
        DataStore.saveData();

        response.put("success", true);
        response.put("message", "Enrollment request created. Please pay the initial premium from your wallet.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pay-bill")
    public ResponseEntity<Map<String, Object>> payBill(@RequestBody Map<String, String> payload) {
        String billId = payload.get("billId");
        Map<String, Object> response = new HashMap<>();

        insurance.system.Bill bill = null;
        for (insurance.system.Bill b : DataStore.bills) {
            if (b.getBillId().equals(billId)) {
                bill = b;
                break;
            }
        }

        if (bill == null || !"PENDING".equals(bill.getStatus())) {
            response.put("success", false);
            response.put("message", "Bill not found or already paid");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        User user = null;
        for (User u : DataStore.users) {
            if (u.getId().equals(bill.getUserId())) {
                user = u;
                break;
            }
        }

        if (user == null || user.getWalletBalance() < bill.getAmount()) {
            response.put("success", false);
            response.put("message", "Insufficient wallet balance");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Find enrollment record
        DataStore.EnrollmentRecord enrollment = null;
        for (DataStore.EnrollmentRecord er : DataStore.enrollments) {
            if (er.user.getId().equals(user.getId()) && er.policyId.equals(bill.getPolicyId())) {
                enrollment = er;
                break;
            }
        }

        if (enrollment == null) {
            response.put("success", false);
            response.put("message", "Enrollment record not found");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        // Strict Enforcement: Only allow payment if the bill is due within 15 days
        long daysUntilDue = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), bill.getDueDate());
        if (daysUntilDue > 15) {
            response.put("success", false);
            response.put("message",
                    "Payment not yet due. You can only pay your monthly premium within 15 days of the due date.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        // Deduct money
        user.deductFromWallet(bill.getAmount());
        DatabaseManager.updateUserWallet(user);

        // Update Bill
        bill.setStatus("PAID");

        // Update Enrollment
        enrollment.installmentsPaid++;
        enrollment.status = "ACTIVE";

        // Calculate next due date: 1 month after the current due date
        LocalDate currentDue = enrollment.nextDueDate != null ? enrollment.nextDueDate : LocalDate.now();
        LocalDate nextDue = currentDue.plusMonths(1);
        enrollment.nextDueDate = nextDue;

        // Log transaction
        FileManager.appendWalletTransaction(user, "DEBIT", bill.getAmount(),
                "Payment: " + bill.getPolicyName(), user.getWalletBalance());

        // Create next bill in PENDING state if it doesn't exist
        if (enrollment.installmentsPaid < enrollment.totalInstallments) {
            boolean alreadyExists = false;
            for (insurance.system.Bill existing : DataStore.bills) {
                if (existing.getPolicyId().equals(enrollment.policyId) &&
                        existing.getUserId().equals(user.getId()) &&
                        existing.getDueDate().equals(nextDue) &&
                        existing.getStatus().equals("PENDING")) {
                    alreadyExists = true;
                    break;
                }
            }

            if (!alreadyExists) {
                String nextBillId = "BILL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                insurance.system.Bill nextBill = new insurance.system.Bill(
                        nextBillId, user.getId(), enrollment.policyId, enrollment.policyName,
                        enrollment.premiumPaid, nextDue, "RENEWAL");
                DataStore.bills.add(nextBill);
            }
        }

        DataStore.saveData();

        response.put("success", true);
        response.put("message", "Bill paid successfully!");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pay-all")
    public ResponseEntity<Map<String, Object>> payAllInstallments(@RequestBody Map<String, String> payload) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message",
                "In real insurance, full advance payment of all premiums is not permitted. Please pay monthly installments as they become due.");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }
}
