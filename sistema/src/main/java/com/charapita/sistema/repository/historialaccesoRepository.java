package com.charapita.sistema.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.historial_acceso;

@Repository
public interface historialaccesoRepository extends JpaRepository<historial_acceso, Integer> {

    List<historial_acceso> findAllByOrderByFechaIngresoDesc();
}