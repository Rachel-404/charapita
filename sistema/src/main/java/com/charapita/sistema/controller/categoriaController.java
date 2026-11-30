package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping; // <--- Cambiar aquí
import org.springframework.web.bind.annotation.PathVariable; // <--- Cambiar aquí
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.categoria;
import com.charapita.sistema.service.IcategoriaService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/categorias") // <--- Cambiar ruta aquí
public class categoriaController { // <--- Cambiar aquí

    private final IcategoriaService service; // <--- Cambiar aquí

    public categoriaController(IcategoriaService service) { // <--- Cambiar aquí
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<categoria>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @GetMapping("/{id}")
    public ResponseEntity<categoria> buscarPorId(@PathVariable Integer id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PostMapping
    public ResponseEntity<categoria> guardar(@RequestBody categoria entidad) {
        return ResponseEntity.ok(service.guardar(entidad));
    }
}