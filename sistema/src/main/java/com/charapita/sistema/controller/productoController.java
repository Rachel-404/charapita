package com.charapita.sistema.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.producto;
import com.charapita.sistema.service.IproductoService;

@RestController
@RequestMapping("/api/productos")
public class productoController {

    private final IproductoService productoService;

    public productoController(IproductoService productoService) {
        this.productoService = productoService;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO', 'CONTADOR')")
    @GetMapping
    public ResponseEntity<List<producto>> listarTodos() {
        return ResponseEntity.ok(productoService.listarTodos());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO', 'CONTADOR')")
    @GetMapping("/catalogo")
    public ResponseEntity<?> listarCatalogoVentas() {
        return ResponseEntity.ok(productoService.listarCatalogoParaVenta());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @GetMapping("/{id}/historial")
    public ResponseEntity<List<Map<String, Object>>> obtenerHistorial(@PathVariable Integer id) {
        return ResponseEntity.ok(productoService.obtenerHistorialProducto(id));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping
    public ResponseEntity<producto> guardar(
            @RequestBody producto producto,
            @RequestParam(required = false) Integer stockInicial,
            @RequestParam(required = false) Integer stockMinimo) {
        producto.setIdproducto(0);
        return ResponseEntity.ok(productoService.guardar(producto, stockInicial, stockMinimo));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR')")
    @PutMapping("/{id}")
    public ResponseEntity<producto> actualizar(
            @PathVariable Integer id,
            @RequestBody producto producto,
            @RequestParam(required = false) Integer stockMinimo) {
        productoService.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado con ID: " + id));
        producto.setIdproducto(id);
        return ResponseEntity.ok(productoService.guardar(producto, null, stockMinimo));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<producto> cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        return ResponseEntity.ok(productoService.cambiarEstado(id, activo));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Integer id) {
        productoService.desactivar(id);
        return ResponseEntity.ok().build();
    }
}
