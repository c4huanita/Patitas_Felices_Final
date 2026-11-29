package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.model.EstadoLectura;
import com.patitasfelices.demo.service.ContactoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/mensajes")
public class MensajeContactoController {

    private static final Logger log = LoggerFactory.getLogger(MensajeContactoController.class);

    private final ContactoService contactoService;

    public MensajeContactoController(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    private static String filtroSeguro(String filtro) {
        return ("nuevos".equals(filtro) || "leidos".equals(filtro)) ? filtro : "todos";
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "todos") String filtro, Model model) {
        String f = filtroSeguro(filtro);
        model.addAttribute("mensajes", contactoService.listar(f));
        model.addAttribute("filtro", f);
        model.addAttribute("totalMensajes", contactoService.contar());
        model.addAttribute("activeMenu", "mensajes");
        return "admin-mensajes";
    }

    @PostMapping("/{id}/leido")
    public String marcarLeido(@PathVariable Long id, @RequestParam(defaultValue = "todos") String filtro,
            RedirectAttributes redirectAttributes) {
        return cambiar(id, EstadoLectura.LEIDO, filtro, "Mensaje marcado como leído.", redirectAttributes);
    }

    @PostMapping("/{id}/no-leido")
    public String marcarNoLeido(@PathVariable Long id, @RequestParam(defaultValue = "todos") String filtro,
            RedirectAttributes redirectAttributes) {
        return cambiar(id, EstadoLectura.NO_LEIDO, filtro, "Mensaje marcado como nuevo.", redirectAttributes);
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, @RequestParam(defaultValue = "todos") String filtro,
            RedirectAttributes redirectAttributes) {
        try {
            contactoService.eliminar(id);
            redirectAttributes.addFlashAttribute("exito", "Mensaje eliminado correctamente.");
        } catch (Exception e) {
            log.error("Error al eliminar el mensaje", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar el mensaje.");
        }
        return "redirect:/admin/mensajes?filtro=" + filtroSeguro(filtro);
    }

    private String cambiar(Long id, EstadoLectura estado, String filtro, String exito,
            RedirectAttributes redirectAttributes) {
        try {
            contactoService.cambiarEstado(id, estado);
            redirectAttributes.addFlashAttribute("exito", exito);
        } catch (Exception e) {
            log.error("Error al cambiar el estado del mensaje", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar el mensaje.");
        }
        return "redirect:/admin/mensajes?filtro=" + filtroSeguro(filtro);
    }
}
