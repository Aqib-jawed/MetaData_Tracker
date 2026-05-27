package com.metatracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MetadataChangeTrackerApplication {

    /**
     * Starts the Metadata Change Tracker application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(MetadataChangeTrackerApplication.class, args);
    }
}
