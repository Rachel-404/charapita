package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.Descuento;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.detalleventaId;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.metodopago;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.entity.tipocomprobante;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.DescuentoRepository;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.clienteRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.metodopagoRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.repository.tipocomprobanteRepository;
import com.charapita.sistema.repository.usuarioRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IComprobanteService;
import com.charapita.sistema.service.Iventaservice;

@Service
public class ventaserviceImpl implements Iventaservice {
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TICKET_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final AtomicLong TICKET_SEQ = new AtomicLong(0);
    private static final Pattern PATRON_COMPROBANTE = Pattern.compile("^([BF]\\d{3})[-\\s]*(\\d+)$", Pattern.CASE_INSENSITIVE);

    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final productoRepository productoRepository;
    private final inventarioRepository inventarioRepository;
    private final movimientocajaRepository movimientocajaRepository;
    private final VentaPagoRepository ventaPagoRepository;
    private final DescuentoRepository descuentoRepository;
    private final ComprobanteElectronicoRepository comprobanteRepository;
    private final usuarioRepository usuarioRepository;
    private final clienteRepository clienteRepository;
    private final tipocomprobanteRepository tipocomprobanteRepository;
    private final metodopagoRepository metodopagoRepository;
    private final IComprobanteService comprobanteService;

    public ventaserviceImpl(
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            productoRepository productoRepository,
            inventarioRepository inventarioRepository,
            movimientocajaRepository movimientocajaRepository,
            VentaPagoRepository ventaPagoRepository,
            DescuentoRepository descuentoRepository,
            ComprobanteElectronicoRepository comprobanteRepository,
            usuarioRepository usuarioRepository,
            clienteRepository clienteRepository,
            tipocomprobanteRepository tipocomprobanteRepository,
            metodopagoRepository metodopagoRepository,
            IComprobanteService comprobanteService) {
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.productoRepository = productoRepository;
        this.inventarioRepository = inventarioRepository;
        this.movimientocajaRepository = movimientocajaRepository;
        this.ventaPagoRepository = ventaPagoRepository;
        this.descuentoRepository = descuentoRepository;
        this.comprobanteRepository = comprobanteRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.tipocomprobanteRepository = tipocomprobanteRepository;
        this.metodopagoRepository = metodopagoRepository;
        this.comprobanteService = comprobanteService;
    }

    @Override
    @Transactional
    public Integer registrarventa(venta cabecera, List<detalleventa> carrito, List<VentaPago> pagos,
            Integer idDescuento) {
        venta persisted = ejecutarRegistroVenta(cabecera, carrito, pagos, idDescuento);
        return persisted.getIdventa();
    }

    @Override
    @Transactional
    public Map<String, Object> registrarVentaCompleta(
            venta cabecera,
            List<detalleventa> carrito,
            List<VentaPago> pagos,
            Integer idDescuento,
            TipoComprobanteDoc tipoDoc,
            String documentoReceptor,
            String razonSocialReceptor) {
        venta persisted = ejecutarRegistroVenta(cabecera, carrito, pagos, idDescuento);

        TipoComprobanteDoc tipoFinal = tipoDoc;
        if (tipoFinal == null) {
            String nombreTipo = persisted.getTipocomprobante() != null
                    && persisted.getTipocomprobante().getNombre() != null
                    ? persisted.getTipocomprobante().getNombre().toUpperCase()
                    : "";
            tipoFinal = nombreTipo.contains("FACTURA") ? TipoComprobanteDoc.FACTURA : TipoComprobanteDoc.BOLETA;
        }

        // Emite el comprobante dentro de la misma transacción; cualquier fallo SUNAT revierte venta y stock
        ComprobanteElectronico comprobante = comprobanteService.emitir(
                persisted.getIdventa(),
                tipoFinal,
                documentoReceptor,
                razonSocialReceptor);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("idventa", persisted.getIdventa());
        out.put("nroPedido", persisted.getNro_pedido());
        out.put("montoDescuento", persisted.getMontoDescuento());
        out.put("totalNeto", persisted.getTotalNeto());
        out.put("comprobante", comprobante);
        out.put("message", "Venta y comprobante registrados con éxito.");
        return out;
    }

