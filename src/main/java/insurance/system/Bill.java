package insurance.system;

import java.io.Serializable;
import java.time.LocalDate;

public class Bill implements Serializable {
    private String billId;
    private String userId;
    private String policyId;
    private String policyName;
    private double amount;
    private LocalDate dueDate;
    private String status; // PENDING, PAID
    private String type;   // INITIAL, RENEWAL

    public Bill(String billId, String userId, String policyId, String policyName, double amount, LocalDate dueDate, String type) {
        this.billId = billId;
        this.userId = userId;
        this.policyId = policyId;
        this.policyName = policyName;
        this.amount = amount;
        this.dueDate = dueDate;
        this.status = "PENDING";
        this.type = type;
    }

    // Getters and Setters
    public String getBillId() { return billId; }
    public String getUserId() { return userId; }
    public String getPolicyId() { return policyId; }
    public String getPolicyName() { return policyName; }
    public double getAmount() { return amount; }
    public LocalDate getDueDate() { return dueDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getType() { return type; }
}
