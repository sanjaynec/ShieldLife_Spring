package insurance.policy;

public class LifeInsurancePolicy extends InsurancePolicy {

    private int policyTerm;
    private boolean accidentalBenefit;

    public LifeInsurancePolicy(String policyId,
            String policyName,
            double basePremium,
            double coverageAmount,
            double rating,
            String description,
            String benefitIfNoClaim,
            int policyTerm,
            boolean accidentalBenefit) {

        super(policyId, policyName, basePremium,
                coverageAmount, rating, description, benefitIfNoClaim);

        this.policyTerm = policyTerm;
        this.accidentalBenefit = accidentalBenefit;
    }

    @Override
    public double calculatePremium(int age, double factor) {

        double premium = basePremium;

        if (age > 45)
            premium += 4000;
        if (age > 55)
            premium += 7000;

        premium += factor;
        return premium;
    }

    @Override
    protected void showExtraDetails() {
        System.out.println("Policy Term (Years) : " + policyTerm);
        System.out.println("Accidental Benefit : " + accidentalBenefit);
    }
}
