package com.patitasfelices.demo.repository;

import com.patitasfelices.demo.model.EstadoLectura;
import com.patitasfelices.demo.model.MensajeContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, Long> {

    List<MensajeContacto> findAllByOrderByFechaEnvioDesc();

    List<MensajeContacto> findByEstadoLecturaOrderByFechaEnvioDesc(EstadoLectura estado);

    long countByEstadoLectura(EstadoLectura estado);
}
