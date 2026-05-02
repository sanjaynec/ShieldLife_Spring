package insurance.controller;

import insurance.datastore.DataStore;
import insurance.policy.InsurancePolicy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;

import insurance.policy.HealthInsurancePolicy;
import insurance.policy.LifeInsurancePolicy;
import insurance.policy.VehicleInsurancePolicy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    @GetMapping
    public List<Map<String, Object>> getPolicies(@RequestParam(required = false) String role) {
        List<Map<String, Object>> policyList = new ArrayList<>();
        for (InsurancePolicy p : DataStore.policies) {
            String category = p.getClass().getSimpleName().replace("InsurancePolicy", "");
            
            if (role != null && !role.equals("ALL") && !role.equalsIgnoreCase(category)) {
                continue;
            }
            
            Map<String, Object> map = new HashMap<>();
            map.put("policyId", p.getPolicyId());
            map.put("policyName", p.getPolicyName());
            map.put("category", p.getClass().getSimpleName().replace("InsurancePolicy", ""));
            map.put("premiumAmount", p.getBasePremium());
            map.put("coverageAmount", p.getCoverageAmount());
            map.put("rating", p.getRating());
            policyList.add(map);
        }
        return policyList;
    }

    @PostMapping("/request")
    public ResponseEntity<Map<String, Object>> requestPolicy(@RequestBody Map<String, String> payload) {
        Map<String, Object> response = new HashMap<>();

        try {
            String role = payload.get("role"); // "ALL" or "Health" etc.
            String type = payload.get("type"); // "Health", "Life", "Vehicle"
            String id = payload.get("policyId");
            String name = payload.get("policyName");
            double premium = Double.parseDouble(payload.get("premium"));
            double coverage = Double.parseDouble(payload.get("coverage"));
            String desc = payload.getOrDefault("description", "New policy");
            String benefits = payload.getOrDefault("benefits", "Standard benefits");
            
            if (!"ALL".equals(role) && !role.equalsIgnoreCase(type)) {
                response.put("success", false);
                response.put("message", "Unauthorized: You can only add policies for your own department (" + role + ").");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            InsurancePolicy newPolicy;
            if ("Health".equalsIgnoreCase(type)) {
                newPolicy = new HealthInsurancePolicy(id, name, premium, coverage, 4.0, desc, benefits, true, true);
            } else if ("Life".equalsIgnoreCase(type)) {
                newPolicy = new LifeInsurancePolicy(id, name, premium, coverage, 4.0, desc, benefits, 60, true);
            } else if ("Vehicle".equalsIgnoreCase(type)) {
                newPolicy = new VehicleInsurancePolicy(id, name, premium, coverage, 4.0, desc, benefits, "Car", true);
            } else {
                response.put("success", false);
                response.put("message", "Invalid policy type");
                return ResponseEntity.badRequest().body(response);
            }

            if ("ALL".equals(role)) {
                DataStore.policies.add(newPolicy);
                response.put("message", "Policy added directly successfully.");
            } else {
                DataStore.pendingPolicies.add(newPolicy);
                response.put("message", "Policy creation requested. Pending Super Admin approval.");
            }
            
            response.put("success", true);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to add policy: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/pending")
    public List<Map<String, Object>> getPendingPolicies() {
        List<Map<String, Object>> policyList = new ArrayList<>();
        for (InsurancePolicy p : DataStore.pendingPolicies) {
            Map<String, Object> map = new HashMap<>();
            map.put("policyId", p.getPolicyId());
            map.put("policyName", p.getPolicyName());
            map.put("category", p.getClass().getSimpleName().replace("InsurancePolicy", ""));
            map.put("premiumAmount", p.getBasePremium());
            map.put("coverageAmount", p.getCoverageAmount());
            map.put("rating", p.getRating());
            policyList.add(map);
        }
        return policyList;
    }

    @PutMapping("/pending/{policyId}/status")
    public ResponseEntity<Map<String, Object>> updatePendingPolicy(@PathVariable String policyId, @RequestBody Map<String, String> payload) {
        String status = payload.get("status"); // "Approved" or "Rejected"
        Map<String, Object> response = new HashMap<>();

        Iterator<InsurancePolicy> it = DataStore.pendingPolicies.iterator();
        while (it.hasNext()) {
            InsurancePolicy p = it.next();
            if (p.getPolicyId().equals(policyId)) {
                it.remove();
                if ("Approved".equalsIgnoreCase(status)) {
                    DataStore.policies.add(p);
                    response.put("message", "Policy approved and added to catalog.");
                } else {
                    response.put("message", "Policy rejected.");
                }
                response.put("success", true);
                return ResponseEntity.ok(response);
            }
        }

        response.put("success", false);
        response.put("message", "Pending policy not found.");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
