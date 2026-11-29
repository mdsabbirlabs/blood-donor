package com.blooddonner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // needed for the SOS auto-expand timer
public class BloodDonnerApplication {
    public static void main(String[] args) {
        SpringApplication.run(BloodDonnerApplication.class, args);
    }
}
