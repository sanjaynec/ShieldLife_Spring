package insurance.people;

public class Admin extends Person {

    private String username;
    private String password;
    private String role; // ALL / Health / Life / Vehicle

    public Admin(String id, String name, int age,
                 String gender, String phone,
                 String username, String password,
                 String role) {

        super(id, name, age, gender, phone);
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
}
