package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.config.AuthenticatedUserProvider;
import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.service.IcajaService;

@RestController
@RequestMapping("/api/caja")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
public class cajaController {

    private final IcajaService cajaService;
    private final AuthenticatedUserProvider authProvider;

    public cajaController(IcajaService cajaService, AuthenticatedUserProvider authProvider) {
        this.cajaService = cajaService;
        this.authProvider = authProvider;
    }

    @GetMapping
    public ResponseEntity<List<caja>> listarcajas() {
        return ResponseEntity.ok(cajaService.listarcajas());
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<List<Map<String, Object>>> listarDisponibilidadCajas() {
        return ResponseEntity.ok(cajaService.listarDisponibilidadCajas());
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping
    public ResponseEntity<caja> crearCaja(@RequestBody caja entidad) {
        return ResponseEntity.ok(cajaService.crearCaja(entidad));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PutMapping("/{id}")
    public ResponseEntity<caja> actualizarCaja(@PathVariable Integer id, @RequestBody caja datos) {
        return ResponseEntity.ok(cajaService.actualizarCaja(id, datos));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<caja> cambiarEstadoCaja(@PathVariable Integer id, @RequestParam boolean activo) {
        return ResponseEntity.ok(cajaService.cambiarEstadoCaja(id, activo));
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

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping("/abrir")
    public ResponseEntity<movimientocaja> abrirCaja(
            @RequestBody AperturaRequest req,
            Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        return ResponseEntity.ok(cajaService.abrircaja(req.idcaja, currentUser.getIdusuario(), req.montoInicial));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping("/cerrar")
    public ResponseEntity<Map<String, Object>> cerrarCaja(
            @RequestBody CierreRequest req,
            Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        return ResponseEntity.ok(cajaService.cerrarcaja(req.idMovimiento, req.montoFinal, currentUser));
    }

    @GetMapping("/movimientos/activo/{idUsuario}")
    public ResponseEntity<?> buscarTurnoActivo(
            @PathVariable Integer idUsuario,
            @RequestParam(defaultValue = "false") boolean operativo,
            Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        if (operativo) {
            return cajaService.buscarMovimientoActivoOperativo(currentUser)
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        }
        Integer targetId = resolverUsuarioObjetivo(idUsuario, currentUser);
        return cajaService.buscarMovimientoActivoPorUsuario(targetId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/resumen-activo/{idUsuario}")
    public ResponseEntity<Map<String, Object>> obtenerResumenActivo(
            @PathVariable Integer idUsuario,
            Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        Integer targetId = resolverUsuarioObjetivo(idUsuario, currentUser);
        return ResponseEntity.ok(cajaService.obtenerResumenActivoPorUsuario(targetId));
    }

    private Integer resolverUsuarioObjetivo(Integer idSolicitado, usuario currentUser) {
        if (idSolicitado == null || idSolicitado == currentUser.getIdusuario()) {
            return currentUser.getIdusuario();
        }
        if (authProvider.hasAnyRole(currentUser, "ADMINISTRADOR", "SUPERVISOR")) {
            return idSolicitado;
        }
        throw new AccessDeniedException("No tiene permisos para consultar el turno de caja de otro usuario.");
    }
}
