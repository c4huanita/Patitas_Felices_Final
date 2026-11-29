package com.patitasfelices.demo.config;

import com.patitasfelices.demo.service.ContactoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final ContactoService contactoService;

    public GlobalControllerAdvice(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    @ModelAttribute("mensajesNuevos")
    public Long mensajesNuevos(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/admin")
                ? contactoService.contarNoLeidos() : null;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoDemasiadoGrande(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "La foto supera el tamaño máximo permitido (10 MB).");
        return "redirect:/admin/mascotas";
    }
}
