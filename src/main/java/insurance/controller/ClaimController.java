package insurance.controller;

import insurance.claim.Claim;
import insurance.datastore.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import insurance.policy.InsurancePolicy;
import insurance.datastore.DatabaseManager;
import insurance.people.User;
import insurance.util.FileManager;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private String getPolicyCategory(String policyId) {
        for (InsurancePolicy p : DataStore.policies) {
            if (p.getPolicyId().equals(policyId)) {
                return p.getClass().getSimpleName().replace("InsurancePolicy", "");
            }
        }
        return "";
    }

    @GetMapping
    public List<Claim> getClaims(@RequestParam(required = false) String userId, @RequestParam(required = false) String role) {
        List<Claim> filteredClaims = new ArrayList<>();
        
        for (Claim claim : DataStore.claims) {
            // Filter by userId if provided
            if (userId != null && !claim.getUserId().equals(userId)) {
                continue;
            }
            
            // Filter by role if provided
            if (role != null && !role.equals("ALL")) {
                String category = getPolicyCategory(claim.getPolicyId());
                if (!role.equalsIgnoreCase(category)) {
                    continue;
                }
            }
            
            filteredClaims.add(claim);
        }
        
        return filteredClaims;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> fileClaim(@RequestBody Map<String, String> payload) {
        String userId = payload.get("userId");
        String policyId = payload.get("policyId");
        String amountStr = payload.get("amount");
        
        Map<String, Object> response = new HashMap<>();

        if (userId == null || policyId == null || amountStr == null) {
            response.put("success", false);
            response.put("message", "Missing required fields");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        try {
            double amount = Double.parseDouble(amountStr);
            // Generate simple claim ID
            String claimId = "CLM-" + (System.currentTimeMillis() % 10000);
            Claim claim = new Claim(claimId, userId, policyId, amount);
            DataStore.claims.add(claim);
            DataStore.saveData();

            response.put("success", true);
            response.put("message", "Claim submitted securely to the database.");
            return ResponseEntity.ok(response);
        } catch (NumberFormatException e) {
            response.put("success", false);
            response.put("message", "Invalid amount format");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }

    @PutMapping("/{claimId}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable String claimId, @RequestBody Map<String, String> payload) {
        String newStatus = payload.get("status");
        Map<String, Object> response = new HashMap<>();

        for (Claim claim : DataStore.claims) {
            if (claim.getClaimId().equals(claimId)) {
                String oldStatus = claim.getStatus();
                claim.setStatus(newStatus);
                
                // If claim is being approved, add money to user wallet
                if (newStatus.equalsIgnoreCase("Approved") && !oldStatus.equalsIgnoreCase("Approved")) {
                    User targetUser = null;
                    for (User u : DataStore.users) {
                        if (u.getId().equals(claim.getUserId())) {
                            targetUser = u;
                            break;
                        }
                    }
                    
                    if (targetUser != null) {
                        targetUser.addToWallet(claim.getClaimAmount());
                        DatabaseManager.updateUserWallet(targetUser);
                        
                        // Log wallet transaction
                        FileManager.appendWalletTransaction(targetUser, "CREDIT", claim.getClaimAmount(), 
                            "Claim Approved: " + claim.getClaimId(), targetUser.getWalletBalance());
                    }
                }
                
                DataStore.saveData();
                response.put("success", true);
                response.put("message", "Claim marked as " + newStatus + (newStatus.equalsIgnoreCase("Approved") ? " and funds credited to wallet." : ""));
                return ResponseEntity.ok(response);
            }
        }

        response.put("success", false);
        response.put("message", "Claim not found");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
