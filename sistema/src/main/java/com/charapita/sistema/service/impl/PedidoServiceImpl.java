package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.DetallePedido;
import com.charapita.sistema.entity.EstadoPedido;
import com.charapita.sistema.entity.Pedido;
import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.repository.PedidoRepository;
import com.charapita.sistema.repository.clienteRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.service.IPedidoService;

@Service
public class PedidoServiceImpl implements IPedidoService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    private final PedidoRepository pedidoRepository;
    private final productoRepository productoRepository;
    private final clienteRepository clienteRepository;
    private final inventarioRepository inventarioRepository;

    public PedidoServiceImpl(
            PedidoRepository pedidoRepository,
            productoRepository productoRepository,
            clienteRepository clienteRepository,
            inventarioRepository inventarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
        this.inventarioRepository = inventarioRepository;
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
        if (pedido.getCliente() == null || pedido.getCliente().getIdcliente() <= 0 || pedido.getUsuario() == null) {
            throw new IllegalArgumentException("Cliente y usuario son obligatorios para registrar un pedido.");
        }
        cliente cli = clienteRepository.findById(pedido.getCliente().getIdcliente())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado."));
        if (!cli.isEstado()) {
            throw new IllegalStateException("El cliente '" + cli.getRazonsocial() + "' se encuentra inactivo y no puede registrar pedidos.");
        }
        pedido.setCliente(cli);
        if (pedido.getDetalles() == null || pedido.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe incluir al menos un producto.");
        }

        pedido.setFecha(LocalDateTime.now(ZONA_LIMA));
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
        if (pedido.getDescuento().compareTo(BigDecimal.ZERO) < 0 || pedido.getDescuento().compareTo(bruto) > 0) {
            throw new IllegalArgumentException("El descuento no puede ser negativo ni superar el total bruto del pedido.");
        }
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
    public Pedido cambiarEstado(Integer idPedido, EstadoPedido nuevoEstado, String estadoPago, String trackingCode,
            String motivoCancelacion) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con ID: " + idPedido));
        if (pedido.getEstado() == EstadoPedido.ENTREGADO || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new IllegalStateException("No se puede modificar un pedido ya " + pedido.getEstado() + ".");
        }
        if (nuevoEstado == EstadoPedido.CANCELADO) {
            if (motivoCancelacion == null || motivoCancelacion.trim().length() < 5) {
                throw new IllegalArgumentException("El motivo de cancelación es obligatorio (mínimo 5 caracteres).");
            }
            pedido.setMotivoCancelacion(motivoCancelacion.trim());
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
        Map<Integer, Integer> solicitadoPorProducto = new HashMap<>();
        for (DetallePedido det : detalles) {
            if (det.getProducto() == null || det.getCantidad() == null || det.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cada detalle debe indicar producto y cantidad mayor a cero.");
            }
            solicitadoPorProducto.merge(det.getProducto().getIdproducto(), det.getCantidad(), Integer::sum);
        }
        for (DetallePedido det : detalles) {
            producto prod = productoRepository.findById(det.getProducto().getIdproducto())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado: " + det.getProducto().getIdproducto()));
            if (!prod.isEstado()) {
                throw new IllegalStateException("El producto '" + prod.getNombre() + "' está inactivo.");
            }
            inventario inv = inventarioRepository.findByProductoIdproducto(prod.getIdproducto())
                    .orElseThrow(() -> new IllegalStateException(
                            "El producto '" + prod.getNombre() + "' no tiene registro en inventario."));
            int disponible = inv.getStockactual() != null ? inv.getStockactual() : 0;
            int solicitado = solicitadoPorProducto.getOrDefault(prod.getIdproducto(), det.getCantidad());
            if (solicitado > disponible) {
                throw new IllegalStateException("Stock insuficiente para '" + prod.getNombre()
                        + "' (disponible: " + disponible + ", solicitado: " + solicitado + ").");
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
