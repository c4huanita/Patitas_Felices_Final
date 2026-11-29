package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.Sexo;
import com.patitasfelices.demo.model.Tamano;
import com.patitasfelices.demo.model.UnidadEdad;
import com.patitasfelices.demo.service.CategoriaService;
import com.patitasfelices.demo.service.ImagenService;
import com.patitasfelices.demo.service.MascotaService;
import com.patitasfelices.demo.service.RazaService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.NoSuchElementException;

@Controller
@RequestMapping("/admin/mascotas")
public class MascotaController {

    private static final Logger log = LoggerFactory.getLogger(MascotaController.class);

    private final MascotaService mascotaService;
    private final CategoriaService categoriaService;
    private final ImagenService imagenService;
    private final RazaService razaService;

    public MascotaController(MascotaService mascotaService, CategoriaService categoriaService,
            ImagenService imagenService, RazaService razaService) {
        this.razaService = razaService;
        this.mascotaService = mascotaService;
        this.categoriaService = categoriaService;
        this.imagenService = imagenService;
    }

    @InitBinder("mascotaNueva")
    public void restringirCampos(WebDataBinder binder) {
        binder.setDisallowedFields("estado", "solicitudes*");
    }

    private void cargarListado(Model model) {
        model.addAttribute("mascotas", mascotaService.obtenerTodas());
        model.addAttribute("categorias", categoriaService.obtenerTodas());
        model.addAttribute("razas", razaService.listarTodas());
        model.addAttribute("tamanos", Tamano.values());
        model.addAttribute("sexos", Sexo.values());
        model.addAttribute("unidadesEdad", UnidadEdad.values());
        model.addAttribute("activeMenu", "mascotas");
    }

    @GetMapping
    public String listar(Model model, @RequestParam(value = "nueva", defaultValue = "false") boolean nueva) {
        cargarListado(model);
        model.addAttribute("mascotaNueva", new Mascota());
        if (nueva) model.addAttribute("abrirModal", true);
        return "admin-mascotas";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la mascota a editar.");
            return "redirect:/admin/mascotas";
        }
        cargarListado(model);
        model.addAttribute("mascotaNueva", mascota);
        model.addAttribute("abrirModal", true);
        return "admin-mascotas";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("mascotaNueva") Mascota mascota, BindingResult result,
            @RequestParam(value = "file", required = false) MultipartFile file,
            Model model, RedirectAttributes redirectAttributes) {

        if (!result.hasFieldErrors("categoria")
                && (mascota.getCategoria() == null || mascota.getCategoria().getId() == null)) {
            result.rejectValue("categoria", "categoria.requerida", "Debes seleccionar una categoría");
        }
        if (!result.hasFieldErrors("raza") && (mascota.getRaza() == null || mascota.getRaza().getId() == null)) {
            result.rejectValue("raza", "raza.requerida", "Debes seleccionar una raza");
        }

        boolean hayFoto = file != null && !file.isEmpty();
        if (hayFoto && !imagenService.esImagenValida(file)) {
            result.rejectValue("imagen", "imagen.invalida", "La foto debe ser un archivo PNG o JPG");
        }

        if (result.hasErrors()) {
            cargarListado(model);
            model.addAttribute("abrirModal", true);
            return "admin-mascotas";
        }

        String rutaImagen = null;
        try {
            boolean esNueva = mascota.getId() == null;
            rutaImagen = hayFoto ? imagenService.guardar(file) : null;
            mascotaService.guardar(mascota, rutaImagen);
            redirectAttributes.addFlashAttribute("exito",
                    esNueva ? "Mascota registrada correctamente." : "Mascota actualizada correctamente.");
        } catch (Exception e) {
            imagenService.eliminar(rutaImagen);
            log.error("Error al guardar la mascota", e);
            redirectAttributes.addFlashAttribute("error", "Ocurrió un error al guardar la mascota.");
        }
        return "redirect:/admin/mascotas";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            mascotaService.eliminar(id);
            redirectAttributes.addFlashAttribute("exito", "Mascota eliminada correctamente.");
        } catch (IllegalStateException | NoSuchElementException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error al eliminar la mascota", e);
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar la mascota.");
        }
        return "redirect:/admin/mascotas";
    }
}
