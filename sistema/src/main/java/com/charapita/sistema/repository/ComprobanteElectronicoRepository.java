package com.charapita.sistema.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.ComprobanteElectronico;

import jakarta.persistence.LockModeType;

@Repository
public interface ComprobanteElectronicoRepository extends JpaRepository<ComprobanteElectronico, Integer> {
    Optional<ComprobanteElectronico> findTopBySerieOrderByCorrelativoDesc(String serie);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ComprobanteElectronico> findFirstBySerieOrderByCorrelativoDesc(String serie);

    boolean existsByVentaIdventa(Integer idventa);

    List<ComprobanteElectronico> findByVentaIdventa(Integer idventa);
    List<ComprobanteElectronico> findByVentaIdventaIn(Collection<Integer> idventas);
}
