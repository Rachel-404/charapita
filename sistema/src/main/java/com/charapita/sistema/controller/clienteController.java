package com.charapita.sistema.controller;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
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
import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IclienteService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
public class clienteController {

    private final IclienteService service;
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final ComprobanteElectronicoRepository comprobanteRepository;

    public clienteController(
            IclienteService service,
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            ComprobanteElectronicoRepository comprobanteRepository) {
        this.service = service;
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.comprobanteRepository = comprobanteRepository;
    }

    @GetMapping
    public ResponseEntity<List<cliente>> listarTodas() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<cliente>> buscar(@RequestParam(name = "q", required = false) String q) {
        return ResponseEntity.ok(service.buscar(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<cliente> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/historial")
    public ResponseEntity<List<Map<String, Object>>> historialPorCliente(@PathVariable Integer id) {
        List<venta> ventas = ventaRepository.findByClienteIdclienteOrderByIdventaDesc(id);
        List<Map<String, Object>> historial = ventas.stream().map(v -> {
            BigDecimal total = detalleventaRepository.findByVentaIdventa(v.getIdventa()).stream()
                    .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            List<ComprobanteElectronico> comps = comprobanteRepository.findByVentaIdventa(v.getIdventa());
            ComprobanteElectronico comp = comps.isEmpty() ? null : comps.get(0);
            String nroComp = comp != null
                    ? comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo())
                    : (v.getNro_pedido() != null ? v.getNro_pedido() : "V-" + v.getIdventa());
            String tipoDoc = comp != null
                    ? comp.getTipo().name()
                    : (v.getTipocomprobante() != null ? v.getTipocomprobante().getNombre() : "Boleta");

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idventa", v.getIdventa());
            item.put("fecha", v.getFecha());
            item.put("comprobante", nroComp);
            item.put("tipoDoc", tipoDoc);
            item.put("total", total);
            item.put("metodoPago", v.getMetodopago() != null ? v.getMetodopago().getNombre() : "-");
            item.put("vendedor", v.getUsuario() != null ? (v.getUsuario().getNombre() + " " + v.getUsuario().getApellido()).trim() : "-");
            item.put("estado", v.getEstadoVenta() == EstadoVenta.ANULADA || !v.isEstado() ? "Anulada" : "Completada");
            return item;
        }).toList();
        return ResponseEntity.ok(historial);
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
