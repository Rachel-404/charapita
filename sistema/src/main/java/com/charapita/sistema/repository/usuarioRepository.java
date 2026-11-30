package com.charapita.sistema.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.usuario;

import org.springframework.transaction.annotation.Transactional;

@Repository
public interface usuarioRepository extends JpaRepository<usuario, Integer> {
    Optional<usuario> findByCorreo(String correo);
    Optional<usuario> findByDni(Integer dni);
    List<usuario> findByEstado(Integer estado);
    @Modifying
    @Transactional
    @Query("UPDATE usuario u SET u.estado = :estado WHERE u.idusuario = :id")
    void actualizarEstadoDirecto(@Param("id") Integer id, @Param("estado") Integer estado);
    @Query("SELECT u FROM usuario u WHERE u.eliminado = false OR u.eliminado IS NULL")
    List<usuario> listarUsuariosNoEliminados();
}
