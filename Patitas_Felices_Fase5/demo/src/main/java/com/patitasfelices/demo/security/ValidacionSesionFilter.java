package com.patitasfelices.demo.security;

import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.service.UsuarioService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Objects;

public class ValidacionSesionFilter extends OncePerRequestFilter {
    private final UsuarioService usuarios;
    public ValidacionSesionFilter(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest req,
            HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.isAuthenticated()
                && !(a instanceof AnonymousAuthenticationToken)) {
            HttpSession s = req.getSession(false);
            Usuario u = usuarios.buscarPorEmail(a.getName());
            String rol = u == null || u.getRol() == null ? null : u.getRol().getNombre();
            boolean valido = u != null && s != null
                && Objects.equals(s.getAttribute("usuarioId"), u.getId())
                && ("Administrador".equalsIgnoreCase(rol) || "Adoptante".equalsIgnoreCase(rol))
                && a.getAuthorities().stream().anyMatch(x ->
                    x.getAuthority().equals(Autoridades.deRol(rol)));
            if (!valido) {
                SecurityContextHolder.clearContext();
                if (s != null) s.invalidate();
                res.sendRedirect(req.getContextPath() + "/login?logout");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
