package com.patitasfelices.demo.api;

import com.patitasfelices.demo.api.ApiDtos.MascotaApi;
import com.patitasfelices.demo.api.ApiDtos.MascotaRequest;
import com.patitasfelices.demo.api.ApiDtos.OpcionApi;
import com.patitasfelices.demo.model.Categoria;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.Raza;
import com.patitasfelices.demo.service.CategoriaService;
import com.patitasfelices.demo.service.MascotaService;
import com.patitasfelices.demo.service.RazaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class ApiAdminController {

    private final MascotaService mascotaService;
    private final CategoriaService categoriaService;
    private final RazaService razaService;

    public ApiAdminController(MascotaService mascotaService, CategoriaService categoriaService,
            RazaService razaService) {
        this.mascotaService = mascotaService;
        this.categoriaService = categoriaService;
        this.razaService = razaService;
    }

    @GetMapping("/categorias")
    public List<OpcionApi> categorias() {
        return categoriaService.obtenerTodas().stream().map(c -> new OpcionApi(c.getId(), c.getNombre())).toList();
    }

    @GetMapping("/razas")
    public List<OpcionApi> razas() {
        return razaService.listarTodas().stream().map(r -> new OpcionApi(r.getId(), r.getNombre())).toList();
    }

    @PostMapping("/mascotas")
    public ResponseEntity<MascotaApi> crear(@Valid @RequestBody MascotaRequest peticion) {
        Mascota guardada = mascotaService.guardar(aEntidad(peticion, null), null);
        return ResponseEntity.status(HttpStatus.CREATED).body(MascotaApi.desde(guardada));
    }

    @PutMapping("/mascotas/{id}")
    public MascotaApi editar(@PathVariable Long id, @Valid @RequestBody MascotaRequest peticion) {
        if (mascotaService.buscarPorId(id) == null) {
            throw new NoSuchElementException("La mascota no existe.");
        }
        return MascotaApi.desde(mascotaService.guardar(aEntidad(peticion, id), null));
    }

    @DeleteMapping("/mascotas/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        mascotaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    private static Mascota aEntidad(MascotaRequest r, Long id) {
        Mascota m = new Mascota();
        m.setId(id);
        m.setNombre(r.nombre());
        Raza raza = new Raza();
        raza.setId(r.razaId());
        m.setRaza(raza);
        Categoria categoria = new Categoria();
        categoria.setId(r.categoriaId());
        m.setCategoria(categoria);
        m.setEdadValor(r.edadValor());
        m.setEdadUnidad(r.edadUnidad());
        m.setSexo(r.sexo());
        m.setTamano(r.tamano());
        m.setPeso(r.peso());
        m.setPersonalidad(r.personalidad());
        m.setDescripcion(r.descripcion());
        return m;
    }
}
