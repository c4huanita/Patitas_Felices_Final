package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.dto.ContactoForm;
import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import com.patitasfelices.demo.service.CategoriaService;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.service.ContactoService;
import com.patitasfelices.demo.service.UsuarioService;
import com.patitasfelices.demo.service.MascotaService;
import com.patitasfelices.demo.service.SolicitudService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class HomeController {

    private static final Logger log = LoggerFactory.getLogger(HomeController.class);

    private final MascotaService mascotaService;
    private final SolicitudService solicitudService;
    private final CategoriaService categoriaService;
    private final ContactoService contactoService;
    private final UsuarioService usuarioService;

    public HomeController(MascotaService mascotaService,
            SolicitudService solicitudService,
            CategoriaService categoriaService,
            ContactoService contactoService, UsuarioService usuarioService) {
        this.contactoService = contactoService;
        this.usuarioService = usuarioService;
        this.mascotaService = mascotaService;
        this.solicitudService = solicitudService;
        this.categoriaService = categoriaService;
    }

    @InitBinder("solicitudAdopcion")
    public void restringirCampos(WebDataBinder binder) {
        binder.setDisallowedFields("id", "estado", "mascota*", "usuario*", "fechaSolicitud");
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("destacadas", mascotaService.obtenerDestacadas());
        model.addAttribute("totalMascotas", mascotaService.contarDisponibles());
        return "index";
    }

    @GetMapping("/mascotas")
    public String listarMascotasPublicas(@RequestParam(required = false) Long categoriaId,
                                         @RequestParam(required = false) Long mascotaId,
                                         Model model) {
        Long mascotaFiltro = mascotaService.validarMascotaEnCategoria(categoriaId, mascotaId);
        model.addAttribute("categorias", categoriaService.obtenerTodas());
        model.addAttribute("mascotasDelSelect", mascotaService.obtenerPorCategoria(categoriaId));
        model.addAttribute("mascotas", mascotaService.filtrarEnCascada(categoriaId, mascotaFiltro));
        model.addAttribute("categoriaSeleccionada", categoriaId);
        model.addAttribute("mascotaSeleccionada", mascotaFiltro);
        return "mascotas";
    }

    @GetMapping("/mascotas/{id}")
    public String detalleMascota(@PathVariable Long id,
                                 @RequestParam(defaultValue = "false") boolean adoptar,
                                 HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null) {
            redirectAttributes.addFlashAttribute("error", "La mascota que buscas no existe o ya no está disponible.");
            return "redirect:/mascotas";
        }
        if (adoptar && mascota.getEstado() == EstadoMascota.ADOPTADA) {
            adoptar = false;
            model.addAttribute("error", "Esta mascota ya fue adoptada");
        }
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        if (adoptar && usuarioId == null) {
            session.setAttribute("destinoPostLogin", "/mascotas/" + id + "?adoptar=true");
            return "redirect:/login?adoptar";
        }

        SolicitudAdopcion formulario = new SolicitudAdopcion();
        if (usuarioId != null) {
            Usuario usuario = usuarioService.buscarPorId(usuarioId);
            if (usuario != null) {
                formulario.setNombreCompleto(usuario.getNombre());
                formulario.setTelefono(usuario.getTelefono());
            }
        }
        model.addAttribute("mascota", mascota);
        model.addAttribute("solicitudAdopcion", formulario);
        model.addAttribute("abrirModalAdopcion", adoptar);
        return "detalle";
    }

    @PostMapping("/mascotas/{id}/adoptar")
    public String guardarSolicitud(@PathVariable Long id,
            @Valid @ModelAttribute("solicitudAdopcion") SolicitudAdopcion solicitud,
            BindingResult result, Authentication auth, Model model, RedirectAttributes redirectAttributes) {

        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null) {
            redirectAttributes.addFlashAttribute("error", "La mascota que buscas no existe o ya no está disponible.");
            return "redirect:/mascotas";
        }

        if (result.hasErrors()) {
            model.addAttribute("mascota", mascota);
            model.addAttribute("abrirModalAdopcion", true);
            return "detalle";
        }

        try {
            Usuario usuario = auth == null ? null : usuarioService.buscarPorEmail(auth.getName());
            if (usuario == null) {
                redirectAttributes.addFlashAttribute("error", "Debes iniciar sesión para solicitar una adopción.");
                return "redirect:/login";
            }
            solicitudService.guardarSolicitud(solicitud, id, usuario.getId());
            redirectAttributes.addFlashAttribute("exito",
                    "¡Solicitud enviada correctamente! Nos pondremos en contacto contigo pronto.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error al guardar la solicitud de adopción", e);
            redirectAttributes.addFlashAttribute("error", "Hubo un error al enviar la solicitud. Inténtalo nuevamente.");
        }
        return "redirect:/mascotas/" + id;
    }

    @GetMapping("/adoptar")
    public String adoptar() {
        return "adoptar";
    }

    @GetMapping("/contacto")
    public String contacto(Model model) {
        model.addAttribute("contactoForm", new ContactoForm());
        return "contacto";
    }

    @PostMapping("/contacto")
    public String enviarContacto(@Valid @ModelAttribute("contactoForm") ContactoForm form,
            BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "contacto";
        }
        try {
            contactoService.registrar(form);
            redirectAttributes.addFlashAttribute("exito",
                    "Hemos recibido tu mensaje correctamente. Te responderemos en menos de 24 horas.");
        } catch (Exception e) {
            log.error("Error al guardar el mensaje de contacto", e);
            redirectAttributes.addFlashAttribute("error", "No pudimos registrar tu mensaje. Inténtalo nuevamente.");
        }
        return "redirect:/contacto";
    }
}
