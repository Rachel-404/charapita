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

import com.charapita.sistema.entity.metodopago;
import com.charapita.sistema.service.ImetodopagoService;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/metodopagos")
public class metodopagoController {

    private final ImetodopagoService service;

    public metodopagoController(ImetodopagoService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<metodopago>> listarTodas() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @GetMapping("/{id}")
    public ResponseEntity<metodopago> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping
    public ResponseEntity<metodopago> guardar(@RequestBody metodopago entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }
}