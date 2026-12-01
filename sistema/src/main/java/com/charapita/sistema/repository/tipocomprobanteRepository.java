package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.tipocomprobante;

@Repository
public interface tipocomprobanteRepository extends JpaRepository<tipocomprobante, Integer> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdtipoNot(String nombre, int idtipo);

    @Query("SELECT COALESCE(MAX(t.idtipo), 0) FROM tipocomprobante t")
    int obtenerMaxId();
}
