package com.fleetsphere.roles;

import com.fleetsphere.users.Role;

import java.util.List;

public final class Roles {

    private Roles() {
    }

    public static final List<Role> ADMINISTRATORS = List.of(Role.SUPER_ADMIN, Role.FLEET_MANAGER);
    public static final List<Role> OPERATIONS = List.of(Role.SUPER_ADMIN, Role.FLEET_MANAGER, Role.OPERATIONS_MANAGER);
    public static final List<Role> MAINTENANCE = List.of(Role.SUPER_ADMIN, Role.FLEET_MANAGER, Role.MAINTENANCE_ENGINEER);
    public static final List<Role> FINANCE = List.of(Role.SUPER_ADMIN, Role.FLEET_MANAGER, Role.FINANCE_OFFICER);
}
