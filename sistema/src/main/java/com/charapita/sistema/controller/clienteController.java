package com.charapita.sistema.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IclienteService;

@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
public class clienteController {

    private final IclienteService service;
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final ComprobanteElectronicoRepository comprobanteRepository;
    private final VentaPagoRepository ventaPagoRepository;

    public clienteController(
            IclienteService service,
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            ComprobanteElectronicoRepository comprobanteRepository,
            VentaPagoRepository ventaPagoRepository) {
        this.service = service;
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.comprobanteRepository = comprobanteRepository;
        this.ventaPagoRepository = ventaPagoRepository;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listarTodas() {
        return ResponseEntity.ok(enriquecerClientesConResumen(service.listarTodos()));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Map<String, Object>>> buscar(@RequestParam(name = "q", required = false) String q) {
        return ResponseEntity.ok(enriquecerClientesConResumen(service.buscar(q)));
    }

    private List<Map<String, Object>> enriquecerClientesConResumen(List<cliente> clientes) {
        if (clientes == null || clientes.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = clientes.stream().map(cliente::getIdcliente).toList();
        List<venta> ventasActivas = ventaRepository.buscarVentasActivasPorClientes(ids);

        List<Integer> legacyIds = ventasActivas.stream()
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

        Map<Integer, String> ultimaCompraPorCliente = new LinkedHashMap<>();
        Map<Integer, BigDecimal> totalConsumidoPorCliente = new LinkedHashMap<>();
        for (venta v : ventasActivas) {
            if (v.getCliente() == null) {
                continue;
            }
            Integer idCli = v.getCliente().getIdcliente();
            BigDecimal montoVenta = hasStoredNeto(v)
                    ? v.getTotalNeto().setScale(2, RoundingMode.HALF_UP)
                    : brutoLegacyPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO)
                            .subtract(v.getMontoDescuento() != null ? v.getMontoDescuento() : BigDecimal.ZERO)
                            .max(BigDecimal.ZERO)
                            .setScale(2, RoundingMode.HALF_UP);
            totalConsumidoPorCliente.merge(idCli, montoVenta, BigDecimal::add);

            if (v.getFecha() != null && !v.getFecha().isBlank()) {
                ultimaCompraPorCliente.merge(idCli, v.getFecha(), (a, b) -> a.compareTo(b) >= 0 ? a : b);
            }
        }

        return clientes.stream().map(c -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idcliente", c.getIdcliente());
            item.put("razonsocial", c.getRazonsocial());
            item.put("nombre", c.getNombre());
            item.put("apellido", c.getApellido());
            item.put("telefono", c.getTelefono());
            item.put("correo", c.getCorreo());
            item.put("nro_documento", c.getNro_documento());
            item.put("estado", c.isEstado());
            item.put("tipocliente", c.getTipocliente());
            item.put("ultimaCompra", ultimaCompraPorCliente.get(c.getIdcliente()));
            item.put("totalConsumido", totalConsumidoPorCliente.getOrDefault(c.getIdcliente(), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP));
            return item;
        }).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<cliente> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @GetMapping("/{id}/historial")
    public ResponseEntity<List<Map<String, Object>>> historialPorCliente(@PathVariable Integer id) {
        List<venta> ventas = ventaRepository.findByClienteIdclienteOrderByIdventaDesc(id);
        if (ventas.isEmpty()) {
            return ResponseEntity.ok(List.of());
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

        List<Map<String, Object>> historial = ventas.stream().map(v -> {
            BigDecimal total = hasStoredNeto(v)
                    ? v.getTotalNeto().setScale(2, RoundingMode.HALF_UP)
                    : brutoLegacyPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO)
                            .subtract(v.getMontoDescuento() != null ? v.getMontoDescuento() : BigDecimal.ZERO)
                            .max(BigDecimal.ZERO)
                            .setScale(2, RoundingMode.HALF_UP);

            ComprobanteElectronico comp = compPorVenta.get(v.getIdventa());
            String nroComp = comp != null
                    ? comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo())
                    : (v.getNro_pedido() != null ? v.getNro_pedido() : "V-" + v.getIdventa());
            String tipoDoc = comp != null
                    ? comp.getTipo().name()
                    : (v.getTipocomprobante() != null ? v.getTipocomprobante().getNombre() : "Boleta");

            List<VentaPago> pagos = pagosPorVenta.getOrDefault(v.getIdventa(), List.of());
            String metodoStr = pagos.size() > 1
                    ? "MIXTO"
                    : (!pagos.isEmpty() && pagos.get(0).getMetodopago() != null
                            ? pagos.get(0).getMetodopago().getNombre()
                            : (v.getMetodopago() != null ? v.getMetodopago().getNombre() : "-"));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idventa", v.getIdventa());
            item.put("fecha", v.getFecha());
            item.put("comprobante", nroComp);
            item.put("tipoDoc", tipoDoc);
            item.put("total", total);
            item.put("metodoPago", metodoStr);
            item.put("vendedor", v.getUsuario() != null ? (v.getUsuario().getNombre() + " " + v.getUsuario().getApellido()).trim() : "-");
            item.put("estado", v.getEstadoVenta() == EstadoVenta.ANULADA || !v.isEstado() ? "Anulada" : "Completada");
            return item;
        }).toList();
        return ResponseEntity.ok(historial);
    }

    private boolean hasStoredNeto(venta v) {
        boolean tieneDescuento = v.getMontoDescuento() != null
                && v.getMontoDescuento().compareTo(BigDecimal.ZERO) > 0;
        return v.getTotalNeto() != null
                && (v.getTotalNeto().compareTo(BigDecimal.ZERO) > 0 || tieneDescuento);
    }

    @PostMapping
    public ResponseEntity<cliente> guardar(@RequestBody cliente entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }

    @PutMapping("/{id}")
    public ResponseEntity<cliente> actualizar(@PathVariable Integer id, @RequestBody cliente datos) {
        return ResponseEntity.ok(service.actualizar(id, datos));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<cliente> cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        return ResponseEntity.ok(service.cambiarEstado(id, activo));
    }
}
