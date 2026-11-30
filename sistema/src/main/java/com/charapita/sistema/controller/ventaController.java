package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.service.Iventaservice;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/ventas")
public class ventaController {

    private final Iventaservice ventaService;

    public ventaController(Iventaservice ventaService) {
        this.ventaService = ventaService;
    }

    public static class VentaRequest {
        public venta cabecera;
        public List<detalleventa> carrito;
        public List<VentaPago> pagos;
        public Integer idDescuento;
    }

    public static class AnulacionRequest {
        public String motivo;
        public Integer idUsuario;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping
    public ResponseEntity<Map<String, Object>> registrarVenta(@RequestBody VentaRequest request) {
        Integer idventa = ventaService.registrarventa(
                request.cabecera, request.carrito, request.pagos, request.idDescuento);
        return ResponseEntity.ok(Map.of(
                "idventa", idventa,
                "message", "Venta registrada con éxito"));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    @PostMapping("/{id}/anular")
    public ResponseEntity<Map<String, Object>> anularVenta(@PathVariable Integer id,
            @RequestBody AnulacionRequest request) {
        String motivo = request != null ? request.motivo : null;
        Integer idUsuario = request != null ? request.idUsuario : null;
        ventaService.anularVenta(id, motivo, idUsuario);
        return ResponseEntity.ok(Map.of("message", "Venta anulada con éxito"));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<venta>> listarTodas() {
        return ResponseEntity.ok(ventaService.listarTodas());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/{id}/detalles")
    public ResponseEntity<Map<String, Object>> obtenerDetalles(@PathVariable Integer id) {
        return ResponseEntity.ok(ventaService.obtenerDetallesVenta(id));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/historial")
    public ResponseEntity<Page<venta>> obtenerHistorial(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin,
            @RequestParam(required = false) EstadoVenta estado,
            @RequestParam(required = false) String nroPedido,
            @PageableDefault(size = 20, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(
                ventaService.obtenerHistorialPaginado(fechaInicio, fechaFin, estado, nroPedido, pageable));
    }
}
