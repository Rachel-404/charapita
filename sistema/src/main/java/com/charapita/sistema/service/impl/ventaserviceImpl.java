package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.Descuento;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.entity.vwhistorialventas;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.DescuentoRepository;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.repository.vwhistorialventasRepository;
import com.charapita.sistema.service.Iventaservice;

import jakarta.transaction.Transactional;

@Service
public class ventaserviceImpl implements Iventaservice {
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final vwhistorialventasRepository vwhistorialventasRepository;
    private final productoRepository productoRepository;
    private final inventarioRepository inventarioRepository;
    private final movimientocajaRepository movimientocajaRepository;
    private final VentaPagoRepository ventaPagoRepository;
    private final DescuentoRepository descuentoRepository;
    private final ComprobanteElectronicoRepository comprobanteRepository;

    public ventaserviceImpl(
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            vwhistorialventasRepository vwhistorialventasRepository,
            productoRepository productoRepository,
            inventarioRepository inventarioRepository,
            movimientocajaRepository movimientocajaRepository,
            VentaPagoRepository ventaPagoRepository,
            DescuentoRepository descuentoRepository,
            ComprobanteElectronicoRepository comprobanteRepository) {
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.vwhistorialventasRepository = vwhistorialventasRepository;
        this.productoRepository = productoRepository;
        this.inventarioRepository = inventarioRepository;
        this.movimientocajaRepository = movimientocajaRepository;
        this.ventaPagoRepository = ventaPagoRepository;
        this.descuentoRepository = descuentoRepository;
        this.comprobanteRepository = comprobanteRepository;
    }

