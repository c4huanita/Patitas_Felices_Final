package com.patitasfelices.demo.model;

public enum UnidadEdad {
    MESES("Meses", "mes", "meses"), ANIOS("Años", "año", "años");

    private final String etiqueta;
    private final String singular;
    private final String plural;

    UnidadEdad(String etiqueta, String singular, String plural) {
        this.etiqueta = etiqueta;
        this.singular = singular;
        this.plural = plural;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getSingular() { return singular; }
    public String getPlural() { return plural; }

    @Override
    public String toString() { return etiqueta; }
}
