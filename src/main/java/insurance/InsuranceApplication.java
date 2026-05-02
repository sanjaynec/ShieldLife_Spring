package insurance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import insurance.datastore.DataStore;

@SpringBootApplication
public class InsuranceApplication {

    public static void main(String[] args) {
        // Load existing flat file and SQLite data into memory before starting Spring
        DataStore.loadData();
        
        // Add shutdown hook to save data back
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DataStore.saveData();
        }));

        SpringApplication.run(InsuranceApplication.class, args);
    }
}
