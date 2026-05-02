package insurance;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class GetUsers {
    public static void main(String[] args) {
        String url = "jdbc:sqlite:data/insurance.db";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM users")) {
            
            System.out.println("--- USERS IN DATABASE ---");
            while (rs.next()) {
                System.out.println("Name: " + rs.getString("name") + 
                                   " | Username: " + rs.getString("username") + 
                                   " | Password: " + rs.getString("password"));
            }
            System.out.println("-------------------------");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
