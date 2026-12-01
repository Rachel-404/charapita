package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.DetallePedido;
import com.charapita.sistema.entity.EstadoPedido;
import com.charapita.sistema.entity.Pedido;

public interface IPedidoService {
    List<Pedido> listarTodos();
    Optional<Pedido> buscarPorId(Integer id);
    Pedido crear(Pedido pedido);
    Pedido editarProductos(Integer idPedido, List<DetallePedido> nuevosDetalles);
    Pedido cambiarEstado(Integer idPedido, EstadoPedido nuevoEstado, String estadoPago, String trackingCode, String motivoCancelacion);
}
