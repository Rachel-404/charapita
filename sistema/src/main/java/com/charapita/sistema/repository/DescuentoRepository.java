package com.charapita.sistema.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.Descuento;

@Repository
public interface DescuentoRepository extends JpaRepository<Descuento, Integer> {
    List<Descuento> findByEstadoTrue();
}
