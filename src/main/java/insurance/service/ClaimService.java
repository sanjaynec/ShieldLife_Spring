package insurance.service;

import insurance.datastore.DataStore;
import insurance.claim.Claim;
import insurance.people.User;

import insurance.policy.EnrolledPolicy;

public class ClaimService {

    public static void fileClaim(User user,
            String policyId,
            double amount) {

        // Validation: Check if user is enrolled in this policy
        boolean isEnrolled = false;
        for (EnrolledPolicy ep : user.getEnrolledPolicies()) {
            if (ep.getPolicyId().equalsIgnoreCase(policyId)) {
                isEnrolled = true;
                break;
            }
        }

        if (!isEnrolled) {
            System.out.println("Error: You are not enrolled in Policy ID: " + policyId);
            System.out.println("Cannot file claim for a policy you do not own.");
            return;
        }

        String claimId = "C" + (DataStore.claims.size() + 1);

        Claim claim = new Claim(
                claimId,
                user.getId(),
                policyId,
                amount);

        DataStore.claims.add(claim);

        System.out.println("Claim filed successfully!");
        claim.displayClaim();
    }

    // Track user claims
    public static void viewUserClaims(User user) {

        for (Claim c : DataStore.claims) {
            if (c.getUserId().equals(user.getId())) {
                c.displayClaim();
            }
        }
    }

    // Admin updates claim status
    public static void updateClaimStatus(String claimId,
            String newStatus) {

        for (Claim c : DataStore.claims) {

            if (c.getClaimId().equalsIgnoreCase(claimId)) {
                c.setStatus(newStatus);
                System.out.println("Claim status updated!");
                return;
            }
        }

        System.out.println("Claim not found.");
    }
}
