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

import com.charapita.sistema.entity.rol;
import com.charapita.sistema.service.IrolService;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/rols")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class rolController {

    private final IrolService service;

    public rolController(IrolService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<rol>> listarTodas() {
        return ResponseEntity.ok(service. listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<rol> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<rol> guardar(@RequestBody rol entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }
}