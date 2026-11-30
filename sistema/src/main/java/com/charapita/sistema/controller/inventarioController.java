package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.AuditoriaInventario;
import com.charapita.sistema.entity.TipoAjuste;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.service.IinventarioService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/inventarios")
public class inventarioController {

    private final IinventarioService service;

    public inventarioController(IinventarioService service) {
        this.service = service;
    }

    public static class AjusteRequest {
        public Integer idInventario;
        public Integer idUsuario;
        public TipoAjuste tipoAjuste;
        public Integer cantidad;
        public String motivo;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @GetMapping
    public ResponseEntity<List<inventario>> listarTodas() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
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
    public ResponseEntity<AuditoriaInventario> ajustarStock(@RequestBody AjusteRequest request) {
        AuditoriaInventario auditoria = service.ajustarStock(
                request.idInventario,
                request.idUsuario,
                request.tipoAjuste,
                request.cantidad,
                request.motivo
        );
        return ResponseEntity.ok(auditoria);
    }
}
