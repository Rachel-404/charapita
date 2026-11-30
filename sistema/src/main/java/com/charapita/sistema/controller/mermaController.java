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

import com.charapita.sistema.entity.merma;
import com.charapita.sistema.service.ImermaService;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/mermas")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
public class mermaController {

    private final ImermaService service;

    public mermaController(ImermaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<merma>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<merma> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<merma> guardar(@RequestBody merma entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }
}