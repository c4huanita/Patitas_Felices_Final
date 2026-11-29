package com.patitasfelices.demo.security;

public final class Autoridades {

    private Autoridades() {}

    public static final String ADMIN = "ROLE_ADMIN";
    public static final String USER = "ROLE_USER";

    public static String deRol(String nombreRol) {
        return ("Administrador".equalsIgnoreCase(nombreRol) || ADMIN.equals(nombreRol)) ? ADMIN : USER;
    }

    public static String nombreRol(String autoridad) {
        return ADMIN.equals(autoridad) ? "Administrador" : "Adoptante";
    }
}
