package com.charapita.sistema.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.cliente;

@Repository
public interface clienteRepository extends JpaRepository<cliente, Integer> {
    Optional<cliente> findByNroDocumento(String nroDocumento);

    @Query("SELECT c FROM cliente c WHERE " +
           "LOWER(COALESCE(c.nroDocumento, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(COALESCE(c.nombre, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(COALESCE(c.apellido, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(COALESCE(c.razonsocial, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(COALESCE(c.correo, '')) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<cliente> buscarPorTermino(@Param("q") String q);
}
