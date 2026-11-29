package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.Rol;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.RolRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Registro público (fase 2): siempre crea un Adoptante, con contraseña válida y guardada con hash. */
class RegistroPublicoTest {

    private UsuarioRepository usuarioRepo;
    private RolRepository rolRepo;
    private PasswordEncoder encoder;
    private UsuarioService servicio;
    private Rol adoptante;
    private Rol administrador;

    @BeforeEach
    void preparar() {
        usuarioRepo = mock(UsuarioRepository.class);
        rolRepo = mock(RolRepository.class);
        encoder = mock(PasswordEncoder.class);
        servicio = new UsuarioService(usuarioRepo, rolRepo, mock(SolicitudRepository.class), encoder);

        adoptante = new Rol("Adoptante");
        adoptante.setId(2L);
        administrador = new Rol("Administrador");
        administrador.setId(1L);
        when(rolRepo.findByNombreIgnoreCase("Adoptante")).thenReturn(Optional.of(adoptante));
        when(rolRepo.findById(2L)).thenReturn(Optional.of(adoptante));
        when(rolRepo.findById(1L)).thenReturn(Optional.of(administrador));
        when(encoder.encode(any(CharSequence.class))).thenReturn("HASH_SIMULADO");
    }

    private static Usuario formulario(String email, String password) {
        Usuario u = new Usuario();
        u.setNombre("Ana Prueba");
        u.setEmail(email);
        u.setPassword(password);
        return u;
    }

    @Test
    void elRegistroPublicoSiempreCreaUnAdoptanteAunqueElFormularioPidaAdministrador() {
        Usuario form = formulario("Ana@Correo.com", "Coquito@123");
        form.setRol(administrador); // intento de escalar privilegios

        servicio.registrarAdoptante(form);

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepo).save(guardado.capture());
        assertEquals("Adoptante", guardado.getValue().getRol().getNombre());
        assertEquals("ana@correo.com", guardado.getValue().getEmail());
    }

    @Test
    void laContrasenaSeGuardaConHashYNuncaEnClaro() {
        servicio.registrarAdoptante(formulario("luis@correo.com", "Coquito@123"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepo).save(guardado.capture());
        assertEquals("HASH_SIMULADO", guardado.getValue().getPassword());
        assertNotEquals("Coquito@123", guardado.getValue().getPassword());
    }

    @Test
    void unaContrasenaDebilNoCreaElUsuario() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarAdoptante(formulario("debil@correo.com", "123456")));
        verify(usuarioRepo, never()).save(any(Usuario.class));
    }

    @Test
    void uncorreoYaRegistradoSeRechaza() {
        Usuario existente = new Usuario();
        existente.setId(10L);
        existente.setEmail("repetido@correo.com");
        when(usuarioRepo.findByEmailIgnoreCase("repetido@correo.com")).thenReturn(Optional.of(existente));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarAdoptante(formulario("repetido@correo.com", "Coquito@123")));
        verify(usuarioRepo, never()).save(any(Usuario.class));
    }
}
