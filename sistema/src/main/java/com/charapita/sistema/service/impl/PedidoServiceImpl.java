package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.DetallePedido;
import com.charapita.sistema.entity.EstadoPedido;
import com.charapita.sistema.entity.Pedido;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.repository.PedidoRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.service.IPedidoService;

@Service
public class PedidoServiceImpl implements IPedidoService {

    private final PedidoRepository pedidoRepository;
    private final productoRepository productoRepository;

    public PedidoServiceImpl(PedidoRepository pedidoRepository, productoRepository productoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    public List<Pedido> listarTodos() {
        return pedidoRepository.findAll();
    }

    @Override
    public Optional<Pedido> buscarPorId(Integer id) {
        return pedidoRepository.findById(id);
    }

    @Override
    @Transactional
    public Pedido crear(Pedido pedido) {
        if (pedido.getCliente() == null || pedido.getUsuario() == null) {
            throw new IllegalArgumentException("Cliente y usuario son obligatorios para registrar un pedido.");
        }
        if (pedido.getDetalles() == null || pedido.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe incluir al menos un producto.");
        }

        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.PENDIENTE);
        if (pedido.getTipoEntrega() == null || pedido.getTipoEntrega().isBlank()) {
            pedido.setTipoEntrega("RECOJO");
        }
        if (pedido.getEstadoPago() == null || pedido.getEstadoPago().isBlank()) {
            pedido.setEstadoPago("PENDIENTE");
        }
        if (pedido.getDescuento() == null) {
            pedido.setDescuento(BigDecimal.ZERO);
        }

        BigDecimal bruto = calcularYPrepararDetalles(pedido, pedido.getDetalles());
        BigDecimal total = bruto.subtract(pedido.getDescuento()).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        pedido.setTotal(total);

        return pedidoRepository.save(pedido);
    }

    @Override
    @Transactional
    public Pedido editarProductos(Integer idPedido, List<DetallePedido> nuevosDetalles) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con ID: " + idPedido));

        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new IllegalStateException(
                    "No se pueden editar productos de un pedido en estado " + pedido.getEstado()
                            + ". Solo se permite en estado PENDIENTE.");
        }
        if (nuevosDetalles == null || nuevosDetalles.isEmpty()) {
            throw new IllegalArgumentException("El pedido debe conservar al menos un producto.");
        }

        pedido.getDetalles().clear();
        BigDecimal bruto = calcularYPrepararDetalles(pedido, nuevosDetalles);
        pedido.getDetalles().addAll(nuevosDetalles);
        BigDecimal desc = pedido.getDescuento() != null ? pedido.getDescuento() : BigDecimal.ZERO;
        pedido.setTotal(bruto.subtract(desc).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));

        return pedidoRepository.save(pedido);
    }

    @Override
    @Transactional
    public Pedido cambiarEstado(Integer idPedido, EstadoPedido nuevoEstado, String estadoPago, String trackingCode) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con ID: " + idPedido));
        if (pedido.getEstado() == EstadoPedido.ENTREGADO || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new IllegalStateException("No se puede modificar un pedido ya " + pedido.getEstado() + ".");
        }
        if (nuevoEstado != null) {
            pedido.setEstado(nuevoEstado);
        }
        if (estadoPago != null && !estadoPago.isBlank()) {
            pedido.setEstadoPago(estadoPago.trim().toUpperCase());
        }
        if (trackingCode != null) {
            pedido.setTrackingCode(trackingCode.trim());
        }
        return pedidoRepository.save(pedido);
    }

    private BigDecimal calcularYPrepararDetalles(Pedido pedido, List<DetallePedido> detalles) {
        BigDecimal total = BigDecimal.ZERO;
        for (DetallePedido det : detalles) {
            if (det.getProducto() == null || det.getCantidad() == null || det.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cada detalle debe indicar producto y cantidad mayor a cero.");
            }
            producto prod = productoRepository.findById(det.getProducto().getIdproducto())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado: " + det.getProducto().getIdproducto()));
            if (!prod.isEstado()) {
                throw new IllegalStateException("El producto '" + prod.getNombre() + "' está inactivo.");
            }

            BigDecimal precioReal = (prod.getPrecio() != null ? prod.getPrecio() : BigDecimal.ZERO).setScale(2,
                    RoundingMode.HALF_UP);
            BigDecimal importe = precioReal.multiply(BigDecimal.valueOf(det.getCantidad())).setScale(2,
                    RoundingMode.HALF_UP);

            det.setPedido(pedido);
            det.setProducto(prod);
            det.setPrecioU(precioReal);
            det.setImporte(importe);
            total = total.add(importe);
        }
        return total;
    }
}
