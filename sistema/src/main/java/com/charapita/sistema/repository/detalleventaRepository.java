package com.charapita.sistema.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.detalleventaId;

@Repository
public interface detalleventaRepository extends JpaRepository<detalleventa, detalleventaId>{
    List<detalleventa> findByVentaIdventa(Integer idventa);
}
