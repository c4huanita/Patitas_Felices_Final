package com.patitasfelices.demo.validation;

public final class Validaciones {

    private Validaciones() {}

    public static final String EMAIL_REGEX = "^[a-zA-Z0-9._%+-]+@(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?\\.)+[cC][oO][mM]$";
    public static final String EMAIL_MENSAJE = "Ingresa un correo con dominio válido (ej. usuario@dominio.com)";

    public static final String SOLO_LETRAS = "^[\\p{L} ]+$";

    public static final String NOMBRE_RAZA = "^[\\p{L}]+(?:[ \\-][\\p{L}]+)*$";
}
