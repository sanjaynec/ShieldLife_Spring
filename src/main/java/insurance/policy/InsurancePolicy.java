package insurance.policy;

public abstract class InsurancePolicy implements java.io.Serializable {

    protected String policyId;
    protected String policyName;
    protected double basePremium;
    protected double coverageAmount;
    protected double rating;
    protected String description;
    protected String benefitIfNoClaim;

    public InsurancePolicy(String policyId,
            String policyName,
            double basePremium,
            double coverageAmount,
            double rating,
            String description,
            String benefitIfNoClaim) {

        this.policyId = policyId;
        this.policyName = policyName;
        this.basePremium = basePremium;
        this.coverageAmount = coverageAmount;
        this.rating = rating;
        this.description = description;
        this.benefitIfNoClaim = benefitIfNoClaim;
    }

    public String getPolicyId() {
        return policyId;
    }

    public String getPolicyName() {
        return policyName;
    }

    public double getBasePremium() {
        return basePremium;
    }

    public double getCoverageAmount() {
        return coverageAmount;
    }

    protected int enrolledCount = 0;

    public void incrementEnrollment() {
        this.enrolledCount++;
    }

    public int getEnrolledCount() {
        return enrolledCount;
    }

    public double getRating() {
        // Dynamic rating: use base rating + popularity boost (0.05 per user)
        double dynamicRating = this.rating + (enrolledCount * 0.05);
        if (dynamicRating > 5.0)
            return 5.0;
        return dynamicRating;
    }

    public void displayBasicInfo() {
        System.out.println("--------------------------------");
        System.out.println("Policy ID   : " + policyId);
        System.out.println("Policy Name : " + policyName);
        System.out.println("Coverage    : INR " + coverageAmount);
        System.out.println("BasePremium : INR " + basePremium);
        System.out.println("Rating      : " + getRating() + " / 5.0");
        System.out.println("Description : " + description);
        System.out.println("Benefit (No Claim): " + benefitIfNoClaim);
    }

    public void displayFullDetails() {
        displayBasicInfo();
        System.out.println("\n--- Description ---");
        System.out.println(description);
        System.out.println("\n--- Benefits if NO Claim ---");
        System.out.println(benefitIfNoClaim);
        System.out.println("\n--- Extra Details ---");
        showExtraDetails();
    }

    // Dynamic premium calculation
    public abstract double calculatePremium(int age, double factor);

    protected abstract void showExtraDetails();
}
