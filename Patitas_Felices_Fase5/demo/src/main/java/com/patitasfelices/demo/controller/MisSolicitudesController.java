package com.patitasfelices.demo.controller;

import com.patitasfelices.demo.service.SolicitudService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MisSolicitudesController {

    private final SolicitudService solicitudService;

    public MisSolicitudesController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping("/mis-solicitudes")
    public String listar(Authentication auth, Model model) {
        model.addAttribute("solicitudes", solicitudService.listarPorEmail(auth.getName()));
        return "mis-solicitudes";
    }
}
