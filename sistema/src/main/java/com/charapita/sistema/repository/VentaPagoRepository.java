package com.charapita.sistema.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.VentaPago;

@Repository
public interface VentaPagoRepository extends JpaRepository<VentaPago, Integer> {
    List<VentaPago> findByVentaIdventa(Integer idventa);
    List<VentaPago> findByVentaIdventaIn(Collection<Integer> idventas);
}
