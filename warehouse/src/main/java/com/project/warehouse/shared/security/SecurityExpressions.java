package com.project.warehouse.shared.security;

public final class SecurityExpressions {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String MANAGER = "hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')";
    public static final String SPECIALIST = "hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST')";
    public static final String OPERATOR = "hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST', 'WAREHOUSE_WORKER')";
    public static final String AUTHENTICATED = "hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST', 'WAREHOUSE_WORKER', 'CLIENT')";
    public static final String CLIENT = "hasRole('CLIENT')";

    private SecurityExpressions() {
    }
}