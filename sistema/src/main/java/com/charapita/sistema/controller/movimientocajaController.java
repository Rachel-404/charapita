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

import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.service.ImovimientocajaService;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/movimientocajas")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'CONTADOR')")
public class movimientocajaController {

    private final ImovimientocajaService service;

    public movimientocajaController(ImovimientocajaService service) { 
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<movimientocaja>> listarTodas() { 
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<movimientocaja> buscarPorId(@PathVariable Integer id) { 
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<movimientocaja> guardar(@RequestBody movimientocaja entidad) { 
        return ResponseEntity.ok(service.guardar(entidad));
    }
}