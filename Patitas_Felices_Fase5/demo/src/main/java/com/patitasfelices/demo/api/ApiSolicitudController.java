package com.patitasfelices.demo.api;

import com.patitasfelices.demo.api.ApiDtos.EstadoRequest;
import com.patitasfelices.demo.api.ApiDtos.SolicitudApi;
import com.patitasfelices.demo.api.ApiDtos.SolicitudApiRequest;
import com.patitasfelices.demo.model.EstadoSolicitud;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.security.Autoridades;
import com.patitasfelices.demo.service.SolicitudService;
import com.patitasfelices.demo.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/solicitudes")
public class ApiSolicitudController {

    private final SolicitudService solicitudService;
    private final UsuarioService usuarioService;

    public ApiSolicitudController(SolicitudService solicitudService, UsuarioService usuarioService) {
        this.solicitudService = solicitudService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<SolicitudApi> listar(Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> Autoridades.ADMIN.equals(a.getAuthority()));
        List<SolicitudAdopcion> solicitudes = admin ? solicitudService.obtenerTodas()
                : solicitudService.listarPorEmail(auth.getName());
        return solicitudes.stream().map(SolicitudApi::desde).toList();
    }

    @PostMapping
    public ResponseEntity<SolicitudApi> crear(@Valid @RequestBody SolicitudApiRequest peticion, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario del token ya no existe.");
        }
        SolicitudAdopcion form = new SolicitudAdopcion();
        form.setDni(peticion.dni());
        form.setNombreCompleto(peticion.nombreCompleto());
        form.setTelefono(peticion.telefono());
        form.setMotivo(peticion.motivo());

        SolicitudAdopcion guardada = solicitudService.guardarSolicitud(form, peticion.mascotaId(), usuario.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(SolicitudApi.desde(guardada));
    }

    @PatchMapping("/{id}/estado")
    public Map<String, Object> cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest peticion) {
        EstadoSolicitud nuevo = solicitudService.actualizarEstado(id, peticion.estado());
        return Map.of("id", id, "estado", nuevo.name());
    }
}
