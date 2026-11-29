package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.Rol;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.RolRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class UsuarioService {

    private static final String ROL_ADMIN = "Administrador";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final SolicitudRepository solicitudRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
            SolicitudRepository solicitudRepository, PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.solicitudRepository = solicitudRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Rol> obtenerRoles() {
        return rolRepository.findAll();
    }

    public Rol obtenerRolPorNombre(String nombre) {
        return rolRepository.findByNombreIgnoreCase(nombre).orElse(null);
    }

    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long contar() {
        return usuarioRepository.count();
    }

    public boolean emailEnUso(String email, Long idExcluir) {
        if (email == null) {
            return false;
        }
        return usuarioRepository.findByEmailIgnoreCase(email)
                .filter(u -> idExcluir == null || !u.getId().equals(idExcluir))
                .isPresent();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void guardarUsuario(Usuario form) {
        if (form.getId() != null) {
            Usuario actual = usuarioRepository.findById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
            Long nuevoRolId = form.getRol() == null ? null : form.getRol().getId();
            boolean cambiaRol = nuevoRolId != null && actual.getRol() != null
                    && !nuevoRolId.equals(actual.getRol().getId());
            if (cambiaRol) {
                if (esUsuarioAutenticado(actual)) {
                    throw new IllegalStateException("No puedes cambiar tu propio rol.");
                }
                if (esAdministrador(actual) && usuarioRepository.countByRolNombreIgnoreCase(ROL_ADMIN) <= 1) {
                    throw new IllegalStateException("No se puede quitar el rol al único administrador.");
                }
            }
        }
        persistirUsuario(form);
    }

    @Transactional
    public void registrarAdoptante(Usuario form) {
        Usuario nuevo = new Usuario();
        nuevo.setNombre(form.getNombre());
        nuevo.setEmail(form.getEmail());
        nuevo.setTelefono(form.getTelefono());
        nuevo.setPassword(form.getPassword());
        if (com.patitasfelices.demo.validation.PoliticaPassword
                .validar(nuevo.getPassword()) != null) {
            throw new IllegalArgumentException("Contraseña inválida.");
        }
        nuevo.setRol(rolRepository.findByNombreIgnoreCase("Adoptante")
            .orElseThrow(() -> new IllegalStateException("Falta el rol Adoptante")));
        persistirUsuario(nuevo);
    }

    private void persistirUsuario(Usuario form) {
        String email = form.getEmail() == null ? null : form.getEmail().trim().toLowerCase();
        if (emailEnUso(email, form.getId())) {
            throw new IllegalArgumentException("Este correo ya está registrado.");
        }

        Usuario usuario = new Usuario();
        if (form.getId() != null) {
            usuario = usuarioRepository.findById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
        }

        usuario.setNombre(form.getNombre());
        usuario.setTelefono(form.getTelefono());
        usuario.setEmail(email);
        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(form.getPassword()));
        }
        if (form.getRol() != null && form.getRol().getId() != null) {
            usuario.setRol(rolRepository.findById(form.getRol().getId())
                    .orElseThrow(() -> new IllegalArgumentException("El rol seleccionado no existe.")));
        }
        usuarioRepository.save(usuario);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void eliminarUsuario(Long id) {
        Usuario objetivo = usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("El usuario no existe."));
        if (esUsuarioAutenticado(objetivo)) {
            throw new IllegalStateException("No puedes eliminar tu propio usuario mientras estás conectado.");
        }
        if (esAdministrador(objetivo) && usuarioRepository.countByRolNombreIgnoreCase(ROL_ADMIN) <= 1) {
            throw new IllegalStateException("No se puede eliminar al único administrador.");
        }
        solicitudRepository.desvincularUsuario(id);
        usuarioRepository.deleteById(id);
    }

    private boolean esUsuarioAutenticado(Usuario objetivo) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && objetivo.getEmail() != null && objetivo.getEmail().equalsIgnoreCase(auth.getName());
    }

    private boolean esAdministrador(Usuario u) {
        return u.getRol() != null && ROL_ADMIN.equalsIgnoreCase(u.getRol().getNombre());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Usuario> obtenerPorRol(String nombreRol) {
        return usuarioRepository.findAll().stream()
                .filter(u -> u.getRol() != null && nombreRol.equalsIgnoreCase(u.getRol().getNombre()))
                .toList();
    }

    public Usuario buscarPorEmail(String email) {
        if (email == null) {
            return null;
        }
        return usuarioRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
    }
}
