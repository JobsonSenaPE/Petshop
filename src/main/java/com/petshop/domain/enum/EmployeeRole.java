package com.petshop.domain.enums;

public enum EmployeeRole {
    ADMIN("Administrador"),
    EMPLOYEE("Funcionário");

    private final String label;

    EmployeeRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
