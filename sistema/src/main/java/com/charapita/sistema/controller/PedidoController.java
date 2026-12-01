package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.config.AuthenticatedUserProvider;
import com.charapita.sistema.entity.DetallePedido;
import com.charapita.sistema.entity.EstadoPedido;
import com.charapita.sistema.entity.Pedido;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.service.IPedidoService;

@RestController
@RequestMapping("/api/pedidos")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO', 'CONTADOR')")
public class PedidoController {

    private final IPedidoService pedidoService;
    private final AuthenticatedUserProvider authProvider;

    public PedidoController(IPedidoService pedidoService, AuthenticatedUserProvider authProvider) {
        this.pedidoService = pedidoService;
        this.authProvider = authProvider;
    }

    @GetMapping
    public ResponseEntity<List<Pedido>> listarTodos() {
        return ResponseEntity.ok(pedidoService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> buscarPorId(@PathVariable Integer id) {
        return pedidoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping
    public ResponseEntity<Pedido> crear(@RequestBody Pedido pedido, Authentication authentication) {
        usuario currentUser = authProvider.getCurrentUser(authentication);
        pedido.setUsuario(currentUser);
        return ResponseEntity.ok(pedidoService.crear(pedido));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PutMapping("/{id}/productos")
    public ResponseEntity<Pedido> editarProductos(@PathVariable Integer id, @RequestBody List<DetallePedido> detalles) {
        return ResponseEntity.ok(pedidoService.editarProductos(id, detalles));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<Pedido> cambiarEstado(
            @PathVariable Integer id,
            @RequestParam(required = false) EstadoPedido estado,
            @RequestParam(required = false) String estadoPago,
            @RequestParam(required = false) String trackingCode,
            @RequestParam(required = false) String motivo) {
        return ResponseEntity.ok(pedidoService.cambiarEstado(id, estado, estadoPago, trackingCode, motivo));
    }
}
