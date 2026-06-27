package com.example.multitenancy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import com.example.multitenancy.properties.MultiTenancyProperties;

import java.util.List;
import java.util.stream.Collectors;

public class TenantInterceptor implements HandlerInterceptor {
    private static final String TENANT_HEADER = "X-Tenant-ID";
    private final List<String> validTenants;

    public TenantInterceptor(MultiTenancyProperties properties) {
        if (properties.getTenants() != null) {
            this.validTenants = properties.getTenants().stream()
                    .map(MultiTenancyProperties.TenantProperties::getId)
                    .collect(Collectors.toList());
        } else {
            this.validTenants = List.of();
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String tenantId = request.getHeader(TENANT_HEADER);
        if (tenantId == null || tenantId.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Bad Request\", \"message\": \"X-Tenant-ID header is missing\"}");
            return false;
        }

        if (!validTenants.contains(tenantId)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.setContentType("application/json");
            response.getWriter().write(String.format("{\"error\": \"Not Found\", \"message\": \"Tenant not found: %s\"}", tenantId));
            return false;
        }

        TenantContext.setCurrentTenant(tenantId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }
}
