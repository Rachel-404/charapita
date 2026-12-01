package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.config.EmpresaProperties;
import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.service.IComprobanteService;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteController {

    private final IComprobanteService comprobanteService;
    private final ComprobanteElectronicoRepository comprobanteRepository;
    private final EmpresaProperties empresaProperties;

    public ComprobanteController(
            IComprobanteService comprobanteService,
            ComprobanteElectronicoRepository comprobanteRepository,
            EmpresaProperties empresaProperties) {
        this.comprobanteService = comprobanteService;
        this.comprobanteRepository = comprobanteRepository;
        this.empresaProperties = empresaProperties;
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

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/empresa")
    public ResponseEntity<Map<String, String>> obtenerDatosEmpresa() {
        return ResponseEntity.ok(empresaProperties.toMap());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @GetMapping("/siguiente-correlativo")
    public ResponseEntity<Map<String, Object>> siguienteCorrelativo() {
        int nextBoleta = comprobanteRepository.findTopBySerieOrderByCorrelativoDesc("B001")
                .map(c -> c.getCorrelativo() + 1).orElse(1);
        int nextFactura = comprobanteRepository.findTopBySerieOrderByCorrelativoDesc("F001")
                .map(c -> c.getCorrelativo() + 1).orElse(1);
        return ResponseEntity.ok(Map.of("BOLETA", nextBoleta, "FACTURA", nextFactura));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/{id}/xml")
    public ResponseEntity<byte[]> descargarXmlUbl(@PathVariable Integer id) {
        ComprobanteElectronico comp = comprobanteService.buscarPorId(id);
        byte[] xmlBytes = comprobanteService.generarXmlUbl(id);
        String tipoCodigo = comp.getTipo() == TipoComprobanteDoc.FACTURA ? "01" : "03";
        String filename = empresaProperties.getRuc() + "-" + tipoCodigo + "-"
                + comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo()) + ".xml";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlBytes);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> obtenerPdfA4(
            @PathVariable Integer id,
            @RequestParam(defaultValue = "false") boolean download) {
        ComprobanteElectronico comp = comprobanteService.buscarPorId(id);
        byte[] pdfBytes = comprobanteService.generarPdfA4(id);
        String filename = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo()) + ".pdf";
        String disp = (download ? "attachment" : "inline") + "; filename=\"" + filename + "\"";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @PostMapping("/{id}/enviar-correo")
    public ResponseEntity<Map<String, Object>> enviarPorCorreo(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body) {
        String correo = body != null && body.get("correo") != null ? body.get("correo").trim() : "";
        comprobanteService.enviarPorCorreo(id, correo);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Comprobante enviado correctamente a " + correo
        ));
    }
}
