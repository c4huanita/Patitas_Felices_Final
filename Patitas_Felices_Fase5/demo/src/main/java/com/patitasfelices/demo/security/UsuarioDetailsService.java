package com.patitasfelices.demo.security;

import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByEmailIgnoreCase(email == null ? "" : email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        String rol = u.getRol() == null ? null : u.getRol().getNombre();
        if (!("Administrador".equalsIgnoreCase(rol)
                || "Adoptante".equalsIgnoreCase(rol))) {
            throw new UsernameNotFoundException("Rol no válido");
        }
        return User.withUsername(u.getEmail())
                .password(u.getPassword()) 
                .authorities(Autoridades.deRol(rol))
                .build();
    }
}
