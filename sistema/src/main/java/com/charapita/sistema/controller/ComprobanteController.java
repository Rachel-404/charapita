package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.service.IComprobanteService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteController {

    private final IComprobanteService comprobanteService;
    private final ComprobanteElectronicoRepository comprobanteRepository;

    public ComprobanteController(
            IComprobanteService comprobanteService,
            ComprobanteElectronicoRepository comprobanteRepository) {
        this.comprobanteService = comprobanteService;
        this.comprobanteRepository = comprobanteRepository;
    }

    public static class EmitirComprobanteRequest {
        public Integer idVenta;
        public TipoComprobanteDoc tipo;
        public String documentoReceptor;
        public String razonSocialReceptor;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping("/emitir")
    public ResponseEntity<ComprobanteElectronico> emitir(@RequestBody EmitirComprobanteRequest request) {
        ComprobanteElectronico emitido = comprobanteService.emitir(
                request.idVenta,
                request.tipo,
                request.documentoReceptor,
                request.razonSocialReceptor
        );
        return ResponseEntity.ok(emitido);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'CONTADOR')")
    @GetMapping("/venta/{idVenta}")
    public ResponseEntity<List<ComprobanteElectronico>> buscarPorVenta(@PathVariable Integer idVenta) {
        return ResponseEntity.ok(comprobanteService.buscarPorVenta(idVenta));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO')")
    @GetMapping("/siguiente-correlativo")
    public ResponseEntity<Map<String, Object>> siguienteCorrelativo() {
        int nextBoleta = comprobanteRepository.findTopBySerieOrderByCorrelativoDesc("B001")
                .map(c -> c.getCorrelativo() + 1).orElse(1);
        int nextFactura = comprobanteRepository.findTopBySerieOrderByCorrelativoDesc("F001")
                .map(c -> c.getCorrelativo() + 1).orElse(1);
        return ResponseEntity.ok(Map.of("BOLETA", nextBoleta, "FACTURA", nextFactura));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO')")
    @PostMapping("/{id}/enviar-correo")
    public ResponseEntity<Map<String, Object>> enviarPorCorreo(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body) {
        String correo = body != null && body.get("correo") != null ? body.get("correo").trim() : "";
        if (!correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Ingrese un correo electrónico válido.");
        }
        comprobanteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado."));
        throw new IllegalStateException(
                "El servidor SMTP no está configurado en application.properties (spring.mail.host).");
    }
}
