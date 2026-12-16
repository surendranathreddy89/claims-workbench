package com.protectyou.claims;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ClaimsWorkbenchApplication {

    public static void main(String[] args) {
        // Run the JVM in UTC so timestamps are consistent between app, DB and API.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(ClaimsWorkbenchApplication.class, args);
    }
}
