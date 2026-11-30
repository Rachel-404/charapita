package com.charapita.sistema.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.ComprobanteElectronico;

@Repository
public interface ComprobanteElectronicoRepository extends JpaRepository<ComprobanteElectronico, Integer> {
    Optional<ComprobanteElectronico> findTopBySerieOrderByCorrelativoDesc(String serie);
    List<ComprobanteElectronico> findByVentaIdventa(Integer idventa);
}
