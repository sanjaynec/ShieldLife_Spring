package insurance.claim;

import java.time.LocalDate;

public class Claim implements java.io.Serializable {

    private String claimId;
    private String userId;
    private String policyId;
    private double claimAmount;
    private String status;
    private LocalDate date;

    public Claim(String claimId,
            String userId,
            String policyId,
            double claimAmount) {

        this.claimId = claimId;
        this.userId = userId;
        this.policyId = policyId;
        this.claimAmount = claimAmount;
        this.status = "Pending";
        this.date = LocalDate.now();
    }

    public String getClaimId() {
        return claimId;
    }

    public String getUserId() {
        return userId;
    }

    public String getPolicyId() {
        return policyId;
    }

    public String getStatus() {
        return status;
    }

    public double getClaimAmount() {
        return claimAmount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void displayClaim() {
        System.out.println("--------------------------------");
        System.out.println("Claim ID     : " + claimId);
        System.out.println("User ID      : " + userId);
        System.out.println("Policy ID    : " + policyId);
        System.out.println("Claim Amount : INR " + claimAmount);
        System.out.println("Status       : " + status);
        System.out.println("Date         : " + date);
    }
}
