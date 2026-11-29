package com.patitasfelices.demo.service;

import com.patitasfelices.demo.dto.SolicitudListadoDTO;
import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.EstadoSolicitud;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.MascotaRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class SolicitudService {

    private final SolicitudRepository solicitudRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    public SolicitudService(SolicitudRepository solicitudRepository, MascotaRepository mascotaRepository,
            UsuarioRepository usuarioRepository) {
        this.solicitudRepository = solicitudRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<SolicitudAdopcion> obtenerTodas() {
        return solicitudRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<SolicitudAdopcion> obtenerRecientes() {
        return solicitudRepository.findTop5ByOrderByIdDesc();
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN') and " +
                  "#p0.equalsIgnoreCase(authentication.name)")
    public List<SolicitudAdopcion> listarPorEmail(String email) {
        return solicitudRepository.findByUsuarioEmailIgnoreCaseOrderByIdDesc(email);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long contar() {
        return solicitudRepository.count();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long contarPorEstado(EstadoSolicitud estado) {
        return solicitudRepository.countByEstado(estado);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<SolicitudListadoDTO> listarFiltradasConDTO(Long categoriaId, Long mascotaId) {
        return solicitudRepository.listarFiltradasConDTO(categoriaId, mascotaId);
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SolicitudAdopcion guardarSolicitud(SolicitudAdopcion form, Long mascotaId, Long usuarioId) {
        Mascota mascota = mascotaRepository.buscarParaActualizar(mascotaId)
                .orElseThrow(() -> new IllegalArgumentException("La mascota seleccionada no existe."));
        if (mascota.getEstado() != EstadoMascota.DISPONIBLE) {
            throw new IllegalStateException("La mascota ya fue adoptada.");
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new AccessDeniedException("Debes iniciar sesión para solicitar una adopción");
        }
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario inexistente"));
        if (usuarioId == null || !usuario.getId().equals(usuarioId)) {
            throw new AccessDeniedException("La solicitud debe pertenecer al usuario autenticado");
        }

        if (solicitudRepository.existsByUsuarioIdAndMascotaIdAndEstadoIn(
                usuarioId, mascotaId, List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_REVISION))) {
            throw new IllegalStateException("Ya tienes una solicitud activa para esta mascota. Espera la respuesta del refugio.");
        }

        SolicitudAdopcion solicitud = new SolicitudAdopcion();
        solicitud.setDni(form.getDni());
        solicitud.setNombreCompleto(form.getNombreCompleto());
        solicitud.setTelefono(form.getTelefono());
        solicitud.setMotivo(form.getMotivo());
        solicitud.setMascota(mascota);
        solicitud.setUsuario(usuario);
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setFechaSolicitud(LocalDate.now());
        SolicitudAdopcion guardada = solicitudRepository.save(solicitud);

        if ((usuario.getTelefono() == null || usuario.getTelefono().isBlank()) && form.getTelefono() != null) {
            usuarioRepository.actualizarTelefono(usuario.getId(), form.getTelefono());
        }
        return guardada;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EstadoSolicitud actualizarEstado(Long id, String estado) {
        EstadoSolicitud nuevo = EstadoSolicitud.desdeTexto(estado);
        Long mascotaId = solicitudRepository.buscarMascotaId(id)
                .orElseThrow(() -> new NoSuchElementException("La solicitud no existe."));
        Mascota m = mascotaRepository.buscarParaActualizar(mascotaId)
                .orElseThrow(() -> new IllegalStateException("La mascota de la solicitud no existe."));
        SolicitudAdopcion s = solicitudRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("La solicitud no existe."));
        EstadoSolicitud actual = s.getEstado() == null ? EstadoSolicitud.PENDIENTE : s.getEstado();

        if (actual == nuevo) {
            return nuevo;
        }
        if (!actual.isActiva() || m.getEstado() == EstadoMascota.ADOPTADA) {
            throw new IllegalStateException("La adopción ya tiene una decisión final.");
        }
        if (actual == EstadoSolicitud.EN_REVISION && nuevo == EstadoSolicitud.PENDIENTE) {
            throw new IllegalStateException("No se puede retroceder a pendiente.");
        }

        s.setEstado(nuevo);
        if (nuevo == EstadoSolicitud.APROBADA) {
            m.setEstado(EstadoMascota.ADOPTADA);
            solicitudRepository.findByMascotaIdAndEstadoIn(mascotaId,
                            List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_REVISION))
                    .stream()
                    .filter(otra -> !otra.getId().equals(id))
                    .forEach(otra -> otra.setEstado(EstadoSolicitud.RECHAZADA));
        }
        return nuevo;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminarSolicitud(Long id) {
        Long mascotaId = solicitudRepository.buscarMascotaId(id)
                .orElseThrow(() -> new NoSuchElementException("La solicitud no existe."));
        mascotaRepository.buscarParaActualizar(mascotaId)
                .orElseThrow(() -> new IllegalStateException("La mascota de la solicitud no existe."));
        SolicitudAdopcion s = solicitudRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("La solicitud no existe."));
        if (s.getEstado() != null && !s.getEstado().isActiva()) {
            throw new IllegalStateException("No se elimina una solicitud finalizada.");
        }
        solicitudRepository.delete(s);
    }
}
