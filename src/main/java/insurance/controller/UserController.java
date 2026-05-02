package insurance.controller;

import insurance.datastore.DataStore;
import insurance.datastore.DatabaseManager;
import insurance.people.User;
import insurance.util.FileManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/{userId}")
    public ResponseEntity<User> getUser(@PathVariable String userId) {
        for (User u : DataStore.users) {
            if (u.getId().equals(userId)) {
                return ResponseEntity.ok(u);
            }
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @GetMapping
    public java.util.List<User> getAllUsers() {
        return DataStore.users;
    }

    @PostMapping("/{userId}/wallet/topup")
    public ResponseEntity<Map<String, Object>> topupWallet(@PathVariable String userId, @RequestBody Map<String, String> payload) {
        String amountStr = payload.get("amount");
        Map<String, Object> response = new HashMap<>();

        if (amountStr == null) {
            response.put("success", false);
            response.put("message", "Amount is required");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        try {
            double amount = Double.parseDouble(amountStr);
            for (User u : DataStore.users) {
                if (u.getId().equals(userId)) {
                    u.addToWallet(amount);
                    DatabaseManager.updateUserWallet(u);
                    FileManager.appendWalletTransaction(u, "CREDIT", amount, "Wallet Top-up", u.getWalletBalance());
                    DataStore.saveData();
                    
                    response.put("success", true);
                    response.put("message", "Wallet topped up instantly. Database updated.");
                    response.put("newBalance", u.getWalletBalance());
                    return ResponseEntity.ok(response);
                }
            }
            
            response.put("success", false);
            response.put("message", "User not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (NumberFormatException e) {
            response.put("success", false);
            response.put("message", "Invalid amount format");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }
}
