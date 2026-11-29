package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.service.UsuarioService;
import com.patitasfelices.demo.validation.PoliticaPassword;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.NoSuchElementException;

@Controller
@RequestMapping("/admin/usuarios")
public class UsuarioController {

    private static final Logger log = LoggerFactory.getLogger(UsuarioController.class);

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    private void cargarListado(Model model) {
        model.addAttribute("administradores", usuarioService.obtenerPorRol("Administrador"));
        model.addAttribute("adoptantes", usuarioService.obtenerPorRol("Adoptante"));
        model.addAttribute("roles", usuarioService.obtenerRoles());
        model.addAttribute("activeMenu", "usuarios");
    }

    @GetMapping
    public String listar(Model model) {
        cargarListado(model);
        model.addAttribute("usuarioNuevo", new Usuario());
        return "admin-usuarios";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioService.buscarPorId(id);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario.");
            return "redirect:/admin/usuarios";
        }
        cargarListado(model);
        model.addAttribute("usuarioNuevo", usuario);
        model.addAttribute("abrirModal", true);
        return "admin-usuarios";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuarioNuevo") Usuario usuario, BindingResult result,
            HttpSession session, Model model, RedirectAttributes redirectAttributes) {

        boolean esNuevo = usuario.getId() == null;

        if (esNuevo && (usuario.getPassword() == null || usuario.getPassword().isBlank())) {
            result.rejectValue("password", "password.requerida", "La contraseña es obligatoria");
        }
        if (usuario.getPassword() != null && !usuario.getPassword().isBlank()
                && !result.hasFieldErrors("password") && PoliticaPassword.validar(usuario.getPassword()) != null) {
            result.rejectValue("password", "password.debil", PoliticaPassword.MENSAJE);
        }
        if (usuario.getRol() == null || usuario.getRol().getId() == null) {
            result.rejectValue("rol", "rol.requerido", "Debes seleccionar un rol");
        }
        if (!esNuevo && usuario.getId().equals(session.getAttribute("usuarioId"))
                && usuario.getRol() != null && usuario.getRol().getId() != null) {
            Usuario actual = usuarioService.buscarPorId(usuario.getId());
            if (actual != null && actual.getRol() != null && !actual.getRol().getId().equals(usuario.getRol().getId())) {
                result.rejectValue("rol", "rol.propio", "No puedes cambiar tu propio rol");
            }
        }
        if (usuarioService.emailEnUso(usuario.getEmail(), usuario.getId())) {
            result.rejectValue("email", "email.duplicado", "Este correo ya está registrado");
        }

        if (result.hasErrors()) {
            cargarListado(model);
            model.addAttribute("abrirModal", true);
            return "admin-usuarios";
        }

        try {
            usuarioService.guardarUsuario(usuario);
            redirectAttributes.addFlashAttribute("exito",
                    esNuevo ? "Usuario registrado correctamente." : "Usuario actualizado correctamente.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error al guardar el usuario", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar el usuario.");
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (id.equals(session.getAttribute("usuarioId"))) {
            redirectAttributes.addFlashAttribute("error", "No puedes eliminar tu propio usuario mientras estás conectado.");
            return "redirect:/admin/usuarios";
        }
        try {
            usuarioService.eliminarUsuario(id);
            redirectAttributes.addFlashAttribute("exito", "Usuario eliminado correctamente.");
        } catch (IllegalStateException | NoSuchElementException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error al eliminar el usuario", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar el usuario.");
        }
        return "redirect:/admin/usuarios";
    }
}