    private venta ejecutarRegistroVenta(venta cabecera, List<detalleventa> carrito, List<VentaPago> pagos,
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

        usuario user = usuarioRepository.findById(cabecera.getUsuario().getIdusuario())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        // 1. Validar y bloquear la caja operativa activa (propia o de tienda si es VENDEDOR)
        Optional<movimientocaja> cajaOpt = movimientocajaRepository.buscarCajaActivaPorUsuario(user.getIdusuario());
        if (cajaOpt.isEmpty()) {
            String rolNombre = user.getRol() != null && user.getRol().getNombre() != null
                    ? user.getRol().getNombre().trim().toUpperCase()
                    : "";
            if ("VENDEDOR".equals(rolNombre)) {
                cajaOpt = movimientocajaRepository.buscarCajasActivas().stream().findFirst();
            }
        }
        movimientocaja cajaRef = cajaOpt.orElseThrow(
                () -> new IllegalStateException("No existe una caja abierta para registrar la venta."));
        movimientocaja cajaActiva = movimientocajaRepository.findByIdForUpdate(cajaRef.getIdmovimiento())
                .filter(c -> c.getFh_cierre() == null)
                .orElseThrow(() -> new IllegalStateException("La caja activa fue cerrada concurrentemente."));

        // 2. Validar cliente activo si se especifica
        cliente cli = null;
        if (cabecera.getCliente() != null && cabecera.getCliente().getIdcliente() > 0) {
            cli = clienteRepository.findById(cabecera.getCliente().getIdcliente())
                    .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado."));
            if (!cli.isEstado()) {
                throw new IllegalStateException("El cliente '" + cli.getRazonsocial() + "' está inactivo y no puede realizar compras.");
            }
        }

        // 3. Agrupar por idproducto en orden ascendente para bloquear inventario sin deadlocks
        Map<Integer, Integer> cantidadSolicitadaPorProd = new TreeMap<>();
        for (detalleventa detalle : carrito) {
            if (detalle.getProducto() == null || detalle.getCantidad() == null || detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException(
                        "Cada detalle debe indicar un producto y una cantidad mayor a cero.");
            }
            cantidadSolicitadaPorProd.merge(detalle.getProducto().getIdproducto(), detalle.getCantidad(), Integer::sum);
        }

        List<detalleventa> detallesPreparados = new ArrayList<>();
        Map<inventario, Integer> nuevosStocks = new LinkedHashMap<>();
        BigDecimal brutoCalculado = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> entry : cantidadSolicitadaPorProd.entrySet()) {
            Integer idProd = entry.getKey();
            Integer cantidadTotal = entry.getValue();

            producto prod = productoRepository.findById(idProd)
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + idProd));

            if (!prod.isEstado()) {
                throw new IllegalStateException(
                        "El producto '" + prod.getNombre() + "' está inactivo y no puede venderse.");
            }

            inventario inv = inventarioRepository.findByProductoIdproductoForUpdate(idProd)
                    .orElseThrow(() -> new IllegalStateException(
                            "El producto '" + prod.getNombre() + "' no tiene registro en inventario."));
            int stockDisponible = inv.getStockactual() != null ? inv.getStockactual() : 0;
            if (stockDisponible < cantidadTotal) {
                throw new IllegalStateException(
                        "Stock insuficiente para el producto: " + prod.getNombre()
                                + " (disponible: " + stockDisponible + ", solicitado: " + cantidadTotal + ").");
            }

            BigDecimal precioReal = (prod.getPrecio() != null ? prod.getPrecio() : BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal importe = precioReal.multiply(BigDecimal.valueOf(cantidadTotal))
                    .setScale(2, RoundingMode.HALF_UP);

            detalleventa det = new detalleventa();
            det.setProducto(prod);
            det.setCantidad(cantidadTotal);
            det.setPrecioU(precioReal);
            det.setImporte(importe);
            detallesPreparados.add(det);

            nuevosStocks.put(inv, stockDisponible - cantidadTotal);
            brutoCalculado = brutoCalculado.add(importe);
        }

        // 4. Aplicar descuento activo desde BD y calcular total neto
        Descuento descuentoEntity = null;
        BigDecimal pctDesc = BigDecimal.ZERO;
        if (idDescuento != null && idDescuento > 0) {
            descuentoEntity = descuentoRepository.findById(idDescuento)
                    .orElseThrow(() -> new IllegalArgumentException("Descuento no encontrado."));
            if (!descuentoEntity.isEstado()) {
                throw new IllegalStateException("El descuento seleccionado no está activo.");
            }
            pctDesc = descuentoEntity.getPorcentaje();
        }
        BigDecimal montoDescuento = brutoCalculado.multiply(pctDesc)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalCalculado = brutoCalculado.subtract(montoDescuento).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        // 5. Validar métodos activos, códigos de operación digital y monto en efectivo vs digital
        BigDecimal sumaPagos = BigDecimal.ZERO;
        BigDecimal montoEfectivo = BigDecimal.ZERO;
        List<VentaPago> pagosPreparados = new ArrayList<>();
        for (VentaPago pago : pagos) {
            if (pago.getMetodopago() == null || pago.getMonto() == null
                    || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Cada pago debe especificar un método de pago válido y un monto positivo.");
            }
            metodopago mp = metodopagoRepository.findById(pago.getMetodopago().getIdmetodo())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Método de pago no encontrado: " + pago.getMetodopago().getIdmetodo()));
            if (!mp.isEstado()) {
                throw new IllegalStateException("El método de pago '" + mp.getNombre() + "' no está activo.");
            }

            String mpNombre = mp.getNombre() != null ? mp.getNombre().trim().toUpperCase() : "";
            BigDecimal montoPago = pago.getMonto().setScale(2, RoundingMode.HALF_UP);
            String codOp = null;
            if (mpNombre.contains("EFECTIVO")) {
                montoEfectivo = montoEfectivo.add(montoPago);
            } else {
                String rawCod = pago.getCodigoOperacion() != null ? pago.getCodigoOperacion().trim() : "";
                if (rawCod.isEmpty()) {
                    throw new IllegalArgumentException(
                            "El código de operación es obligatorio para el método digital '" + mp.getNombre() + "'.");
                }
                if (rawCod.length() > 100) {
                    throw new IllegalArgumentException("El código de operación no puede exceder los 100 caracteres.");
                }
                codOp = rawCod;
            }

            VentaPago vp = new VentaPago();
            vp.setMetodopago(mp);
            vp.setMonto(montoPago);
            vp.setCodigoOperacion(codOp);
            pagosPreparados.add(vp);

            sumaPagos = sumaPagos.add(montoPago);
        }
        if (sumaPagos.compareTo(totalCalculado) != 0) {
            throw new IllegalArgumentException(
                    "La suma de los pagos (" + sumaPagos + ") no coincide con el total calculado (" + totalCalculado
                            + ").");
        }

        Integer idTipoComp = cabecera.getTipocomprobante() != null
                ? cabecera.getTipocomprobante().getIdtipo()
                : 1;
        tipocomprobante tipoComp = tipocomprobanteRepository.findById(idTipoComp)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de comprobante no encontrado: " + idTipoComp));

        metodopago metodoPrincipal = pagosPreparados.get(0).getMetodopago();

        String nroPedido = generarNroTicketUnico();

        venta nuevaVenta = new venta();
        nuevaVenta.setNro_pedido(nroPedido);
        nuevaVenta.setDireccion(cabecera.getDireccion());
        nuevaVenta.setFecha(LocalDateTime.now(ZONA_LIMA).format(FECHA_FMT));
        nuevaVenta.setCliente(cli);
        nuevaVenta.setUsuario(user);
        nuevaVenta.setTipocomprobante(tipoComp);
        nuevaVenta.setMetodopago(metodoPrincipal);
        nuevaVenta.setDescuento(descuentoEntity);
        nuevaVenta.setMontoDescuento(montoDescuento);
        nuevaVenta.setTotalNeto(totalCalculado);
        nuevaVenta.setEstadoVenta(EstadoVenta.COMPLETADA);
        nuevaVenta.setEstado(true);

        venta ventaPersistida = ventaRepository.saveAndFlush(nuevaVenta);

        // 6. Descontar stock y persistir detalles + pagos múltiples (con flush para emisión inmediata)
        for (Map.Entry<inventario, Integer> stockEntry : nuevosStocks.entrySet()) {
            inventario inv = stockEntry.getKey();
            inv.setStockactual(stockEntry.getValue());
            inventarioRepository.save(inv);
        }

        for (detalleventa detalle : detallesPreparados) {
            detalle.setVenta(ventaPersistida);
            detalle.setId(new detalleventaId(detalle.getProducto().getIdproducto(), ventaPersistida.getIdventa()));
            detalleventaRepository.saveAndFlush(detalle);
        }

        for (VentaPago pago : pagosPreparados) {
            pago.setVenta(ventaPersistida);
            ventaPagoRepository.saveAndFlush(pago);
        }

        // 7. Actualizar monto teórico en gaveta sumando únicamente el efectivo cobrado
        if (montoEfectivo.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal baseTeorico = cajaActiva.getMontoTeorico() != null
                    ? cajaActiva.getMontoTeorico()
                    : (cajaActiva.getMontoinicial() != null ? cajaActiva.getMontoinicial() : BigDecimal.ZERO);
            cajaActiva.setMontoTeorico(baseTeorico.add(montoEfectivo).setScale(2, RoundingMode.HALF_UP));
            movimientocajaRepository.save(cajaActiva);
        }

        return ventaPersistida;
    }

    @Override
    @Transactional
    public void anularVenta(Integer idVenta, String motivo, Integer idUsuario) {
        if (motivo == null || motivo.trim().length() < 5) {
            throw new IllegalArgumentException("El motivo de anulación es obligatorio (mínimo 5 caracteres).");
        }

        venta ventaExistente = ventaRepository.findByIdForUpdate(idVenta)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + idVenta));

        if (ventaExistente.getEstadoVenta() == EstadoVenta.ANULADA || !ventaExistente.isEstado()) {
            throw new IllegalStateException("La venta ya se encuentra anulada.");
        }

        // 1. Reponer stock con bloqueo pesimista ordenado para evitar deadlocks
        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        Map<Integer, Integer> reposicionPorProd = new TreeMap<>();
        BigDecimal sumaBruta = BigDecimal.ZERO;
        for (detalleventa det : detalles) {
            if (det.getProducto() != null && det.getCantidad() != null && det.getCantidad() > 0) {
                reposicionPorProd.merge(det.getProducto().getIdproducto(), det.getCantidad(), Integer::sum);
            }
            if (det.getImporte() != null) {
                sumaBruta = sumaBruta.add(det.getImporte());
            }
        }

        for (Map.Entry<Integer, Integer> entry : reposicionPorProd.entrySet()) {
            inventario inv = inventarioRepository.findByProductoIdproductoForUpdate(entry.getKey())
                    .orElseThrow(() -> new IllegalStateException(
                            "No existe registro de inventario para el producto ID: " + entry.getKey()));
            int actual = inv.getStockactual() != null ? inv.getStockactual() : 0;
            inv.setStockactual(actual + entry.getValue());
            inventarioRepository.save(inv);
        }

        // 2. Determinar solo la porción en efectivo a descontar de la caja del turno si sigue abierta
        List<VentaPago> pagosVenta = ventaPagoRepository.findByVentaIdventa(idVenta);
        BigDecimal montoEfectivoAnulado = BigDecimal.ZERO;
        if (!pagosVenta.isEmpty()) {
            for (VentaPago vp : pagosVenta) {
                String nomMetodo = vp.getMetodopago() != null && vp.getMetodopago().getNombre() != null
                        ? vp.getMetodopago().getNombre().toUpperCase()
                        : "";
                if (nomMetodo.contains("EFECTIVO") && vp.getMonto() != null) {
                    montoEfectivoAnulado = montoEfectivoAnulado.add(vp.getMonto());
                }
            }
        } else {
            String nomMetodo = ventaExistente.getMetodopago() != null && ventaExistente.getMetodopago().getNombre() != null
                    ? ventaExistente.getMetodopago().getNombre().toUpperCase()
                    : "";
            if (nomMetodo.contains("EFECTIVO")) {
                if (hasStoredNeto(ventaExistente)) {
                    montoEfectivoAnulado = ventaExistente.getTotalNeto();
                } else {
                    BigDecimal desc = ventaExistente.getMontoDescuento() != null
                            ? ventaExistente.getMontoDescuento()
                            : BigDecimal.ZERO;
                    montoEfectivoAnulado = sumaBruta.subtract(desc).max(BigDecimal.ZERO);
                }
            }
        }
        montoEfectivoAnulado = montoEfectivoAnulado.setScale(2, RoundingMode.HALF_UP);

        ventaExistente.setEstadoVenta(EstadoVenta.ANULADA);
        ventaExistente.setEstado(false);
        ventaExistente.setMotivoAnulacion(motivo.trim());
        ventaRepository.save(ventaExistente);

        // No exige que el Admin/Supervisor tenga caja propia abierta; descuenta solo si el turno de la venta está activo
        if (montoEfectivoAnulado.compareTo(BigDecimal.ZERO) > 0 && ventaExistente.getUsuario() != null) {
            usuario vend = ventaExistente.getUsuario();
            Optional<movimientocaja> turnoOpt = movimientocajaRepository.buscarCajaActivaPorUsuario(vend.getIdusuario());
            if (turnoOpt.isEmpty()) {
                String rolVend = vend.getRol() != null && vend.getRol().getNombre() != null
                        ? vend.getRol().getNombre().trim().toUpperCase()
                        : "";
                if ("VENDEDOR".equals(rolVend)) {
                    turnoOpt = movimientocajaRepository.buscarCajasActivas().stream().findFirst();
                }
            }
            if (turnoOpt.isPresent()) {
                movimientocaja cajaTurno = movimientocajaRepository.findByIdForUpdate(turnoOpt.get().getIdmovimiento())
                        .orElse(null);
                if (cajaTurno != null && cajaTurno.getFh_cierre() == null && cajaTurno.getFh_apertura() != null) {
                    String aperturaStr = cajaTurno.getFh_apertura().format(FECHA_FMT);
                    String fechaVenta = ventaExistente.getFecha();
                    if (fechaVenta != null && fechaVenta.compareTo(aperturaStr) >= 0) {
                        BigDecimal baseTeorico = cajaTurno.getMontoTeorico() != null
                                ? cajaTurno.getMontoTeorico()
                                : (cajaTurno.getMontoinicial() != null ? cajaTurno.getMontoinicial() : BigDecimal.ZERO);
                        cajaTurno.setMontoTeorico(baseTeorico.subtract(montoEfectivoAnulado).setScale(2, RoundingMode.HALF_UP));
                        movimientocajaRepository.save(cajaTurno);
                    }
                }
            }
        }
    }

    private String generarNroTicketUnico() {
        for (int intento = 0; intento < 10; intento++) {
            String seq = Long.toString(TICKET_SEQ.incrementAndGet() % 1296, 36).toUpperCase();
            String rnd = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String candidato = "TKT-" + LocalDateTime.now(ZONA_LIMA).format(TICKET_FMT) + "-" + seq + rnd;
            if (!ventaRepository.existeNroPedido(candidato)) {
                return candidato;
            }
        }
        return "TKT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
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
    public Page<Map<String, Object>> obtenerHistorialPaginado(
            String fechaInicio,
            String fechaFin,
            EstadoVenta estado,
            String nroPedido,
            Pageable pageable) {
        String fInicio = (fechaInicio != null && !fechaInicio.trim().isEmpty()) ? fechaInicio.trim() : null;
        if (fInicio != null && fInicio.length() == 10) {
            fInicio = fInicio + " 00:00:00";
        }
        String fFin = (fechaFin != null && !fechaFin.trim().isEmpty()) ? fechaFin.trim() : null;
        if (fFin != null && fFin.length() == 10) {
            fFin = fFin + " 23:59:59";
        }
        String nro = (nroPedido != null && !nroPedido.trim().isEmpty()) ? nroPedido.trim() : null;

        String serieBusq = null;
        Integer corrBusq = null;
        if (nro != null) {
            Matcher matcher = PATRON_COMPROBANTE.matcher(nro);
            if (matcher.matches()) {
                serieBusq = matcher.group(1).toUpperCase();
                try {
                    corrBusq = Integer.parseInt(matcher.group(2));
                } catch (NumberFormatException ignored) {
                }
            } else if (nro.matches("^\\d{1,9}$")) {
                try {
                    corrBusq = Integer.parseInt(nro);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        Page<venta> page = ventaRepository.buscarHistorialPaginado(
                fInicio, fFin, estado, nro, serieBusq, corrBusq, pageable);
        List<venta> ventas = page.getContent();
        if (ventas.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, page.getTotalElements());
        }

        List<Integer> idsVentas = ventas.stream().map(venta::getIdventa).toList();
        Map<Integer, ComprobanteElectronico> compPorVenta = comprobanteRepository.findByVentaIdventaIn(idsVentas)
                .stream()
                .collect(Collectors.toMap(c -> c.getVenta().getIdventa(), c -> c, (a, b) -> a));

        Map<Integer, List<VentaPago>> pagosPorVenta = ventaPagoRepository.findByVentaIdventaIn(idsVentas)
                .stream()
                .collect(Collectors.groupingBy(p -> p.getVenta().getIdventa()));

        List<Integer> legacyIds = ventas.stream()
                .filter(v -> !hasStoredNeto(v))
                .map(venta::getIdventa)
                .toList();
        Map<Integer, BigDecimal> brutoLegacyPorVenta = legacyIds.isEmpty()
                ? Map.of()
                : detalleventaRepository.findByVentaIdventaIn(legacyIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                d -> d.getVenta().getIdventa(),
                                Collectors.reducing(BigDecimal.ZERO,
                                        d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO,
                                        BigDecimal::add)));

        List<Map<String, Object>> content = new ArrayList<>(ventas.size());
        for (venta v : ventas) {
            ComprobanteElectronico comp = compPorVenta.get(v.getIdventa());
            List<VentaPago> pagos = pagosPorVenta.getOrDefault(v.getIdventa(), List.of());

            BigDecimal total = hasStoredNeto(v)
                    ? v.getTotalNeto().setScale(2, RoundingMode.HALF_UP)
                    : brutoLegacyPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO)
                            .subtract(v.getMontoDescuento() != null ? v.getMontoDescuento() : BigDecimal.ZERO)
                            .max(BigDecimal.ZERO)
                            .setScale(2, RoundingMode.HALF_UP);

            String compStr = comp != null
                    ? comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo())
                    : (v.getNro_pedido() != null ? v.getNro_pedido() : "V-" + v.getIdventa());
            String tipoStr = comp != null
                    ? comp.getTipo().name()
                    : (v.getTipocomprobante() != null ? v.getTipocomprobante().getNombre() : "Boleta");
            String metodoStr = pagos.size() > 1
                    ? "MIXTO"
                    : (!pagos.isEmpty() && pagos.get(0).getMetodopago() != null
                            ? pagos.get(0).getMetodopago().getNombre()
                            : (v.getMetodopago() != null ? v.getMetodopago().getNombre() : "-"));

            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("idventa", v.getIdventa());
            dto.put("fecha", v.getFecha());
            dto.put("nro_pedido", v.getNro_pedido());
            dto.put("estado", v.isEstado());
            dto.put("estadoVenta", v.getEstadoVenta() != null ? v.getEstadoVenta().name() : null);
            dto.put("motivoAnulacion", v.getMotivoAnulacion());
            dto.put("cliente", v.getCliente());
            dto.put("usuario", v.getUsuario());
            dto.put("metodopago", v.getMetodopago());
            dto.put("tipocomprobante", v.getTipocomprobante());
            dto.put("montoDescuento", v.getMontoDescuento());
            dto.put("totalNeto", v.getTotalNeto());
            dto.put("total", total);
            dto.put("comprobante", compStr);
            dto.put("tipoComprobante", tipoStr);
            dto.put("metodoPago", metodoStr);
            content.add(dto);
        }

        return new PageImpl<>(content, pageable, page.getTotalElements());
    }

    private boolean hasStoredNeto(venta v) {
        boolean tieneDescuento = v.getMontoDescuento() != null
                && v.getMontoDescuento().compareTo(BigDecimal.ZERO) > 0;
        return v.getTotalNeto() != null
                && (v.getTotalNeto().compareTo(BigDecimal.ZERO) > 0 || tieneDescuento);
    }
}
