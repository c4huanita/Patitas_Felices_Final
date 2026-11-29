package com.patitasfelices.demo.service;

import com.patitasfelices.demo.dto.ContactoForm;
import com.patitasfelices.demo.model.EstadoLectura;
import com.patitasfelices.demo.model.MensajeContacto;
import com.patitasfelices.demo.repository.MensajeContactoRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ContactoService {

    private final MensajeContactoRepository mensajeRepository;

    public ContactoService(MensajeContactoRepository mensajeRepository) {
        this.mensajeRepository = mensajeRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<MensajeContacto> listar(String filtro) {
        if ("nuevos".equals(filtro)) {
            return mensajeRepository.findByEstadoLecturaOrderByFechaEnvioDesc(EstadoLectura.NO_LEIDO);
        }
        if ("leidos".equals(filtro)) {
            return mensajeRepository.findByEstadoLecturaOrderByFechaEnvioDesc(EstadoLectura.LEIDO);
        }
        return mensajeRepository.findAllByOrderByFechaEnvioDesc();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long contar() {
        return mensajeRepository.count();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long contarNoLeidos() {
        return mensajeRepository.countByEstadoLectura(EstadoLectura.NO_LEIDO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void cambiarEstado(Long id, EstadoLectura estado) {
        MensajeContacto mensaje = mensajeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El mensaje no existe."));
        mensaje.setEstadoLectura(estado);
        mensajeRepository.save(mensaje);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void eliminar(Long id) {
        mensajeRepository.deleteById(id);
    }

    @Transactional
    public MensajeContacto registrar(ContactoForm form) {
        MensajeContacto mensaje = new MensajeContacto();
        mensaje.setNombreCompleto(form.getNombre());
        mensaje.setEmail(form.getEmail() == null ? null : form.getEmail().trim().toLowerCase());
        mensaje.setMensaje(form.getMensaje());
        mensaje.setFechaEnvio(LocalDateTime.now());
        mensaje.setEstadoLectura(EstadoLectura.NO_LEIDO);
        return mensajeRepository.save(mensaje);
    }
}
