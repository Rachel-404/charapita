package com.charapita.sistema.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.usuario;

import jakarta.persistence.LockModeType;

@Repository
public interface movimientocajaRepository extends JpaRepository<movimientocaja, Integer> {

    List<movimientocaja> findByUsuario(usuario usuario);

    @Query("SELECT m FROM movimientocaja m WHERE m.usuario.idusuario = :idUsuario AND m.fh_cierre IS NULL")
    Optional<movimientocaja> buscarCajaActivaPorUsuario(@Param("idUsuario") Integer idUsuario);

    @Query("SELECT m FROM movimientocaja m WHERE m.caja.idcaja = :idCaja AND m.fh_cierre IS NULL")
    Optional<movimientocaja> buscarCajaActivaPorCaja(@Param("idCaja") Integer idCaja);

    @Query("SELECT m FROM movimientocaja m WHERE m.fh_cierre IS NULL ORDER BY m.fh_apertura DESC")
    List<movimientocaja> buscarCajasActivas();

    @Query("SELECT COALESCE(SUM(COALESCE(m.montoTeorico, m.montoinicial, 0)), 0) FROM movimientocaja m WHERE m.fh_cierre IS NULL")
    BigDecimal sumarSaldoCajasActivas();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM movimientocaja m WHERE m.idmovimiento = :id")
    Optional<movimientocaja> findByIdForUpdate(@Param("id") Integer id);
}
