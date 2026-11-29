package com.patitasfelices.demo.model;

public enum EstadoMascota {
    DISPONIBLE("Disponible", "bg-success"),
    ADOPTADA("Adoptada", "bg-secondary");

    private final String etiqueta;
    private final String claseBadge;

    EstadoMascota(String etiqueta, String claseBadge) {
        this.etiqueta = etiqueta;
        this.claseBadge = claseBadge;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getClaseBadge() { return claseBadge; }

    /** Texto legible para las vistas (en JSON/API se usa name()). */
    @Override
    public String toString() { return etiqueta; }
}
