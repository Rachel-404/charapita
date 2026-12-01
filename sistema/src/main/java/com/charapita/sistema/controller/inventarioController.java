package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.config.AuthenticatedUserProvider;
import com.charapita.sistema.entity.AuditoriaInventario;
import com.charapita.sistema.entity.TipoAjuste;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.service.IinventarioService;
import com.charapita.sistema.service.IproductoService;

@RestController
@RequestMapping("/api/inventarios")
public class inventarioController {

    private final IinventarioService service;
    private final AuthenticatedUserProvider authProvider;
    private final IproductoService productoService;

    public inventarioController(IinventarioService service, AuthenticatedUserProvider authProvider,
            IproductoService productoService) {
        this.service = service;
        this.authProvider = authProvider;
        this.productoService = productoService;
    }

    public static class AjusteRequest {
        public Integer idInventario;
        public Integer idUsuario;
        public TipoAjuste tipoAjuste;
        public Integer cantidad;
        public String motivo;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<inventario>> listarTodas() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO', 'CONTADOR')")
    @GetMapping("/alertas")
    public ResponseEntity<List<Map<String, Object>>> listarAlertasStock() {
        return ResponseEntity.ok(productoService.listarAlertasStock());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping("/{id}")
    public ResponseEntity<inventario> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO')")
    @PostMapping
    public ResponseEntity<inventario> guardar(@RequestBody inventario entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping("/ajuste")
    public ResponseEntity<AuditoriaInventario> ajustarStock(
            @RequestBody AjusteRequest request,
            Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        AuditoriaInventario auditoria = service.ajustarStock(
                request.idInventario,
                currentUser.getIdusuario(),
                request.tipoAjuste,
                request.cantidad,
                request.motivo
        );
        return ResponseEntity.ok(auditoria);
    }
}
