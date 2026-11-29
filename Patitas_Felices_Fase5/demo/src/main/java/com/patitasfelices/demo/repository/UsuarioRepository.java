package com.patitasfelices.demo.repository;

import com.patitasfelices.demo.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    long countByRolNombreIgnoreCase(String nombreRol);

    @Modifying
    @Query("update Usuario u set u.telefono = :telefono where u.id = :id")
    void actualizarTelefono(@Param("id") Long id, @Param("telefono") String telefono);
}
