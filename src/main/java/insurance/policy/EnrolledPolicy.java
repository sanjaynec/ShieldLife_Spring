package insurance.policy;

import java.time.LocalDate;

public class EnrolledPolicy implements java.io.Serializable {
    private String policyId;
    private String policyName;
    private double premiumAmount;
    private LocalDate startDate;
    private LocalDate endDate;
    private double totalCoverage;
    private String status; // "Active", "Expired"

    public EnrolledPolicy(String policyId, String policyName, double premiumAmount, LocalDate startDate,
            int durationYears, double totalCoverage) {
        this.policyId = policyId;
        this.policyName = policyName;
        this.premiumAmount = premiumAmount;
        this.startDate = startDate;
        this.endDate = startDate.plusYears(durationYears);
        this.totalCoverage = totalCoverage;
        this.status = "Active";
    }

    public String getPolicyId() {
        return policyId;
    }

    public String getPolicyName() {
        return policyName;
    }

    public double getPremiumAmount() {
        return premiumAmount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public double getTotalCoverage() {
        return totalCoverage;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void displayEnrolledDetails() {
        System.out.println("    Policy Name: " + policyName);
        System.out.println("    Premium: INR " + String.format("%.2f", premiumAmount) + " / month");
        System.out.println("    Coverage: INR " + totalCoverage);
        System.out.println("    Start Date: " + startDate);
        System.out.println("    End Date: " + endDate);
        System.out.println("    Status: " + status);
        System.out.println("-------------------------------------------------");
    }
}
