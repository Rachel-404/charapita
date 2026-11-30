package com.charapita.sistema.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.venta;

import jakarta.transaction.Transactional;

@Repository
public interface ventaRepository extends JpaRepository<venta, Integer>{
    @Modifying
    @Transactional
    @Query(value = "CALL SP_Registrar_Venta_Cabecera(:idventa, :nro_pedido, :direccion, :idcliente, :idusuario, :idtipocomprob, :idmetodo)", nativeQuery = true)
    void registrarCabeceraVenta(
        @Param("idventa") Integer idventa,
        @Param("nro_pedido") String nro_pedido,
        @Param("direccion") String direccion,
        @Param("idcliente") Integer idcliente,
        @Param("idusuario") Integer idusuario,
        @Param("idtipocomprob") Integer idtipocomprob,
        @Param("idmetodo") Integer idmetodo
    );

    @Query("SELECT v FROM venta v WHERE " +
           "(:fechaInicio IS NULL OR v.fecha >= :fechaInicio) AND " +
           "(:fechaFin IS NULL OR v.fecha <= :fechaFin) AND " +
           "(:estado IS NULL OR v.estadoVenta = :estado) AND " +
           "(:nroPedido IS NULL OR LOWER(COALESCE(v.nro_pedido, '')) LIKE LOWER(CONCAT('%', :nroPedido, '%')))")
    Page<venta> buscarHistorialPaginado(
        @Param("fechaInicio") String fechaInicio,
        @Param("fechaFin") String fechaFin,
        @Param("estado") EstadoVenta estado,
        @Param("nroPedido") String nroPedido,
        Pageable pageable
    );

    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    Integer obtenerUltimoIdInsertado();

    List<venta> findByClienteIdclienteOrderByIdventaDesc(Integer idcliente);
}
