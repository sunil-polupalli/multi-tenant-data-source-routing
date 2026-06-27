package com.example.multitenancy.autoconfigure;

import com.example.multitenancy.TenantAwareRoutingDataSource;
import com.example.multitenancy.TenantInterceptor;
import com.example.multitenancy.properties.MultiTenancyProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(MultiTenancyProperties.class)
@ConditionalOnProperty(prefix = "multitenancy", name = "enabled", havingValue = "true")
public class MultiTenancyAutoConfiguration implements WebMvcConfigurer {

    private final MultiTenancyProperties properties;

    public MultiTenancyAutoConfiguration(MultiTenancyProperties properties) {
        this.properties = properties;
    }

    @Bean
    public DataSource dataSource() {
        Map<Object, Object> targetDataSources = new HashMap<>();
        
        for (MultiTenancyProperties.TenantProperties tenant : properties.getTenants()) {
            DataSource dataSource = DataSourceBuilder.create()
                    .url(tenant.getUrl())
                    .username(tenant.getUsername())
                    .password(tenant.getPassword())
                    .driverClassName(tenant.getDriverClassName() != null ? tenant.getDriverClassName() : "org.postgresql.Driver")
                    .build();
            targetDataSources.put(tenant.getId(), dataSource);
        }

        TenantAwareRoutingDataSource routingDataSource = new TenantAwareRoutingDataSource();
        routingDataSource.setTargetDataSources(targetDataSources);
        
        if (properties.getTenants() != null && !properties.getTenants().isEmpty()) {
            routingDataSource.setDefaultTargetDataSource(targetDataSources.values().iterator().next());
        }
        
        routingDataSource.afterPropertiesSet();
        
        return routingDataSource;
    }

    @Bean
    public TenantInterceptor tenantInterceptor() {
        return new TenantInterceptor(properties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tenantInterceptor());
    }
}
