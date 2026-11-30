package com.charapita.sistema.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.Descuento;
import com.charapita.sistema.repository.DescuentoRepository;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/descuentos")
public class DescuentoController {

    private final DescuentoRepository descuentoRepository;

    public DescuentoController(DescuentoRepository descuentoRepository) {
        this.descuentoRepository = descuentoRepository;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @GetMapping
    public ResponseEntity<List<Descuento>> listarTodos() {
        return ResponseEntity.ok(descuentoRepository.findAll());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @GetMapping("/activos")
    public ResponseEntity<List<Descuento>> listarActivos() {
        return ResponseEntity.ok(descuentoRepository.findByEstadoTrue());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    @PostMapping
    public ResponseEntity<Descuento> crear(@RequestBody Descuento d) {
        validarDescuento(d);
        return ResponseEntity.ok(descuentoRepository.save(d));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    @PutMapping("/{id}")
    public ResponseEntity<Descuento> actualizar(@PathVariable Integer id, @RequestBody Descuento datos) {
        validarDescuento(datos);
        Descuento existente = descuentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Descuento no encontrado"));
        existente.setNombre(datos.getNombre().trim());
        existente.setPorcentaje(datos.getPorcentaje());
        existente.setEstado(datos.isEstado());
        return ResponseEntity.ok(descuentoRepository.save(existente));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<Descuento> cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        Descuento existente = descuentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Descuento no encontrado"));
        existente.setEstado(activo);
        return ResponseEntity.ok(descuentoRepository.save(existente));
    }

    private void validarDescuento(Descuento d) {
        if (d.getNombre() == null || d.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del descuento es obligatorio.");
        }
        if (d.getPorcentaje() == null
                || d.getPorcentaje().compareTo(BigDecimal.ZERO) < 0
                || d.getPorcentaje().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("El porcentaje debe estar entre 0 y 100.");
        }
    }
}
