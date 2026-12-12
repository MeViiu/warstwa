package pl.warstwa.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WarstwaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(WarstwaApiApplication.class, args);
    }
}
