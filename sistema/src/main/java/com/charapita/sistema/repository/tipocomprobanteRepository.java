package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.tipocomprobante;

@Repository
public interface tipocomprobanteRepository extends JpaRepository<tipocomprobante, Integer> {

}
