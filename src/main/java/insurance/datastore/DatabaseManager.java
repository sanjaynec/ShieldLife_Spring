package insurance.datastore;

import insurance.people.User;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.ArrayList;

public class DatabaseManager {

    private static final String URL = "jdbc:sqlite:data/insurance.db";

    /**
     * Initializes the database connection and creates the users table if it doesn't exist.
     */
    public static void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            String createTableSQL = "CREATE TABLE IF NOT EXISTS users ("
                    + "id TEXT PRIMARY KEY, "
                    + "name TEXT NOT NULL, "
                    + "age INTEGER NOT NULL, "
                    + "gender TEXT NOT NULL, "
                    + "phone TEXT NOT NULL, "
                    + "username TEXT UNIQUE NOT NULL, "
                    + "password TEXT NOT NULL, "
                    + "email TEXT, "
                    + "walletBalance REAL NOT NULL"
                    + ");";
            
            stmt.execute(createTableSQL);
            
            // Check if email column exists, if not add it (for existing databases)
            try {
                stmt.execute("ALTER TABLE users ADD COLUMN email TEXT;");
            } catch (SQLException ignored) {
                // Column already exists
            }
            
            System.out.println("[DB INFO] Database initialized successfully.");
            
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to initialize database: " + e.getMessage());
        }
    }

    /**
     * Obtains a connection to the SQLite database.
     */
    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    /**
     * Inserts a new user into the database.
     */
    public static boolean saveUser(User user) {
        String sql = "INSERT INTO users(id, name, age, gender, phone, username, password, email, walletBalance) " +
                     "VALUES(?,?,?,?,?,?,?,?,?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, user.getId());
            pstmt.setString(2, user.getName());
            pstmt.setInt(3, user.getAge());
            pstmt.setString(4, user.getGender());
            pstmt.setString(5, user.getPhone());
            pstmt.setString(6, user.getUsername());
            pstmt.setString(7, user.getPassword());
            pstmt.setString(8, user.getEmail());
            pstmt.setDouble(9, user.getWalletBalance());
            
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Error saving user: " + e.getMessage());
            return false;
        }
    }

    /**
     * Updates an existing user's wallet balance.
     */
    public static void updateUserWallet(User user) {
        String sql = "UPDATE users SET walletBalance = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
             
            pstmt.setDouble(1, user.getWalletBalance());
            pstmt.setString(2, user.getId());
            pstmt.executeUpdate();
             
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Error updating wallet balance: " + e.getMessage());
        }
    }

    /**
     * Authenticates a user based on username and password.
     * Returns a User object if successful, null if failed.
     */
    public static User authenticateUser(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    User u = new User(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getInt("age"),
                        rs.getString("gender"),
                        rs.getString("phone"),
                        rs.getString("username"),
                        rs.getString("password")
                    );
                    u.setEmail(rs.getString("email"));
                    
                    // Directly set wallet balance
                    double dbWallet = rs.getDouble("walletBalance");
                    // We need a way to set it directly, for now we adjust it
                    double current = u.getWalletBalance();
                    if (dbWallet > current) u.addToWallet(dbWallet - current);
                    else if (dbWallet < current) u.deductFromWallet(current - dbWallet);
                    
                    return u;
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Authentication error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Loads all users into memory (for existing DataStore arrays).
     */
    public static ArrayList<User> loadAllUsers() {
        ArrayList<User> userList = new ArrayList<>();
        String sql = "SELECT * FROM users";
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                User u = new User(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getInt("age"),
                    rs.getString("gender"),
                    rs.getString("phone"),
                    rs.getString("username"),
                    rs.getString("password")
                );
                u.setEmail(rs.getString("email"));
                
                double dbWallet = rs.getDouble("walletBalance");
                double current = u.getWalletBalance();
                if (dbWallet > current) u.addToWallet(dbWallet - current);
                else if (dbWallet < current) u.deductFromWallet(current - dbWallet);
                
                userList.add(u);
            }
            System.out.println("[DB INFO] Successfully loaded " + userList.size() + " users from database.");
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Loading users error: " + e.getMessage());
        }
        
        return userList;
    }
}
