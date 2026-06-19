package com.project.warehouse.identity.domain;

import java.util.Arrays;
import java.util.List;

public enum PredefinedRole {
    ADMIN,
    WAREHOUSE_MANAGER,
    WAREHOUSE_SPECIALIST,
    WAREHOUSE_WORKER,
    CLIENT;

    public static List<String> names() {
        return Arrays.stream(values())
                .map(Enum::name)
                .toList();
    }
}