package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.EstadoSolicitud;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.MascotaRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reglas del ciclo de adopción (fase 3) probadas con repositorios simulados: no requieren MySQL ni Spring.
 * Los @PreAuthorize no se evalúan aquí (no hay proxy); se prueban en la verificación manual con Postman.
 */
class SolicitudServiceTest {

    private SolicitudRepository solicitudRepo;
    private MascotaRepository mascotaRepo;
    private UsuarioRepository usuarioRepo;
    private SolicitudService servicio;

    @BeforeEach
    void preparar() {
        solicitudRepo = mock(SolicitudRepository.class);
        mascotaRepo = mock(MascotaRepository.class);
        usuarioRepo = mock(UsuarioRepository.class);
        servicio = new SolicitudService(solicitudRepo, mascotaRepo, usuarioRepo);
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private static Mascota mascota(Long id, EstadoMascota estado) {
        Mascota m = new Mascota();
        m.setId(id);
        m.setEstado(estado);
        return m;
    }

    private static SolicitudAdopcion solicitud(Long id, Mascota m, EstadoSolicitud estado) {
        SolicitudAdopcion s = new SolicitudAdopcion();
        s.setId(id);
        s.setMascota(m);
        s.setEstado(estado);
        return s;
    }

    /** Simula que existen la solicitud y su mascota (el servicio bloquea primero la mascota). */
    private void existe(SolicitudAdopcion s) {
        Long mascotaId = s.getMascota().getId();
        when(solicitudRepo.buscarMascotaId(s.getId())).thenReturn(Optional.of(mascotaId));
        when(mascotaRepo.buscarParaActualizar(mascotaId)).thenReturn(Optional.of(s.getMascota()));
        when(solicitudRepo.findById(s.getId())).thenReturn(Optional.of(s));
    }

    private static void autenticarComo(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    // ---------- aprobar / rechazar ----------

    @Test
    void aprobarConfirmaLaAdopcionYRechazaLasDemasActivas() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        SolicitudAdopcion elegida = solicitud(10L, m, EstadoSolicitud.PENDIENTE);
        SolicitudAdopcion otra = solicitud(11L, m, EstadoSolicitud.EN_REVISION);
        existe(elegida);
        when(solicitudRepo.findByMascotaIdAndEstadoIn(eq(1L), anyCollection())).thenReturn(List.of(elegida, otra));

        EstadoSolicitud resultado = servicio.actualizarEstado(10L, "APROBADA");

        assertEquals(EstadoSolicitud.APROBADA, resultado);
        assertEquals(EstadoSolicitud.APROBADA, elegida.getEstado());
        assertEquals(EstadoSolicitud.RECHAZADA, otra.getEstado());
        assertEquals(EstadoMascota.ADOPTADA, m.getEstado());
    }

    @Test
    void aprobarDosVecesLaMismaSolicitudEsIdempotente() {
        Mascota m = mascota(1L, EstadoMascota.ADOPTADA);
        SolicitudAdopcion aprobada = solicitud(10L, m, EstadoSolicitud.APROBADA);
        existe(aprobada);

        assertEquals(EstadoSolicitud.APROBADA, servicio.actualizarEstado(10L, "APROBADA"));
        assertEquals(EstadoMascota.ADOPTADA, m.getEstado());
    }

    @Test
    void unaSolicitudFinalNoSeReabreNiSeCambia() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        SolicitudAdopcion rechazada = solicitud(10L, m, EstadoSolicitud.RECHAZADA);
        existe(rechazada);

        assertThrows(IllegalStateException.class, () -> servicio.actualizarEstado(10L, "APROBADA"));
        assertThrows(IllegalStateException.class, () -> servicio.actualizarEstado(10L, "PENDIENTE"));
        assertEquals(EstadoMascota.DISPONIBLE, m.getEstado());
    }

    @Test
    void noSeApruebaOtraSolicitudDeUnaMascotaYaAdoptada() {
        Mascota m = mascota(1L, EstadoMascota.ADOPTADA);
        SolicitudAdopcion activa = solicitud(11L, m, EstadoSolicitud.PENDIENTE);
        existe(activa);

        assertThrows(IllegalStateException.class, () -> servicio.actualizarEstado(11L, "APROBADA"));
        assertEquals(EstadoSolicitud.PENDIENTE, activa.getEstado());
    }

    @Test
    void desdeEnRevisionNoSeRetrocedeAPendiente() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        SolicitudAdopcion enRevision = solicitud(10L, m, EstadoSolicitud.EN_REVISION);
        existe(enRevision);

