package com.charapita.sistema.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.caja;

import jakarta.persistence.LockModeType;

@Repository
public interface cajaRepository extends JpaRepository<caja, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM caja c WHERE c.idcaja = :id")
    Optional<caja> findByIdForUpdate(@Param("id") Integer id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdcajaNot(String nombre, int idcaja);

    @Query("SELECT COALESCE(MAX(c.idcaja), 0) FROM caja c")
    int obtenerMaxId();
}
