package com.patitasfelices.demo.repository;

import com.patitasfelices.demo.dto.SolicitudListadoDTO;
import com.patitasfelices.demo.model.EstadoSolicitud;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SolicitudRepository extends JpaRepository<SolicitudAdopcion, Long> {

    long countByEstado(EstadoSolicitud estado);

    boolean existsByUsuarioIdAndMascotaIdAndEstadoIn(Long usuarioId, Long mascotaId, Collection<EstadoSolicitud> estados);

    List<SolicitudAdopcion> findTop5ByOrderByIdDesc();

    boolean existsByMascotaId(Long mascotaId);

    List<SolicitudAdopcion> findByUsuarioEmailIgnoreCaseOrderByIdDesc(String email);

    @Modifying(clearAutomatically = true)
    @Query("update SolicitudAdopcion s set s.usuario = null where s.usuario.id = :usuarioId")
    void desvincularUsuario(@Param("usuarioId") Long usuarioId);

    @Query("select s.mascota.id from SolicitudAdopcion s where s.id = :id")
    Optional<Long> buscarMascotaId(@Param("id") Long id);

    List<SolicitudAdopcion> findByMascotaIdAndEstadoIn(Long mascotaId, Collection<EstadoSolicitud> estados);

    @Query("SELECT new com.patitasfelices.demo.dto.SolicitudListadoDTO(" +
           "s.id, s.nombreCompleto, s.telefono, s.motivo, s.estado, s.fechaSolicitud, " +
           "m.id, COALESCE(m.nombre, 'Sin mascota'), COALESCE(c.nombre, 'Sin categoría'), " +
           "COALESCE(u.email, 'Público')) " +
           "FROM SolicitudAdopcion s " +
           "LEFT JOIN s.mascota m " +
           "LEFT JOIN m.categoria c " +
           "LEFT JOIN s.usuario u " +
           "WHERE (:categoriaId IS NULL OR c.id = :categoriaId) " +
           "AND (:mascotaId IS NULL OR m.id = :mascotaId) " +
           "ORDER BY s.id DESC")
    List<SolicitudListadoDTO> listarFiltradasConDTO(@Param("categoriaId") Long categoriaId,
                                                    @Param("mascotaId") Long mascotaId);
}