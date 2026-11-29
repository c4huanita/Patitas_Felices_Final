package com.patitasfelices.demo.repository;

import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.Mascota;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {

    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByRazaId(Long razaId);

    List<Mascota> findByCategoriaId(Long categoriaId);

    List<Mascota> findTop3ByOrderByIdDesc();

    long countByEstado(EstadoMascota estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mascota m where m.id = :id")
    Optional<Mascota> buscarParaActualizar(@Param("id") Long id);

}
