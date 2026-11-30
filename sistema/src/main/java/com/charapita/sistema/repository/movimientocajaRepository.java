package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.usuario;

import jakarta.transaction.Transactional;

@Repository
public interface movimientocajaRepository extends JpaRepository<movimientocaja, Integer> {
    @Modifying
    @Transactional
    @Query(value = "CALL SP_Aperturar_Caja(:idmovimiento, :idcaja, :idusuario, :montoinicial)", nativeQuery = true)
    void aperturarCaja(
        @Param("idmovimiento") Integer idmovimiento, 
        @Param("idcaja") Integer idcaja, 
        @Param("idusuario") Integer idusuario, 
        @Param("montoinicial") Double montoinicial
    );

    @Modifying
    @Transactional
    @Query(value = "CALL SP_Cerrar_Caja(:idmovimiento, :montofinal)", nativeQuery = true)
    void cerrarCaja(
        @Param("idmovimiento") Integer idmovimiento, 
        @Param("montofinal") Double montofinal
    );

    java.util.List<movimientocaja> findByUsuario(usuario usuario);

    @Query("SELECT m FROM movimientocaja m WHERE m.usuario.idusuario = :idUsuario AND m.fh_cierre IS NULL")
    java.util.Optional<movimientocaja> buscarCajaActivaPorUsuario(@Param("idUsuario") Integer idUsuario);
}

