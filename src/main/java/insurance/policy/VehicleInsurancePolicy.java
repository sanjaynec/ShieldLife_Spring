package insurance.policy;

public class VehicleInsurancePolicy extends InsurancePolicy {

    private String vehicleType;
    private boolean zeroDepreciation;

    public VehicleInsurancePolicy(String policyId,
            String policyName,
            double basePremium,
            double coverageAmount,
            double rating,
            String description,
            String benefitIfNoClaim,
            String vehicleType,
            boolean zeroDepreciation) {

        super(policyId, policyName, basePremium,
                coverageAmount, rating, description, benefitIfNoClaim);

        this.vehicleType = vehicleType;
        this.zeroDepreciation = zeroDepreciation;
    }

    @Override
    // 'vehicleValue' here is actually encoded: value + (accidentFactor *
    // 10_000_000)
    // to pass multiple parameters through the single 'double' argument signature of
    // the abstract method.
    // Ideally, we would refactor the abstract method to take a map or object, but
    // sticking to existing structure:
    // We will use the 'specificData' passed from Dashboard directly.
    // Dashboard passes: value + (accidentLoad * 50) -> This was a hack.
    // BETTER APPROACH: Let's assume 'vehicleValue' IS the value, and we add a
    // method for accident load?
    // No, we must override 'calculatePremium(int age, double factor)'.

    // Let's stick to the cleanest logic possible without changing the abstract
    // method signature too much:
    // We will interpret 'factor' as the TOTAL additional load calculated in
    // Dashboard.
    // So 'factor' = (Value * 0.02) + AccidentLoad.

    public double calculatePremium(int age, double totalLoadFactor) {

        // Base Premium + The Load Calculated externally (which includes value % and
        // accident penalty)
        double premium = basePremium + totalLoadFactor;
        return premium;
    }

    @Override
    protected void showExtraDetails() {
        System.out.println("Vehicle Type      : " + vehicleType);
        System.out.println("Zero Depreciation : " + zeroDepreciation);
    }
}
