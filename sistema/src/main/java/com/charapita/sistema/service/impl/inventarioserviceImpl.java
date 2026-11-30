package com.charapita.sistema.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.AuditoriaInventario;
import com.charapita.sistema.entity.TipoAjuste;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.repository.AuditoriaInventarioRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.usuarioRepository;
import com.charapita.sistema.service.IinventarioService;

@Service
public class inventarioserviceImpl implements IinventarioService {
    private final inventarioRepository inventarioRepository;
    private final usuarioRepository usuarioRepository;
    private final AuditoriaInventarioRepository auditoriaInventarioRepository;

    public inventarioserviceImpl(
            inventarioRepository inventarioRepository,
            usuarioRepository usuarioRepository,
            AuditoriaInventarioRepository auditoriaInventarioRepository) {
        this.inventarioRepository = inventarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaInventarioRepository = auditoriaInventarioRepository;
    }

    @Override
    public List<inventario> listarTodos() {
        return inventarioRepository.findAll();
    }

    @Override
    public Optional<inventario> buscarPorId(Integer id) {
        return inventarioRepository.findById(id);
    }

    @Override
    public inventario guardar(inventario inventario) {
        return inventarioRepository.save(inventario);
    }

    @Override
    public void desactivar(Integer id) {
        inventarioRepository.deleteById(id);
    }

    @Override
    @Transactional
    public AuditoriaInventario ajustarStock(
            Integer idInventario,
            Integer idUsuario,
            TipoAjuste tipoAjuste,
            Integer cantidad,
            String motivo) {
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("El motivo del ajuste manual es obligatorio.");
        }
        if (tipoAjuste == null) {
            throw new IllegalArgumentException("El tipo de ajuste (INCREMENTO o DECREMENTO) es obligatorio.");
        }
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del ajuste debe ser mayor a cero.");
        }

        inventario inv = inventarioRepository.findById(idInventario)
                .orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado con ID: " + idInventario));
        usuario user = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario));

        int stockAnterior = inv.getStockactual() != null ? inv.getStockactual() : 0;
        int stockNuevo;

        if (tipoAjuste == TipoAjuste.INCREMENTO) {
            inventarioRepository.reponerStockAtomico(inv.getProducto().getIdproducto(), cantidad);
            stockNuevo = stockAnterior + cantidad;
        } else {
            int filas = inventarioRepository.descontarStockAtomico(inv.getProducto().getIdproducto(), cantidad);
            if (filas == 0) {
                throw new IllegalStateException("Stock insuficiente para realizar el decremento.");
            }
            stockNuevo = stockAnterior - cantidad;
        }

        AuditoriaInventario auditoria = new AuditoriaInventario();
        auditoria.setInventario(inv);
        auditoria.setUsuario(user);
        auditoria.setTipoAjuste(tipoAjuste);
        auditoria.setCantidad(cantidad);
        auditoria.setStockAnterior(stockAnterior);
        auditoria.setStockNuevo(stockNuevo);
        auditoria.setMotivo(motivo.trim());
        auditoria.setFecha(LocalDateTime.now());

        return auditoriaInventarioRepository.save(auditoria);
    }
}
