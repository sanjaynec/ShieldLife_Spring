package insurance.service;

import insurance.datastore.DataStore;
import insurance.policy.*;

import java.util.Comparator;

public class PolicyService {

    // Show all policies
    public static void showAllPolicies() {
        for (InsurancePolicy p : DataStore.policies) {
            p.displayBasicInfo();
        }
    }

    // Filter by type
    public static void filterByType(String type) {

        for (InsurancePolicy p : DataStore.policies) {

            if (type.equalsIgnoreCase("Health")
                    && p instanceof HealthInsurancePolicy) {
                p.displayBasicInfo();
            }

            else if (type.equalsIgnoreCase("Life")
                    && p instanceof LifeInsurancePolicy) {
                p.displayBasicInfo();
            }

            else if (type.equalsIgnoreCase("Vehicle")
                    && p instanceof VehicleInsurancePolicy) {
                p.displayBasicInfo();
            }
        }
    }

    // Sort by base premium
    public static void sortByPremium() {

        DataStore.policies.sort(
                Comparator.comparingDouble(InsurancePolicy::getBasePremium));

        System.out.println("Sorted by Premium (Low -> High)");
        showAllPolicies();
    }

    // Sort by rating
    public static void sortByRating() {

        DataStore.policies.sort(
                Comparator.comparingDouble(InsurancePolicy::getRating)
                        .reversed());

        System.out.println("Sorted by Rating (High -> Low)");
        showAllPolicies();
    }

    // Compare two policies
    public static void comparePolicies(String id1, String id2) {

        InsurancePolicy p1 = null;
        InsurancePolicy p2 = null;

        for (InsurancePolicy p : DataStore.policies) {

            if (p.getPolicyId().equalsIgnoreCase(id1)) {
                p1 = p;
            }

            if (p.getPolicyId().equalsIgnoreCase(id2)) {
                p2 = p;
            }
        }

        if (p1 != null && p2 != null) {

            System.out.println("------ POLICY 1 ------");
            p1.displayFullDetails();

            System.out.println("------ POLICY 2 ------");
            p2.displayFullDetails();

        } else {
            System.out.println("One or both policies not found.");
        }
    }

    // Top recommended (rating >= 4.5)
    public static void showTopRecommended() {

        System.out.println("--- Top Recommended Policies ---");

        for (InsurancePolicy p : DataStore.policies) {
            if (p.getRating() >= 4.5) {
                p.displayBasicInfo();
            }
        }
    }
}
