package com.patitasfelices.demo.validation;

public final class PoliticaPassword {

    private PoliticaPassword() {}

    public static final String REGEX = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,60}$";
    public static final String MENSAJE =
            "La contraseña debe tener de 8 a 60 caracteres e incluir una mayúscula, un número y un carácter especial";

    /** @return null si cumple la política; si no, el mensaje de error. */
    public static String validar(String password) {
        return (password != null && password.matches(REGEX)) ? null : MENSAJE;
    }
}
