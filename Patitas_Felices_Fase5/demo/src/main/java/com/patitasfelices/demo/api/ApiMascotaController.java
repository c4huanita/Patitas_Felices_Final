package com.patitasfelices.demo.api;

import com.patitasfelices.demo.api.ApiDtos.MascotaApi;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.service.MascotaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/mascotas")
public class ApiMascotaController {

    private final MascotaService mascotaService;

    public ApiMascotaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    @GetMapping
    public List<MascotaApi> listar(@RequestParam(required = false) Long categoriaId) {
        return mascotaService.obtenerPorCategoria(categoriaId).stream().map(MascotaApi::desde).toList();
    }

    @GetMapping("/{id}")
    public MascotaApi detalle(@PathVariable Long id) {
        Mascota m = mascotaService.buscarPorId(id);
        if (m == null) {
            throw new NoSuchElementException("La mascota no existe.");
        }
        return MascotaApi.desde(m);
    }
}
