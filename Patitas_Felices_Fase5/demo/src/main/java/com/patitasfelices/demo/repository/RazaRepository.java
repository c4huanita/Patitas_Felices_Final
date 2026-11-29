package com.patitasfelices.demo.repository;

import com.patitasfelices.demo.model.Raza;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RazaRepository extends JpaRepository<Raza, Long> {

    List<Raza> findAllByOrderByNombreAsc();

    Optional<Raza> findByNombreIgnoreCase(String nombre);
}
