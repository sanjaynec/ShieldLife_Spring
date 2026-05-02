package insurance.policy;

public class HealthInsurancePolicy extends InsurancePolicy {

    private boolean maternityCover;
    private boolean cashlessHospital;

    public HealthInsurancePolicy(String policyId,
            String policyName,
            double basePremium,
            double coverageAmount,
            double rating,
            String description,
            String benefitIfNoClaim,
            boolean maternityCover,
            boolean cashlessHospital) {

        super(policyId, policyName, basePremium,
                coverageAmount, rating, description, benefitIfNoClaim);

        this.maternityCover = maternityCover;
        this.cashlessHospital = cashlessHospital;
    }

    @Override
    public double calculatePremium(int age, double factor) {

        double premium = basePremium;

        if (age > 40)
            premium += 3000;
        if (age > 60)
            premium += 6000;

        premium += factor;
        return premium;
    }

    @Override
    protected void showExtraDetails() {
        System.out.println("Maternity Cover   : " + maternityCover);
        System.out.println("Cashless Hospital : " + cashlessHospital);
    }
}
