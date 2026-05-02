package insurance.controller;

import insurance.auth.AdminAuth;
import insurance.auth.UserAuth;
import insurance.datastore.DataStore;
import insurance.datastore.DatabaseManager;
import insurance.people.Admin;
import insurance.people.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        String username = credentials.get("username");
        String password = credentials.get("password");
        String role = credentials.getOrDefault("role", "user");

        Map<String, Object> response = new HashMap<>();

        if ("admin".equals(role)) {
            Admin admin = AdminAuth.login(username, password);
            if (admin != null) {
                response.put("success", true);
                response.put("user", admin);
                response.put("role", "admin");
                return ResponseEntity.ok(response);
            }
        } else {
            User user = UserAuth.login(username, password);
            if (user != null) {
                response.put("success", true);
                response.put("user", user);
                response.put("role", "user");
                return ResponseEntity.ok(response);
            }
        }

        response.put("success", false);
        response.put("message", "Invalid credentials");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> payload) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String name = payload.get("name");
            String username = payload.get("username");
            String password = payload.get("password");
            String ageStr = payload.getOrDefault("age", "30");
            String gender = payload.getOrDefault("gender", "Not Specified");
            String phone = payload.getOrDefault("phone", "0000000000");
            String email = payload.getOrDefault("email", username + "@shieldlife.com");

            if (name == null || username == null || password == null) {
                response.put("success", false);
                response.put("message", "Missing required fields: name, username, or password");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            int age = 30;
            try {
                age = Integer.parseInt(ageStr);
            } catch (NumberFormatException e) {
                // Keep default age if invalid
            }

            // Generate a more unique ID
            String id = "U" + (System.currentTimeMillis() % 1000000) + (int)(Math.random() * 100);
            User user = new User(id, name, age, gender, phone, username, password);
            user.setEmail(email);

            // Use UserAuth for registration to ensure consistency
            UserAuth.register(user);
            
            // Check if user was actually added (UserAuth.register prints error if duplicate)
            boolean exists = false;
            for (User u : DataStore.users) {
                if (u.getUsername().equalsIgnoreCase(username)) {
                    exists = true;
                    break;
                }
            }

            if (exists) {
                response.put("success", true);
                response.put("message", "Registration successful");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Registration failed. Username might be taken or database error occurred.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Server error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
