package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.service.UsuarioService;
import com.patitasfelices.demo.validation.PoliticaPassword;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @InitBinder("usuarioRegistro")
    public void restringirCampos(WebDataBinder binder) {
        binder.setDisallowedFields("id", "rol*");
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String adoptar, @RequestParam(required = false) String error,
            HttpSession session, Model model) {
        if (adoptar == null && error == null) {
            session.removeAttribute("destinoPostLogin");
        }
        model.addAttribute("usuarioRegistro", new Usuario());
        return "login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        model.addAttribute("usuarioRegistro", new Usuario());
        model.addAttribute("abrirModalRegistro", true);
        return "login";
    }

    @PostMapping("/registro")
    public String registrarUsuarioPublico(@Valid @ModelAttribute("usuarioRegistro") Usuario usuario,
            BindingResult result, Model model) {

        if (usuario.getPassword() == null || usuario.getPassword().isBlank()) {
            result.rejectValue("password", "password.requerida", "La contraseña es obligatoria");
        } else if (!result.hasFieldErrors("password") && PoliticaPassword.validar(usuario.getPassword()) != null) {
            result.rejectValue("password", "password.debil", PoliticaPassword.MENSAJE);
        }
        if (usuarioService.emailEnUso(usuario.getEmail(), null)) {
            result.rejectValue("email", "email.duplicado", "Este correo ya está registrado");
        }
        if (result.hasErrors()) {
            model.addAttribute("abrirModalRegistro", true);
            return "login";
        }

        try {
            usuarioService.registrarAdoptante(usuario);
        } catch (IllegalArgumentException | IllegalStateException e) {
            result.reject("registro.invalido", e.getMessage());
            model.addAttribute("abrirModalRegistro", true);
            return "login";
        }
        return "redirect:/login?registrado";
    }
}
