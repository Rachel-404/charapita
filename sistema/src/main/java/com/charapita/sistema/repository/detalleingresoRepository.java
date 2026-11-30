package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.detalleingresoId;

@Repository
public interface detalleingresoRepository extends JpaRepository<detalleingreso, detalleingresoId>{

}
