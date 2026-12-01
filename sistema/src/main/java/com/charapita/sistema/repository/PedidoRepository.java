package com.charapita.sistema.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.Pedido;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    @Query("SELECT p FROM Pedido p WHERE p.estado <> com.charapita.sistema.entity.EstadoPedido.CANCELADO " +
           "AND (:desde IS NULL OR p.fecha >= :desde) AND (:hasta IS NULL OR p.fecha <= :hasta)")
    List<Pedido> buscarNoCanceladosPorRango(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
