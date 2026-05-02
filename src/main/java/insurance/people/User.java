package insurance.people;

import java.util.ArrayList;
import insurance.policy.EnrolledPolicy;

public class User extends Person {

    private String username;
    private String password;
    private String email;
    private double walletBalance;

    private ArrayList<EnrolledPolicy> enrolledPolicies;
    private ArrayList<Person> familyMembers;

    public User(String id, String name, int age,
            String gender, String phone,
            String username, String password) {

        super(id, name, age, gender, phone);
        this.username = username;
        this.password = password;
        this.walletBalance = 50000.0; // Default wallet balance: INR 50,000

        enrolledPolicies = new ArrayList<>();
        familyMembers = new ArrayList<>();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public double getWalletBalance() {
        return walletBalance;
    }

    public void addToWallet(double amount) {
        walletBalance += amount;
    }

    /**
     * Deducts amount from wallet. Returns true if successful, false if insufficient
     * balance.
     */
    public boolean deductFromWallet(double amount) {
        if (walletBalance < amount) {
            return false;
        }
        walletBalance -= amount;
        return true;
    }

    public void addFamilyMember(Person member) {
        familyMembers.add(member);
    }

    public ArrayList<Person> getFamilyMembers() {
        return familyMembers;
    }

    public void enrollPolicy(EnrolledPolicy policy) {
        enrolledPolicies.add(policy);
    }

    public ArrayList<EnrolledPolicy> getEnrolledPolicies() {
        return enrolledPolicies;
    }

    public void viewEnrolledPolicies() {
        System.out.println("\n--- YOUR ENROLLED POLICIES ---");
        if (enrolledPolicies.isEmpty()) {
            System.out.println("No policy enrolled.");
        } else {
            for (EnrolledPolicy ep : enrolledPolicies) {
                ep.displayEnrolledDetails();
            }
        }
    }
}