    @Override
    @Transactional
    public Integer registrarventa(venta cabecera, List<detalleventa> carrito, List<VentaPago> pagos,
            Integer idDescuento) {
        if (cabecera == null || cabecera.getUsuario() == null) {
            throw new IllegalArgumentException("La cabecera de venta y el usuario son obligatorios.");
        }
        if (carrito == null || carrito.isEmpty()) {
            throw new IllegalArgumentException("El carrito de venta no puede estar vacío.");
        }
        if (pagos == null || pagos.isEmpty()) {
            throw new IllegalArgumentException("Debe registrar al menos un método de pago.");
        }

        // 1. Validar que el usuario tenga una caja abierta
        movimientocaja cajaActiva = movimientocajaRepository
                .buscarCajaActivaPorUsuario(cabecera.getUsuario().getIdusuario())
                .orElseThrow(
                        () -> new IllegalStateException("El usuario no tiene una caja abierta para registrar ventas."));

        // 2. Recalcular precios desde BD, validar producto activo y verificar stock
        // (el descuento real de stock lo ejecuta el trigger TRG_Restar_Stock_Venta al insertar en detalleventa)
        Map<Integer, Integer> cantidadSolicitadaPorProd = new LinkedHashMap<>();
        BigDecimal brutoCalculado = BigDecimal.ZERO;
        for (detalleventa detalle : carrito) {
            if (detalle.getProducto() == null || detalle.getCantidad() == null || detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException(
                        "Cada detalle debe indicar un producto y una cantidad mayor a cero.");
            }

            producto prod = productoRepository.findById(detalle.getProducto().getIdproducto())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado: " + detalle.getProducto().getIdproducto()));

            if (!prod.isEstado()) {
                throw new IllegalStateException(
                        "El producto '" + prod.getNombre() + "' está inactivo y no puede venderse.");
            }

            int acumulada = cantidadSolicitadaPorProd.merge(prod.getIdproducto(), detalle.getCantidad(), Integer::sum);
            var inv = inventarioRepository.findByProductoIdproducto(prod.getIdproducto())
                    .orElseThrow(() -> new IllegalStateException(
                            "El producto '" + prod.getNombre() + "' no tiene registro en inventario."));
            int stockDisponible = inv.getStockactual() != null ? inv.getStockactual() : 0;
            if (stockDisponible < acumulada) {
                throw new IllegalStateException(
                        "Stock insuficiente para el producto: " + prod.getNombre()
                                + " (disponible: " + stockDisponible + ", solicitado: " + acumulada + ").");
            }

            BigDecimal precioReal = (prod.getPrecio() != null ? prod.getPrecio() : BigDecimal.ZERO).setScale(2,
                    RoundingMode.HALF_UP);
            BigDecimal importe = precioReal.multiply(BigDecimal.valueOf(detalle.getCantidad())).setScale(2,
                    RoundingMode.HALF_UP);

            detalle.setProducto(prod);
            detalle.setPrecioU(precioReal);
            detalle.setImporte(importe);

            brutoCalculado = brutoCalculado.add(importe);
        }

        // Aplicar descuento desde BD si existe
        BigDecimal pctDesc = BigDecimal.ZERO;
        if (idDescuento != null && idDescuento > 0) {
            Descuento desc = descuentoRepository.findById(idDescuento)
                    .orElseThrow(() -> new IllegalArgumentException("Descuento no encontrado."));
            if (!desc.isEstado()) {
                throw new IllegalStateException("El descuento seleccionado no está activo.");
            }
            pctDesc = desc.getPorcentaje();
        }
        BigDecimal montoDescuento = brutoCalculado.multiply(pctDesc)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = brutoCalculado.subtract(montoDescuento).max(BigDecimal.ZERO).setScale(2,
                RoundingMode.HALF_UP);

        // 3. Validar suma de pagos múltiples == total calculado
        BigDecimal sumaPagos = BigDecimal.ZERO;
        for (VentaPago pago : pagos) {
            if (pago.getMetodopago() == null || pago.getMonto() == null
                    || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Cada pago debe especificar un método de pago válido y un monto positivo.");
            }
            sumaPagos = sumaPagos.add(pago.getMonto().setScale(2, RoundingMode.HALF_UP));
        }
        if (sumaPagos.compareTo(totalCalculado) != 0) {
            throw new IllegalArgumentException(
                    "La suma de los pagos (" + sumaPagos + ") no coincide con el total calculado (" + totalCalculado
                            + ").");
        }

        // 4. Registrar cabecera mediante Procedimiento Almacenado
        Integer idMetodoPrincipal = cabecera.getMetodopago() != null
                ? cabecera.getMetodopago().getIdmetodo()
                : pagos.get(0).getMetodopago().getIdmetodo();
        Integer idCliente = cabecera.getCliente() != null && cabecera.getCliente().getIdcliente() > 0
                ? cabecera.getCliente().getIdcliente()
                : null;
        Integer idTipoComp = cabecera.getTipocomprobante() != null
                ? cabecera.getTipocomprobante().getIdtipo()
                : 1;
        String nroPedido = (cabecera.getNro_pedido() != null && !cabecera.getNro_pedido().isBlank())
                ? cabecera.getNro_pedido()
                : "TKT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        ventaRepository.registrarCabeceraVenta(
                cabecera.getIdventa() > 0 ? cabecera.getIdventa() : null,
                nroPedido,
                cabecera.getDireccion(),
                idCliente,
                cabecera.getUsuario().getIdusuario(),
                idTipoComp,
                idMetodoPrincipal);

        Integer idGenerado = cabecera.getIdventa() > 0
                ? cabecera.getIdventa()
                : ventaRepository.obtenerUltimoIdInsertado();

        venta ventaPersistida = ventaRepository.findById(idGenerado)
                .orElseThrow(() -> new IllegalStateException("No se pudo recuperar la venta registrada."));
        ventaPersistida.setEstadoVenta(EstadoVenta.COMPLETADA);
        ventaPersistida.setEstado(true);
        ventaRepository.save(ventaPersistida);

        // 5. Guardar detalles y pagos múltiples
        for (detalleventa detalle : carrito) {
            detalle.setVenta(ventaPersistida);
            detalleventaRepository.save(detalle);
        }

        for (VentaPago pago : pagos) {
            pago.setVenta(ventaPersistida);
            ventaPagoRepository.save(pago);
        }

