package insurance.auth;

import insurance.datastore.DataStore;
import insurance.people.Admin;

public class AdminAuth {

    public static Admin login(String username, String password) {

        for (Admin a : DataStore.admins) {
            if (a.getUsername().equals(username)
                    && a.getPassword().equals(password)) {
                return a;
            }
        }

        return null;
    }
}
