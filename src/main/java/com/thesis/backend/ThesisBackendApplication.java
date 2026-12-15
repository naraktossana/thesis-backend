package com.thesis.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ThesisBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThesisBackendApplication.class, args);
    }
}
