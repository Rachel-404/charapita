package com.charapita.sistema.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.producto;

@Repository
public interface productoRepository extends JpaRepository<producto, Integer> {
    List<producto> findByCategoriaIdcategoria(Integer idcategoria);
    Optional<producto> findBySkuIgnoreCase(String sku);
}
