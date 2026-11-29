package com.patitasfelices.demo.model;

public enum EstadoSolicitud {
    PENDIENTE("Pendiente", "bg-warning text-dark"),
    EN_REVISION("En revisión", "bg-info text-dark"),
    APROBADA("Aprobada", "bg-success"),
    RECHAZADA("Rechazada", "bg-danger");

    private final String etiqueta;
    private final String claseBadge;

    EstadoSolicitud(String etiqueta, String claseBadge) {
        this.etiqueta = etiqueta;
        this.claseBadge = claseBadge;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getClaseBadge() { return claseBadge; }

    public boolean isActiva() { return this == PENDIENTE || this == EN_REVISION; }

    @Override
    public String toString() { return etiqueta; }

    public static EstadoSolicitud desdeTexto(String texto) {
        if (texto != null) {
            for (EstadoSolicitud e : values()) {
                if (e.name().equalsIgnoreCase(texto.trim()) || e.etiqueta.equalsIgnoreCase(texto.trim())) {
                    return e;
                }
            }
        }
        throw new IllegalArgumentException("Estado no válido.");
    }
}
