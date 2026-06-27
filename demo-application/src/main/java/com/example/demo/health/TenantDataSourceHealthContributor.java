package com.example.demo.health;

import com.example.multitenancy.properties.MultiTenancyProperties;
import org.springframework.boot.actuate.health.CompositeHealthContributor;
import org.springframework.boot.actuate.health.HealthContributor;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.NamedContributor;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Component("datasources")
public class TenantDataSourceHealthContributor implements CompositeHealthContributor {

    private final Map<String, HealthContributor> contributors = new HashMap<>();

    public TenantDataSourceHealthContributor(MultiTenancyProperties properties) {
        if (properties.getTenants() != null) {
            for (MultiTenancyProperties.TenantProperties tenant : properties.getTenants()) {
                contributors.put(tenant.getId(), new HealthIndicator() {
                    @Override
                    public Health health() {
                        try (Connection conn = java.sql.DriverManager.getConnection(tenant.getUrl(), tenant.getUsername(), tenant.getPassword())) {
                            if (conn.isValid(2)) {
                                return Health.up().build();
                            }
                            return Health.down().build();
                        } catch (SQLException e) {
                            return Health.down(e).build();
                        }
                    }
                });
            }
        }
    }

    @Override
    public HealthContributor getContributor(String name) {
        return contributors.get(name);
    }

    @Override
    public Iterator<NamedContributor<HealthContributor>> iterator() {
        return contributors.entrySet().stream()
                .map(entry -> NamedContributor.of(entry.getKey(), entry.getValue()))
                .iterator();
    }
}
