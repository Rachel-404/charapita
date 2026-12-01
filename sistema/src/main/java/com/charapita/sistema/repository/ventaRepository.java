package com.charapita.sistema.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.venta;

import jakarta.persistence.LockModeType;

@Repository
public interface ventaRepository extends JpaRepository<venta, Integer> {

    @Query("SELECT COUNT(v) > 0 FROM venta v WHERE v.nro_pedido = :nroPedido")
    boolean existeNroPedido(@Param("nroPedido") String nroPedido);

    @Query("SELECT v FROM venta v LEFT JOIN v.cliente c WHERE " +
           "(:fechaInicio IS NULL OR v.fecha >= :fechaInicio) AND " +
           "(:fechaFin IS NULL OR v.fecha <= :fechaFin) AND " +
           "(:estado IS NULL OR v.estadoVenta = :estado) AND " +
           "(:termino IS NULL OR " +
           " LOWER(COALESCE(v.nro_pedido, '')) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           " LOWER(COALESCE(c.nombre, '')) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           " LOWER(COALESCE(c.apellido, '')) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           " LOWER(COALESCE(c.razonsocial, '')) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           " LOWER(COALESCE(c.nroDocumento, '')) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           " EXISTS (SELECT comp FROM ComprobanteElectronico comp WHERE comp.venta = v AND (" +
           "   LOWER(comp.serie) LIKE LOWER(CONCAT('%', :termino, '%')) OR " +
           "   (:serieBusq IS NOT NULL AND UPPER(comp.serie) = :serieBusq AND comp.correlativo = :corrBusq) OR " +
           "   (:serieBusq IS NULL AND :corrBusq IS NOT NULL AND comp.correlativo = :corrBusq))))")
    Page<venta> buscarHistorialPaginado(
        @Param("fechaInicio") String fechaInicio,
        @Param("fechaFin") String fechaFin,
        @Param("estado") EstadoVenta estado,
        @Param("termino") String termino,
        @Param("serieBusq") String serieBusq,
        @Param("corrBusq") Integer corrBusq,
        Pageable pageable
    );

    @Query("SELECT v FROM venta v WHERE v.estadoVenta <> com.charapita.sistema.entity.EstadoVenta.ANULADA " +
           "AND v.estado = true AND v.fecha >= :desde")
    List<venta> buscarVentasActivasDesde(@Param("desde") String desde);

    @Query("SELECT v FROM venta v WHERE v.estadoVenta <> com.charapita.sistema.entity.EstadoVenta.ANULADA " +
           "AND v.estado = true AND (:desde IS NULL OR v.fecha >= :desde) AND (:hasta IS NULL OR v.fecha <= :hasta)")
    List<venta> buscarVentasActivasPorRango(@Param("desde") String desde, @Param("hasta") String hasta);

    @Query("SELECT v FROM venta v LEFT JOIN v.usuario u LEFT JOIN u.rol r " +
           "WHERE (:idUsuario IS NULL OR u.idusuario = :idUsuario OR UPPER(COALESCE(r.nombre, '')) = 'VENDEDOR') " +
           "AND (:desde IS NULL OR v.fecha >= :desde) AND (:hasta IS NULL OR v.fecha <= :hasta)")
    List<venta> buscarVentasParaTurno(
        @Param("idUsuario") Integer idUsuario,
        @Param("desde") String desde,
        @Param("hasta") String hasta
    );

    List<venta> findByClienteIdclienteOrderByIdventaDesc(Integer idcliente);

    @Query("SELECT v FROM venta v WHERE v.cliente.idcliente IN :ids AND v.estado = true AND v.estadoVenta <> com.charapita.sistema.entity.EstadoVenta.ANULADA")
    List<venta> buscarVentasActivasPorClientes(@Param("ids") Collection<Integer> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM venta v WHERE v.idventa = :id")
    Optional<venta> findByIdForUpdate(@Param("id") Integer id);
}
