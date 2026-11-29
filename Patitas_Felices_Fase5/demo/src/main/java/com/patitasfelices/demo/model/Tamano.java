package com.patitasfelices.demo.model;

public enum Tamano {
    PEQUENO("Pequeño"), MEDIANO("Mediano"), GRANDE("Grande");

    private final String etiqueta;

    Tamano(String etiqueta) { this.etiqueta = etiqueta; }

    public String getEtiqueta() { return etiqueta; }

    @Override
    public String toString() { return etiqueta; }
}
