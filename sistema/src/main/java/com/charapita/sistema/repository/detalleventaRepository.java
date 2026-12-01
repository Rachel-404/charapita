package com.charapita.sistema.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.detalleventaId;

@Repository
public interface detalleventaRepository extends JpaRepository<detalleventa, detalleventaId> {

    List<detalleventa> findByVentaIdventa(Integer idventa);

    List<detalleventa> findByVentaIdventaIn(Collection<Integer> idventas);

    @Query("SELECT COALESCE(c.nombre, 'General'), COALESCE(SUM(d.importe), 0) " +
           "FROM detalleventa d JOIN d.venta v JOIN d.producto p LEFT JOIN p.categoria c " +
           "WHERE v.estadoVenta <> com.charapita.sistema.entity.EstadoVenta.ANULADA AND v.estado = true " +
           "GROUP BY COALESCE(c.nombre, 'General')")
    List<Object[]> sumarVentasPorCategoria();

    @Query("SELECT d FROM detalleventa d JOIN FETCH d.venta v LEFT JOIN FETCH v.usuario " +
           "WHERE d.producto.idproducto = :idProd " +
           "AND v.estadoVenta <> com.charapita.sistema.entity.EstadoVenta.ANULADA " +
           "ORDER BY v.fecha DESC")
    List<detalleventa> buscarVentasActivasPorProducto(@Param("idProd") Integer idProd);
}
