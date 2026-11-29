package com.patitasfelices.demo.security;

import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.service.UsuarioService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UsuarioService usuarioService;

    public LoginSuccessHandler(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
        setDefaultTargetUrl("/");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        Usuario usuario = usuarioService.buscarPorEmail(authentication.getName());
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> Autoridades.ADMIN.equals(a.getAuthority()));

        HttpSession session = request.getSession();
        Object destino = session.getAttribute("destinoPostLogin");
        session.removeAttribute("destinoPostLogin");

        if (usuario != null) {
            session.setAttribute("usuario", usuario.getEmail());
            session.setAttribute("usuarioId", usuario.getId());
            session.setAttribute("rol", Autoridades.nombreRol(admin ? Autoridades.ADMIN : Autoridades.USER));
        }

        if (admin) {
            clearAuthenticationAttributes(request);
            response.sendRedirect(request.getContextPath() + "/admin");
            return;
        }
        if (destino instanceof String ruta && ruta.startsWith("/mascotas/")) {
            clearAuthenticationAttributes(request);
            response.sendRedirect(request.getContextPath() + ruta);
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