        assertThrows(IllegalStateException.class, () -> servicio.actualizarEstado(10L, "PENDIENTE"));
        assertEquals(EstadoSolicitud.EN_REVISION, enRevision.getEstado());
    }

    @Test
    void rechazarUnaSolicitudNoCambiaLaMascota() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        SolicitudAdopcion s = solicitud(10L, m, EstadoSolicitud.PENDIENTE);
        existe(s);

        servicio.actualizarEstado(10L, "RECHAZADA");

        assertEquals(EstadoSolicitud.RECHAZADA, s.getEstado());
        assertEquals(EstadoMascota.DISPONIBLE, m.getEstado());
    }

    @Test
    void solicitudInexistenteDaNoEncontrado() {
        when(solicitudRepo.buscarMascotaId(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.actualizarEstado(99L, "APROBADA"));
    }

    @Test
    void estadoDesconocidoSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizarEstado(10L, "XX"));
    }

    // ---------- eliminar ----------

    @Test
    void soloSeEliminaUnaSolicitudActiva() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        SolicitudAdopcion activa = solicitud(10L, m, EstadoSolicitud.PENDIENTE);
        existe(activa);
        servicio.eliminarSolicitud(10L);
        verify(solicitudRepo).delete(activa);
    }

    @Test
    void unaSolicitudFinalizadaNoSeElimina() {
        Mascota m = mascota(1L, EstadoMascota.ADOPTADA);
        SolicitudAdopcion aprobada = solicitud(10L, m, EstadoSolicitud.APROBADA);
        existe(aprobada);
        assertThrows(IllegalStateException.class, () -> servicio.eliminarSolicitud(10L));
        verify(solicitudRepo, never()).delete(any(SolicitudAdopcion.class));
    }

    // ---------- crear ----------

    private Usuario usuario(Long id, String email) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        when(usuarioRepo.findByEmailIgnoreCase(email)).thenReturn(Optional.of(u));
        return u;
    }

    private static SolicitudAdopcion formulario() {
        SolicitudAdopcion f = new SolicitudAdopcion();
        f.setDni("12345678");
        f.setNombreCompleto("Ana Lopez");
        f.setTelefono("999888777");
        f.setMotivo("Tengo casa con jardin y tiempo.");
        return f;
    }

    @Test
    void noSeCreaSolicitudParaUnaMascotaAdoptada() {
        Mascota m = mascota(1L, EstadoMascota.ADOPTADA);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));
        autenticarComo("ana@gmail.com");
        usuario(5L, "ana@gmail.com");

        assertThrows(IllegalStateException.class, () -> servicio.guardarSolicitud(formulario(), 1L, 5L));
        verify(solicitudRepo, never()).save(any(SolicitudAdopcion.class));
    }

    @Test
    void elUsuarioDeLaSolicitudDebeSerElAutenticado() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));
        autenticarComo("ana@gmail.com");
        usuario(5L, "ana@gmail.com");

        assertThrows(AccessDeniedException.class, () -> servicio.guardarSolicitud(formulario(), 1L, 6L));
        assertThrows(AccessDeniedException.class, () -> servicio.guardarSolicitud(formulario(), 1L, null));
        verify(solicitudRepo, never()).save(any(SolicitudAdopcion.class));
    }

    @Test
    void sinAutenticacionNoSeCreaLaSolicitud() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));

        assertThrows(AccessDeniedException.class, () -> servicio.guardarSolicitud(formulario(), 1L, 5L));
    }

    @Test
    void solicitudValidaQuedaPendienteYAsociadaAlUsuarioAutenticado() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));
        autenticarComo("ana@gmail.com");
        Usuario ana = usuario(5L, "ana@gmail.com");
        when(solicitudRepo.save(any(SolicitudAdopcion.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudAdopcion guardada = servicio.guardarSolicitud(formulario(), 1L, 5L);

        assertEquals(EstadoSolicitud.PENDIENTE, guardada.getEstado());
        assertSame(ana, guardada.getUsuario());
        assertSame(m, guardada.getMascota());
        assertEquals(EstadoMascota.DISPONIBLE, m.getEstado(), "crear una solicitud no adopta la mascota");
    }

    @Test
    void noSeDuplicaUnaSolicitudActivaDelMismoUsuario() {
        Mascota m = mascota(1L, EstadoMascota.DISPONIBLE);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));
        autenticarComo("ana@gmail.com");
        usuario(5L, "ana@gmail.com");
        when(solicitudRepo.existsByUsuarioIdAndMascotaIdAndEstadoIn(eq(5L), eq(1L), anyCollection())).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> servicio.guardarSolicitud(formulario(), 1L, 5L));
        verify(solicitudRepo, never()).save(any(SolicitudAdopcion.class));
    }
}
