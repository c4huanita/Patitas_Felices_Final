package com.patitasfelices.demo.dto;

import com.patitasfelices.demo.model.EstadoSolicitud;

import java.time.LocalDate;

public record SolicitudListadoDTO(
        Long id, String nombreCompleto, String telefono, String motivo,
        EstadoSolicitud estado, LocalDate fechaSolicitud, Long mascotaId,
        String nombreMascota, String categoriaMascota, String emailUsuario) {
    public Long getId() { return id; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getTelefono() { return telefono; }
    public String getMotivo() { return motivo; }
    public EstadoSolicitud getEstado() { return estado; }
    public LocalDate getFechaSolicitud() { return fechaSolicitud; }
    public Long getMascotaId() { return mascotaId; }
    public String getNombreMascota() { return nombreMascota; }
    public String getCategoriaMascota() { return categoriaMascota; }
    public String getEmailUsuario() { return emailUsuario; }
}

