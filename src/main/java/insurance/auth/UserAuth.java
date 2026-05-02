package insurance.auth;

import insurance.datastore.DataStore;
import insurance.datastore.DatabaseManager;
import insurance.people.User;

public class UserAuth {

    /**
     * Register a new user — saves to SQLite database via DatabaseManager.
     */
    public static void register(User user) {

        // Validate user object
        if (user == null) {
            System.out.println("[ERROR] Registration failed: User data is null.");
            return;
        }

        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            System.out.println("[ERROR] Registration failed: Username cannot be empty.");
            return;
        }

        // Check for duplicate username in current tracking
        for (User existing : DataStore.users) {
            if (existing.getUsername().equalsIgnoreCase(user.getUsername())) {
                System.out.println("[ERROR] Username '" + user.getUsername() + "' is already taken. Please choose another.");
                return;
            }
        }

        // Save to SQLite database
        boolean success = DatabaseManager.saveUser(user);
        
        if (success) {
            // Only add to in-memory store if DB save works
            DataStore.users.add(user);
            System.out.println("User registered successfully!");
            System.out.println("You can now login with username: " + user.getUsername());
        } else {
            System.out.println("[ERROR] Registration failed due to a database error.");
        }
    }

    /**
     * Login an existing user using SQLite database validation.
     * Returns User object if successful, null if failed.
     */
    public static User login(String username, String password) {

        if (username == null || password == null) {
            System.out.println("[ERROR] Username/password cannot be null.");
            return null;
        }

        // Authenticate directly against the database
        User authenticatedUser = DatabaseManager.authenticateUser(username, password);
        
        if (authenticatedUser != null) {
            // Check if user is already in memory list
            for (User u : DataStore.users) {
                if (u.getUsername().equals(username)) {
                    return u;
                }
            }
            // If not in memory but authenticated in DB, add them to memory
            DataStore.users.add(authenticatedUser);
            return authenticatedUser;
        }

        return null; // Invalid credentials
    }
}
