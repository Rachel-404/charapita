package com.charapita.sistema.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.Descuento;
import com.charapita.sistema.entity.DetallePedido;
import com.charapita.sistema.entity.EstadoPedido;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.Pedido;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.historial_acceso;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.merma;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.DescuentoRepository;
import com.charapita.sistema.repository.PedidoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.mermaRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IhistorialService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/reportes")
public class reporteController {

        private final IhistorialService historialService;
        private final ventaRepository ventaRepository;
        private final detalleventaRepository detalleventaRepository;
        private final PedidoRepository pedidoRepository;
        private final inventarioRepository inventarioRepository;
        private final mermaRepository mermaRepository;
        private final movimientocajaRepository movimientocajaRepository;
        private final DescuentoRepository descuentoRepository;

        public reporteController(
                        IhistorialService historialService,
                        ventaRepository ventaRepository,
                        detalleventaRepository detalleventaRepository,
                        PedidoRepository pedidoRepository,
                        inventarioRepository inventarioRepository,
                        mermaRepository mermaRepository,
                        movimientocajaRepository movimientocajaRepository,
                        DescuentoRepository descuentoRepository) {
                this.historialService = historialService;
                this.ventaRepository = ventaRepository;
                this.detalleventaRepository = detalleventaRepository;
                this.pedidoRepository = pedidoRepository;
                this.inventarioRepository = inventarioRepository;
                this.mermaRepository = mermaRepository;
                this.movimientocajaRepository = movimientocajaRepository;
                this.descuentoRepository = descuentoRepository;
        }

