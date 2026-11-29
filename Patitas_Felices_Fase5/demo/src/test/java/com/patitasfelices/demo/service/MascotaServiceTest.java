package com.patitasfelices.demo.service;

import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.repository.CategoriaRepository;
import com.patitasfelices.demo.repository.MascotaRepository;
import com.patitasfelices.demo.repository.RazaRepository;
import com.patitasfelices.demo.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Eliminación de mascotas (fase 3) con repositorios simulados: no requiere MySQL ni Spring. */
class MascotaServiceTest {

    private MascotaRepository mascotaRepo;
    private SolicitudRepository solicitudRepo;
    private MascotaService servicio;

    @BeforeEach
    void preparar() {
        mascotaRepo = mock(MascotaRepository.class);
        solicitudRepo = mock(SolicitudRepository.class);
        servicio = new MascotaService(mascotaRepo, mock(CategoriaRepository.class), mock(RazaRepository.class),
                solicitudRepo, mock(ImagenService.class));
    }

    @Test
    void unaMascotaConHistorialDeSolicitudesNoSeElimina() {
        Mascota m = new Mascota();
        m.setId(1L);
        when(mascotaRepo.buscarParaActualizar(1L)).thenReturn(Optional.of(m));
        when(solicitudRepo.existsByMascotaId(1L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> servicio.eliminar(1L));
        verify(mascotaRepo, never()).delete(any(Mascota.class));
    }

    @Test
    void unaMascotaSinSolicitudesSiSeElimina() {
        Mascota m = new Mascota();
        m.setId(2L);
        when(mascotaRepo.buscarParaActualizar(2L)).thenReturn(Optional.of(m));
        when(solicitudRepo.existsByMascotaId(2L)).thenReturn(false);

        servicio.eliminar(2L);

        verify(mascotaRepo).delete(m);
    }

    @Test
    void eliminarUnaMascotaInexistenteDaNoEncontrado() {
        when(mascotaRepo.buscarParaActualizar(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.eliminar(99L));
        verify(mascotaRepo, never()).delete(any(Mascota.class));
    }
}