        // 6. Actualizar monto teórico de la caja activa
        BigDecimal baseTeorico = cajaActiva.getMontoTeorico() != null
                ? cajaActiva.getMontoTeorico()
                : (cajaActiva.getMontoinicial() != null ? cajaActiva.getMontoinicial() : BigDecimal.ZERO);
        cajaActiva.setMontoTeorico(baseTeorico.add(totalCalculado));
        movimientocajaRepository.save(cajaActiva);

        return ventaPersistida.getIdventa();
    }

    @Override
    @Transactional
    public void anularVenta(Integer idVenta, String motivo, Integer idUsuario) {
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("El motivo de anulación es obligatorio.");
        }

        venta ventaExistente = ventaRepository.findById(idVenta)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + idVenta));

        if (ventaExistente.getEstadoVenta() == EstadoVenta.ANULADA) {
            throw new IllegalStateException("La venta ya se encuentra anulada.");
        }

        Integer usuarioCajaId = idUsuario != null
                ? idUsuario
                : (ventaExistente.getUsuario() != null ? ventaExistente.getUsuario().getIdusuario() : null);

        if (usuarioCajaId == null) {
            throw new IllegalArgumentException("No se pudo identificar al usuario para registrar el egreso en caja.");
        }

        movimientocaja cajaActiva = movimientocajaRepository.buscarCajaActivaPorUsuario(usuarioCajaId)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe una caja abierta para registrar el egreso por anulación."));

        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        BigDecimal totalAnulado = BigDecimal.ZERO;
        for (detalleventa det : detalles) {
            inventarioRepository.reponerStockAtomico(det.getProducto().getIdproducto(), det.getCantidad());
            if (det.getImporte() != null) {
                totalAnulado = totalAnulado.add(det.getImporte());
            }
        }

        ventaExistente.setEstadoVenta(EstadoVenta.ANULADA);
        ventaExistente.setEstado(false);
        ventaExistente.setMotivoAnulacion(motivo.trim());
        ventaRepository.save(ventaExistente);

        BigDecimal baseTeorico = cajaActiva.getMontoTeorico() != null
                ? cajaActiva.getMontoTeorico()
                : (cajaActiva.getMontoinicial() != null ? cajaActiva.getMontoinicial() : BigDecimal.ZERO);
        cajaActiva.setMontoTeorico(baseTeorico.subtract(totalAnulado));
        movimientocajaRepository.save(cajaActiva);
    }

    @Override
    public List<venta> listarTodas() {
        return ventaRepository.findAll();
    }

    @Override
    public Optional<venta> buscarPorId(Integer id) {
        return ventaRepository.findById(id);
    }

    @Override
    public Map<String, Object> obtenerDetallesVenta(Integer idventa) {
        venta v = ventaRepository.findById(idventa)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + idventa));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("venta", v);
        out.put("detalles", detalleventaRepository.findByVentaIdventa(idventa));
        out.put("pagos", ventaPagoRepository.findByVentaIdventa(idventa));
        out.put("comprobantes", comprobanteRepository.findByVentaIdventa(idventa));
        return out;
    }

    @Override
    public List<vwhistorialventas> obtenerHistorialVentas() {
        return vwhistorialventasRepository.findAll();
    }

    @Override
    public Page<venta> obtenerHistorialPaginado(
            String fechaInicio,
            String fechaFin,
            EstadoVenta estado,
            String nroPedido,
            Pageable pageable) {
        String fInicio = (fechaInicio != null && !fechaInicio.trim().isEmpty()) ? fechaInicio.trim() : null;
        String fFin = (fechaFin != null && !fechaFin.trim().isEmpty()) ? fechaFin.trim() : null;
        String nro = (nroPedido != null && !nroPedido.trim().isEmpty()) ? nroPedido.trim() : null;
        return ventaRepository.buscarHistorialPaginado(fInicio, fFin, estado, nro, pageable);
    }
}
