package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.Rol;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.RolRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de usuarios reforzadas en el servicio (fase 3), con repositorios simulados. */
class UsuarioServiceTest {

    private static final Long ROL_ADMIN_ID = 1L;
    private static final Long ROL_ADOPTANTE_ID = 2L;

    private UsuarioRepository usuarioRepo;
    private SolicitudRepository solicitudRepo;
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        usuarioRepo = mock(UsuarioRepository.class);
        solicitudRepo = mock(SolicitudRepository.class);
        servicio = new UsuarioService(usuarioRepo, mock(RolRepository.class), solicitudRepo, mock(PasswordEncoder.class));
        // Quien opera es admin@patitas.com
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin@patitas.com", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private static Rol rol(Long id, String nombre) {
        Rol r = new Rol(nombre);
        r.setId(id);
        return r;
    }

    private Usuario existente(Long id, String email, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre("Nombre Prueba");
        u.setRol(rol);
        when(usuarioRepo.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void unAdministradorNoPuedeEliminarseASiMismo() {
        existente(1L, "admin@patitas.com", rol(ROL_ADMIN_ID, "Administrador"));
        assertThrows(IllegalStateException.class, () -> servicio.eliminarUsuario(1L));
        verify(usuarioRepo, never()).deleteById(any(Long.class));
    }

    @Test
    void noSeEliminaAlUnicoAdministrador() {
        existente(3L, "otro@patitas.com", rol(ROL_ADMIN_ID, "Administrador"));
        when(usuarioRepo.countByRolNombreIgnoreCase("Administrador")).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> servicio.eliminarUsuario(3L));
        verify(usuarioRepo, never()).deleteById(any(Long.class));
    }

    @Test
    void eliminarAUnAdoptanteConservaSuHistorial() {
        existente(7L, "ana@gmail.com", rol(ROL_ADOPTANTE_ID, "Adoptante"));
        servicio.eliminarUsuario(7L);
        verify(solicitudRepo).desvincularUsuario(7L);
        verify(usuarioRepo).deleteById(7L);
    }

    @Test
    void eliminarUnUsuarioInexistenteDaNoEncontrado() {
        when(usuarioRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.eliminarUsuario(99L));
    }

    @Test
    void unAdministradorNoPuedeCambiarSuPropioRol() {
        existente(1L, "admin@patitas.com", rol(ROL_ADMIN_ID, "Administrador"));
        Usuario form = new Usuario();
        form.setId(1L);
        form.setRol(rol(ROL_ADOPTANTE_ID, "Adoptante"));
        assertThrows(IllegalStateException.class, () -> servicio.guardarUsuario(form));
        verify(usuarioRepo, never()).save(any(Usuario.class));
    }

    @Test
    void noSeQuitaElRolAlUnicoAdministrador() {
        existente(3L, "otro@patitas.com", rol(ROL_ADMIN_ID, "Administrador"));
        when(usuarioRepo.countByRolNombreIgnoreCase("Administrador")).thenReturn(1L);
        Usuario form = new Usuario();
        form.setId(3L);
        form.setRol(rol(ROL_ADOPTANTE_ID, "Adoptante"));
        assertThrows(IllegalStateException.class, () -> servicio.guardarUsuario(form));
        verify(usuarioRepo, never()).save(any(Usuario.class));
    }
}
