package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.model.Raza;
import com.patitasfelices.demo.service.RazaService;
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

@Controller
@RequestMapping("/admin/razas")
public class RazaController {

    private static final Logger log = LoggerFactory.getLogger(RazaController.class);

    private final RazaService razaService;

    public RazaController(RazaService razaService) {
        this.razaService = razaService;
    }

    private void cargarListado(Model model) {
        model.addAttribute("razas", razaService.listarTodas());
        model.addAttribute("activeMenu", "razas");
    }

    @GetMapping
    public String listar(Model model) {
        cargarListado(model);
        model.addAttribute("razaNueva", new Raza());
        return "admin-razas";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Raza raza = razaService.buscarPorId(id);
        if (raza == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la raza.");
            return "redirect:/admin/razas";
        }
        cargarListado(model);
        model.addAttribute("razaNueva", raza);
        model.addAttribute("abrirModal", true);
        return "admin-razas";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("razaNueva") Raza raza, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) {

        if (!result.hasFieldErrors("nombre") && razaService.nombreEnUso(raza.getNombre(), raza.getId())) {
            result.rejectValue("nombre", "nombre.duplicado", "Ya existe una raza con ese nombre");
        }
        if (result.hasErrors()) {
            cargarListado(model);
            model.addAttribute("abrirModal", true);
            return "admin-razas";
        }

        try {
            boolean esNueva = raza.getId() == null;
            razaService.guardar(raza);
            redirectAttributes.addFlashAttribute("exito",
                    esNueva ? "Raza registrada correctamente." : "Raza actualizada correctamente.");
        } catch (Exception e) {
            log.error("Error al guardar la raza", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar la raza.");
        }
        return "redirect:/admin/razas";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            razaService.eliminar(id);
            redirectAttributes.addFlashAttribute("exito", "Raza eliminada correctamente.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error al eliminar la raza", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar la raza.");
        }
        return "redirect:/admin/razas";
    }
}