        @PreAuthorize("hasRole('ADMINISTRADOR')")
        @GetMapping("/accesos")
        public ResponseEntity<List<historial_acceso>> obtenerHistorial() {
                return ResponseEntity.ok(historialService.listarTodoOrdenadoPorFecha());
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/dashboard")
        public ResponseEntity<Map<String, Object>> obtenerDashboard() {
                LocalDate hoy = LocalDate.now();
                LocalDate ayer = hoy.minusDays(1);

                List<venta> ventasCompletadas = ventaRepository.findAll().stream()
                                .filter(v -> v.getEstadoVenta() != EstadoVenta.ANULADA && v.isEstado())
                                .toList();

                Map<Integer, BigDecimal> totalPorVenta = detalleventaRepository.findAll().stream()
                                .filter(d -> d.getVenta() != null && d.getImporte() != null)
                                .collect(Collectors.groupingBy(
                                                d -> d.getVenta().getIdventa(),
                                                Collectors.reducing(BigDecimal.ZERO, detalleventa::getImporte,
                                                                BigDecimal::add)));

                BigDecimal ventasHoy = BigDecimal.ZERO;
                BigDecimal ventasAyer = BigDecimal.ZERO;
                Map<LocalDate, BigDecimal> porDia = new LinkedHashMap<>();
                for (int i = 6; i >= 0; i--) {
                        porDia.put(hoy.minusDays(i), BigDecimal.ZERO);
                }

                for (venta v : ventasCompletadas) {
                        LocalDate fechaV = parseFecha(v.getFecha());
                        if (fechaV == null)
                                continue;
                        BigDecimal monto = totalPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO);
                        if (fechaV.equals(hoy))
                                ventasHoy = ventasHoy.add(monto);
                        if (fechaV.equals(ayer))
                                ventasAyer = ventasAyer.add(monto);
                        if (porDia.containsKey(fechaV)) {
                                porDia.put(fechaV, porDia.get(fechaV).add(monto));
                        }
                }

                double variacion = 0.0;
                if (ventasAyer.compareTo(BigDecimal.ZERO) > 0) {
                        variacion = ventasHoy.subtract(ventasAyer)
                                        .divide(ventasAyer, 4, RoundingMode.HALF_UP)
                                        .multiply(BigDecimal.valueOf(100))
                                        .doubleValue();
                } else if (ventasHoy.compareTo(BigDecimal.ZERO) > 0) {
                        variacion = 100.0;
                }

                BigDecimal saldoCaja = movimientocajaRepository.findAll().stream()
                                .filter(m -> m.getFh_cierre() == null)
                                .map(m -> m.getMontoTeorico() != null ? m.getMontoTeorico()
                                                : (m.getMontoinicial() != null ? m.getMontoinicial() : BigDecimal.ZERO))
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                long alertasStock = inventarioRepository.findAll().stream()
                                .filter(i -> i.getStockactual() != null && i.getStockminimo() != null
                                                && i.getStockactual() <= i.getStockminimo())
                                .count();

                Map<String, BigDecimal> ventasPorCategoria = new LinkedHashMap<>();
                for (detalleventa d : detalleventaRepository.findAll()) {
                        if (d.getVenta() == null || d.getVenta().getEstadoVenta() == EstadoVenta.ANULADA)
                                continue;
                        String cat = (d.getProducto() != null && d.getProducto().getCategoria() != null)
                                        ? d.getProducto().getCategoria().getNombre()
                                        : "General";
                        ventasPorCategoria.merge(cat, d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO,
                                        BigDecimal::add);
                }

                List<Map<String, Object>> semanaList = porDia.entrySet().stream()
                                .map(e -> Map.<String, Object>of("fecha", e.getKey().toString(), "total", e.getValue()))
                                .toList();

                List<Map<String, Object>> categoriaList = ventasPorCategoria.entrySet().stream()
                                .map(e -> Map.<String, Object>of("categoria", e.getKey(), "total", e.getValue()))
                                .toList();

                Map<String, Object> resp = new LinkedHashMap<>();
                resp.put("ventasDia", ventasHoy);
                resp.put("variacionVentas", Math.round(variacion * 10.0) / 10.0);
                resp.put("saldoCaja", saldoCaja);
                resp.put("alertasStock", alertasStock);
                resp.put("ventasSemana", semanaList);
                resp.put("ventasCategoria", categoriaList);
                return ResponseEntity.ok(resp);
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/productos")
        public ResponseEntity<Map<String, Object>> reporteProductos(
                        @RequestParam(required = false) String inicio,
                        @RequestParam(required = false) String fin) {
                LocalDate dIni = parseDateParam(inicio);
                LocalDate dFin = parseDateParam(fin);

                List<venta> ventasValidas = ventaRepository.findAll().stream()
                                .filter(v -> v.getEstadoVenta() != EstadoVenta.ANULADA && v.isEstado())
                                .filter(v -> enRango(parseFecha(v.getFecha()), dIni, dFin))
                                .toList();

                var idsVentas = ventasValidas.stream().map(venta::getIdventa).collect(Collectors.toSet());
                List<detalleventa> detalles = detalleventaRepository.findAll().stream()
                                .filter(d -> d.getVenta() != null && idsVentas.contains(d.getVenta().getIdventa()))
                                .toList();

                BigDecimal totalVentasSuma = detalles.stream()
                                .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                Map<String, Integer> topVendidosMap = new LinkedHashMap<>();
                for (detalleventa d : detalles) {
                        String nombre = d.getProducto() != null ? d.getProducto().getNombre() : "Producto";
                        topVendidosMap.merge(nombre, d.getCantidad() != null ? d.getCantidad() : 0, Integer::sum);
                }

                List<Pedido> pedidos = pedidoRepository.findAll().stream()
                                .filter(p -> p.getEstado() != EstadoPedido.CANCELADO)
                                .filter(p -> enRango(p.getFecha() != null ? p.getFecha().toLocalDate() : null, dIni,
                                                dFin))
                                .toList();

                BigDecimal totalPedidosSuma = pedidos.stream()
                                .map(p -> p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                Map<String, Integer> topMermasMap = new LinkedHashMap<>();
                for (merma m : mermaRepository.findAll()) {
                        LocalDate fMerma = m.getFechahora() != null ? m.getFechahora().toLocalDate() : null;
                        if (!enRango(fMerma, dIni, dFin))
                                continue;
                        String nombre = m.getProducto() != null ? m.getProducto().getNombre() : "Producto";
                        topMermasMap.merge(nombre, m.getCantidad() != null ? m.getCantidad() : 0, Integer::sum);
                }

                List<Map<String, Object>> topVendidos = topVendidosMap.entrySet().stream()
                                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                                .limit(10)
                                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "cantidad", e.getValue()))
                                .toList();

                List<Map<String, Object>> topMermas = topMermasMap.entrySet().stream()
                                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                                .limit(10)
                                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "cantidad", e.getValue()))
                                .toList();

                return ResponseEntity.ok(Map.of(
                                "totalVentasSuma", totalVentasSuma,
                                "totalVentasCount", ventasValidas.size(),
                                "totalPedidosSuma", totalPedidosSuma,
                                "totalPedidosCount", pedidos.size(),
                                "topVendidos", topVendidos,
                                "topMermas", topMermas));
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/clientes")
        public ResponseEntity<Map<String, Object>> reporteClientes(
                        @RequestParam(required = false) String inicio,
                        @RequestParam(required = false) String fin) {
                LocalDate dIni = parseDateParam(inicio);
                LocalDate dFin = parseDateParam(fin);

                Map<Integer, BigDecimal> totalPorVenta = detalleventaRepository.findAll().stream()
                                .filter(d -> d.getVenta() != null && d.getImporte() != null)
                                .collect(Collectors.groupingBy(
                                                d -> d.getVenta().getIdventa(),
                                                Collectors.reducing(BigDecimal.ZERO, detalleventa::getImporte,
                                                                BigDecimal::add)));

                Map<String, Integer> frecuencia = new LinkedHashMap<>();
                Map<String, BigDecimal> sumaPorCliente = new LinkedHashMap<>();
                for (venta v : ventaRepository.findAll()) {
                        if (v.getEstadoVenta() == EstadoVenta.ANULADA || !v.isEstado() || v.getCliente() == null)
                                continue;
                        if (!enRango(parseFecha(v.getFecha()), dIni, dFin))
                                continue;
                        String nombre = nombreCliente(v.getCliente().getNombre(), v.getCliente().getApellido(),
                                        v.getCliente().getRazonsocial());
                        frecuencia.merge(nombre, 1, Integer::sum);
                        sumaPorCliente.merge(nombre, totalPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO),
                                        BigDecimal::add);
                }

                List<Map<String, Object>> topFrecuentes = frecuencia.entrySet().stream()
                                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                                .limit(10)
                                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "compras", e.getValue()))
                                .toList();

                List<Map<String, Object>> mayorTicket = sumaPorCliente.entrySet().stream()
                                .map(e -> {
                                        int cnt = frecuencia.getOrDefault(e.getKey(), 1);
                                        BigDecimal prom = e.getValue().divide(BigDecimal.valueOf(cnt), 2,
                                                        RoundingMode.HALF_UP);
                                        return Map.<String, Object>of("nombre", e.getKey(), "promedio", prom);
                                })
                                .sorted((a, b) -> ((BigDecimal) b.get("promedio"))
                                                .compareTo((BigDecimal) a.get("promedio")))
                                .limit(10)
                                .toList();

                List<Map<String, Object>> pendientesPago = pedidoRepository.findAll().stream()
                                .filter(p -> "PENDIENTE".equalsIgnoreCase(p.getEstadoPago())
                                                && p.getEstado() != EstadoPedido.CANCELADO)
                                .filter(p -> enRango(p.getFecha() != null ? p.getFecha().toLocalDate() : null, dIni,
                                                dFin))
                                .map(p -> Map.<String, Object>of(
                                                "cliente",
                                                p.getCliente() != null ? nombreCliente(p.getCliente().getNombre(),
                                                                p.getCliente().getApellido(),
                                                                p.getCliente().getRazonsocial()) : "-",
                                                "nro_pedido", "PED-" + String.format("%04d", p.getIdpedido()),
                                                "fecha", p.getFecha() != null ? p.getFecha().toString() : "",
                                                "total", p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO))
                                .toList();

                return ResponseEntity.ok(Map.of(
                                "topFrecuentes", topFrecuentes,
                                "mayorTicket", mayorTicket,
                                "pendientesPago", pendientesPago));
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/cajas")
        public ResponseEntity<Map<String, Object>> reporteCajas(
                        @RequestParam(required = false) String inicio,
                        @RequestParam(required = false) String fin) {
                LocalDate dIni = parseDateParam(inicio);
                LocalDate dFin = parseDateParam(fin);

                List<movimientocaja> movs = movimientocajaRepository.findAll().stream()
                                .filter(m -> enRango(
                                                m.getFh_apertura() != null ? m.getFh_apertura().toLocalDate() : null,
                                                dIni, dFin))
                                .toList();

                Map<LocalDate, BigDecimal> totalPorDia = new LinkedHashMap<>();
                Map<LocalDate, Integer> aperturasPorDia = new LinkedHashMap<>();
                Map<String, Integer> aperturasPorCaja = new LinkedHashMap<>();
                Map<String, BigDecimal> totalPorCaja = new LinkedHashMap<>();

                for (movimientocaja m : movs) {
                        BigDecimal monto = m.getMontofinal() != null ? m.getMontofinal()
                                        : (m.getMontoTeorico() != null ? m.getMontoTeorico()
                                                        : (m.getMontoinicial() != null ? m.getMontoinicial()
                                                                        : BigDecimal.ZERO));
                        if (m.getFh_apertura() != null) {
                                LocalDate dia = m.getFh_apertura().toLocalDate();
                                totalPorDia.merge(dia, monto, BigDecimal::add);
                                aperturasPorDia.merge(dia, 1, Integer::sum);
                        }
                        String nomCaja = m.getCaja() != null ? m.getCaja().getNombre() : "Caja";
                        aperturasPorCaja.merge(nomCaja, 1, Integer::sum);
                        totalPorCaja.merge(nomCaja, monto, BigDecimal::add);
                }

                List<Map<String, Object>> evolucionDiaria = totalPorDia.entrySet().stream()
                                .sorted(Map.Entry.comparingByKey())
                                .map(e -> Map.<String, Object>of(
                                                "dia", e.getKey().toString(),
                                                "total", e.getValue(),
                                                "aperturas", aperturasPorDia.getOrDefault(e.getKey(), 0)))
                                .toList();

                List<Map<String, Object>> cajasResumen = aperturasPorCaja.entrySet().stream()
                                .map(e -> Map.<String, Object>of(
                                                "caja", e.getKey(),
                                                "aperturas", e.getValue(),
                                                "total", totalPorCaja.getOrDefault(e.getKey(), BigDecimal.ZERO)))
                                .toList();

                return ResponseEntity.ok(Map.of(
                                "evolucionDiaria", evolucionDiaria,
                                "cajasResumen", cajasResumen));
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/descuentos")
        public ResponseEntity<Map<String, Object>> reporteDescuentos() {
                List<Descuento> lista = descuentoRepository.findAll();
                List<Map<String, Object>> top = lista.stream()
                                .map(d -> Map.<String, Object>of(
                                                "nombre", d.getNombre() + " (" + d.getPorcentaje() + "%)",
                                                "usos", d.isEstado() ? 1 : 0,
                                                "descontado", BigDecimal.ZERO))
                                .toList();
                return ResponseEntity.ok(Map.of("topDescuentos", top));
        }

        @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR')")
        @GetMapping("/pedidos")
        public ResponseEntity<Map<String, Object>> reportePedidos(
                        @RequestParam(required = false) String inicio,
                        @RequestParam(required = false) String fin) {
                LocalDate dIni = parseDateParam(inicio);
                LocalDate dFin = parseDateParam(fin);

                List<Pedido> pedidos = pedidoRepository.findAll().stream()
                                .filter(p -> enRango(p.getFecha() != null ? p.getFecha().toLocalDate() : null, dIni,
                                                dFin))
                                .toList();

                Map<String, Integer> estadosMap = new LinkedHashMap<>();
                Map<String, Integer> entregasMap = new LinkedHashMap<>();
                Map<String, Integer> topProdMap = new LinkedHashMap<>();

                for (Pedido p : pedidos) {
                        estadosMap.merge(p.getEstado() != null ? p.getEstado().name() : "PENDIENTE", 1, Integer::sum);
                        entregasMap.merge(p.getTipoEntrega() != null ? p.getTipoEntrega() : "RECOJO", 1, Integer::sum);
                        if (p.getDetalles() != null) {
                                for (DetallePedido d : p.getDetalles()) {
                                        String nom = d.getProducto() != null ? d.getProducto().getNombre() : "Producto";
                                        topProdMap.merge(nom, d.getCantidad() != null ? d.getCantidad() : 0,
                                                        Integer::sum);
                                }
                        }
                }

                List<Map<String, Object>> estados = estadosMap.entrySet().stream()
                                .map(e -> Map.<String, Object>of("estado", e.getKey(), "cantidad", e.getValue()))
                                .toList();
                List<Map<String, Object>> tiposEntrega = entregasMap.entrySet().stream()
                                .map(e -> Map.<String, Object>of("tipo", e.getKey(), "cantidad", e.getValue()))
                                .toList();
                List<Map<String, Object>> topPedidos = topProdMap.entrySet().stream()
                                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                                .limit(10)
                                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "cantidad", e.getValue()))
                                .toList();

                return ResponseEntity.ok(Map.of(
                                "estados", estados,
                                "tiposEntrega", tiposEntrega,
                                "topPedidos", topPedidos));
        }

        private LocalDate parseDateParam(String s) {
                if (s == null || s.trim().isEmpty())
                        return null;
                try {
                        return LocalDate.parse(s.trim());
                } catch (Exception e) {
                        return null;
                }
        }

        private LocalDate parseFecha(String fechaStr) {
                if (fechaStr == null || fechaStr.trim().isEmpty())
                        return null;
                String clean = fechaStr.trim();
                try {
                        if (clean.length() >= 10)
                                return LocalDate.parse(clean.substring(0, 10));
                } catch (Exception ignored) {
                }
                return null;
        }

        private boolean enRango(LocalDate fecha, LocalDate inicio, LocalDate fin) {
                if (inicio == null && fin == null)
                        return true;
                if (fecha == null)
                        return false;
                if (inicio != null && fecha.isBefore(inicio))
                        return false;
                if (fin != null && fecha.isAfter(fin))
                        return false;
                return true;
        }

        private String nombreCliente(String nom, String ape, String rs) {
                String full = ((nom != null ? nom : "") + " " + (ape != null ? ape : "")).trim();
                return !full.isEmpty() ? full : (rs != null ? rs : "Cliente");
        }
}
