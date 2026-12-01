package com.charapita.sistema.controller;

import java.util.List;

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

import com.charapita.sistema.entity.presentacion;
import com.charapita.sistema.service.IpresentacionService;

@RestController
@RequestMapping("/api/presentacion")
public class presentacionController {

    private final IpresentacionService service;

    public presentacionController(IpresentacionService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<presentacion>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @GetMapping("/{id}")
    public ResponseEntity<presentacion> buscarPorId(@PathVariable Integer id) {
        presentacion entidad = service.buscarPorId(id);
        return entidad != null
                ? ResponseEntity.ok(entidad)
                : ResponseEntity.notFound().build();
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PostMapping
    public ResponseEntity<presentacion> guardar(@RequestBody presentacion entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PutMapping("/{id}")
    public ResponseEntity<presentacion> actualizar(@PathVariable Integer id, @RequestBody presentacion datos) {
        return ResponseEntity.ok(service.actualizar(id, datos));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<presentacion> cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        return ResponseEntity.ok(service.cambiarEstado(id, activo));
    }
}
