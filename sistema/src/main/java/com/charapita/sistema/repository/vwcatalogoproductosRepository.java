package com.charapita.sistema.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.charapita.sistema.entity.vwcatalogoproductos;

public interface vwcatalogoproductosRepository extends JpaRepository<vwcatalogoproductos, Integer> {

    @Query("SELECT v FROM vwcatalogoproductos v WHERE v.estado = true AND v.stockactual <= v.stockminimo + 5 ORDER BY v.stockactual ASC, v.producto ASC")
    List<vwcatalogoproductos> buscarAlertasStock();
}