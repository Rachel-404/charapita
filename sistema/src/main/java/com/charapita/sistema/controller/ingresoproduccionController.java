package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.ingresoproduccion;
import com.charapita.sistema.service.IingresoproduccionService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/ingresos")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
public class ingresoproduccionController {

    private final IingresoproduccionService ingresoService;

    public ingresoproduccionController(IingresoproduccionService ingresoService) {
        this.ingresoService = ingresoService;
    }

    // --- CLASE AUXILIAR ---
    public static class IngresoRequest {
        public ingresoproduccion cabecera;
        public List<detalleingreso> lotes;
    }

    @PostMapping
    public ResponseEntity<String> registrarIngreso(@RequestBody IngresoRequest request) {
        ingresoService.registrarIngreso(request.cabecera, request.lotes);
        return ResponseEntity.ok("Ingreso de producción registrado");
    }

    @GetMapping
    public ResponseEntity<List<ingresoproduccion>> listarTodos() {
        return ResponseEntity.ok(ingresoService.listarTodos());
    }
}