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

import com.charapita.sistema.entity.motivomerma;
import com.charapita.sistema.service.ImotivomermaService;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/motivomermas")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
public class motivomermaController {

    private final ImotivomermaService service;

    public motivomermaController(ImotivomermaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<motivomerma>> listarTodas() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<motivomerma> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<motivomerma> guardar(@RequestBody motivomerma entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }
}