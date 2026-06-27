package com.example.demo;

import com.example.multitenancy.properties.MultiTenancyProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.Statement;

@Component
public class DatabaseInitializer implements ApplicationRunner {
    private final MultiTenancyProperties properties;

    public DatabaseInitializer(MultiTenancyProperties properties) {
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (properties.getTenants() != null) {
            for (MultiTenancyProperties.TenantProperties tenant : properties.getTenants()) {
                try (Connection conn = java.sql.DriverManager.getConnection(tenant.getUrl(), tenant.getUsername(), tenant.getPassword());
                     Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE TABLE IF NOT EXISTS users (id SERIAL PRIMARY KEY, name VARCHAR(255), email VARCHAR(255) UNIQUE)");
                } catch (Exception e) {
                    System.err.println("Failed to initialize database for tenant: " + tenant.getId() + " - " + e.getMessage());
                }
            }
        }
    }
}
