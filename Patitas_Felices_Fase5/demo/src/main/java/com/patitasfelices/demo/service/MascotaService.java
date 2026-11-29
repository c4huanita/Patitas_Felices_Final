package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.repository.CategoriaRepository;
import com.patitasfelices.demo.repository.MascotaRepository;
import com.patitasfelices.demo.repository.RazaRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class MascotaService {

    private final MascotaRepository mascotaRepository;
    private final CategoriaRepository categoriaRepository;
    private final RazaRepository razaRepository;
    private final SolicitudRepository solicitudRepository;
    private final ImagenService imagenService;

    public MascotaService(MascotaRepository mascotaRepository, CategoriaRepository categoriaRepository,
            RazaRepository razaRepository, SolicitudRepository solicitudRepository, ImagenService imagenService) {
        this.solicitudRepository = solicitudRepository;
        this.razaRepository = razaRepository;
        this.mascotaRepository = mascotaRepository;
        this.categoriaRepository = categoriaRepository;
        this.imagenService = imagenService;
    }

    public List<Mascota> obtenerTodas() {
        return mascotaRepository.findAll();
    }

    public Mascota buscarPorId(Long id) {
        return mascotaRepository.findById(id).orElse(null);
    }

    public long contar() {
        return mascotaRepository.count();
    }

    public long contarDisponibles() {
        return mascotaRepository.countByEstado(EstadoMascota.DISPONIBLE);
    }

    public List<Mascota> obtenerDestacadas() {
        return mascotaRepository.findTop3ByOrderByIdDesc();
    }

    public List<Mascota> obtenerPorCategoria(Long categoriaId) {
        if (categoriaId == null) {
            return mascotaRepository.findAll();
        }
        return mascotaRepository.findByCategoriaId(categoriaId);
    }

    public List<Mascota> filtrarEnCascada(Long categoriaId, Long mascotaId) {
        if (mascotaId != null) {
            return mascotaRepository.findById(mascotaId).map(List::of).orElse(List.of());
        }
        if (categoriaId != null) {
            return mascotaRepository.findByCategoriaId(categoriaId);
        }
        return mascotaRepository.findAll();
    }

    public Long validarMascotaEnCategoria(Long categoriaId, Long mascotaId) {
        if (mascotaId == null) {
            return null;
        }
        return mascotaRepository.findById(mascotaId)
                .filter(m -> categoriaId == null
                        || (m.getCategoria() != null && categoriaId.equals(m.getCategoria().getId())))
                .map(Mascota::getId)
                .orElse(null);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Mascota guardar(Mascota form, String rutaImagen) {
        Mascota mascota = new Mascota();
        if (form.getId() != null) {
            mascota = mascotaRepository.buscarParaActualizar(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("La mascota no existe."));
        }
        String imagenAnterior = mascota.getImagen();

        mascota.setNombre(form.getNombre());
        mascota.setRaza(razaRepository.findById(form.getRaza().getId())
                .orElseThrow(() -> new IllegalArgumentException("La raza seleccionada no existe.")));
        mascota.setEdadValor(form.getEdadValor());
        mascota.setEdadUnidad(form.getEdadUnidad());
        mascota.setSexo(form.getSexo());
        mascota.setTamano(form.getTamano());
        mascota.setPeso(form.getPeso());
        mascota.setPersonalidad(form.getPersonalidad());
        mascota.setDescripcion(form.getDescripcion());
        mascota.setCategoria(categoriaRepository.findById(form.getCategoria().getId())
                .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no existe.")));

        if (rutaImagen != null) {
            mascota.setImagen(rutaImagen);
        }
        Mascota guardada = mascotaRepository.save(mascota);

        if (rutaImagen != null) {
            eliminarImagenTrasCommit(imagenAnterior);
        }
        return guardada;
    }

    public boolean tieneSolicitudes(Long id) {
        return solicitudRepository.existsByMascotaId(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        Mascota m = mascotaRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new NoSuchElementException("La mascota no existe."));
        if (tieneSolicitudes(id)) {
            throw new IllegalStateException("No se puede eliminar: la mascota tiene solicitudes de adopción registradas (historial).");
        }
        eliminarImagenTrasCommit(m.getImagen());
        mascotaRepository.delete(m);
    }

    private void eliminarImagenTrasCommit(String rutaImagen) {
        if (rutaImagen == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                imagenService.eliminar(rutaImagen);
            }
        });
    }
}