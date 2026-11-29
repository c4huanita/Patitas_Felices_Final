package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.Raza;
import com.patitasfelices.demo.repository.MascotaRepository;
import com.patitasfelices.demo.repository.RazaRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RazaService {

    private final RazaRepository razaRepository;
    private final MascotaRepository mascotaRepository;

    public RazaService(RazaRepository razaRepository, MascotaRepository mascotaRepository) {
        this.razaRepository = razaRepository;
        this.mascotaRepository = mascotaRepository;
    }

    public List<Raza> listarTodas() {
        return razaRepository.findAllByOrderByNombreAsc();
    }

    public Raza buscarPorId(Long id) {
        return razaRepository.findById(id).orElse(null);
    }

    public boolean nombreEnUso(String nombre, Long idExcluir) {
        if (nombre == null) {
            return false;
        }
        return razaRepository.findByNombreIgnoreCase(nombre.trim())
                .filter(r -> idExcluir == null || !r.getId().equals(idExcluir))
                .isPresent();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void guardar(Raza form) {
        Raza raza = new Raza();
        if (form.getId() != null) {
            raza = razaRepository.findById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("La raza no existe."));
        }
        raza.setNombre(form.getNombre());
        razaRepository.save(raza);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void eliminar(Long id) {
        if (mascotaRepository.existsByRazaId(id)) {
            throw new IllegalStateException(
                    "No se puede eliminar: la raza tiene mascotas asociadas. Cámbiales la raza primero.");
        }
        razaRepository.deleteById(id);
    }
}
