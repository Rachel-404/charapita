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

import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.service.IcajaService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/caja")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
public class cajaController {

    private final IcajaService cajaService;

    public cajaController(IcajaService cajaService) {
        this.cajaService = cajaService;
    }

    @GetMapping
    public ResponseEntity<List<caja>> listarcajas() {
        return ResponseEntity.ok(cajaService.listarcajas());
    }

    public static class AperturaRequest {
        public Integer idcaja;
        public Integer idusuario;
        public Double montoInicial;
    }

    public static class CierreRequest {
        public Integer idMovimiento;
        public Double montoFinal;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO')")
    @PostMapping("/abrir")
    public ResponseEntity<movimientocaja> abrirCaja(@RequestBody AperturaRequest req) {
        return ResponseEntity.ok(cajaService.abrircaja(req.idcaja, req.idusuario, req.montoInicial));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO')")
    @PostMapping("/cerrar")
    public ResponseEntity<Map<String, Object>> cerrarCaja(@RequestBody CierreRequest req) {
        return ResponseEntity.ok(cajaService.cerrarcaja(req.idMovimiento, req.montoFinal));
    }

    @GetMapping("/movimientos/activo/{idUsuario}")
    public ResponseEntity<?> buscarTurnoActivo(@PathVariable Integer idUsuario) {
        return cajaService.buscarMovimientoActivoPorUsuario(idUsuario)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/resumen-activo/{idUsuario}")
    public ResponseEntity<Map<String, Object>> obtenerResumenActivo(@PathVariable Integer idUsuario) {
        return ResponseEntity.ok(cajaService.obtenerResumenActivoPorUsuario(idUsuario));
    }
}
