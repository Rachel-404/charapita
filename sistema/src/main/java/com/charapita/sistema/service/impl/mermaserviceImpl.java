package com.charapita.sistema.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.merma;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.mermaRepository;
import com.charapita.sistema.service.ImermaService;

@Service
public class mermaserviceImpl implements ImermaService {
    private final mermaRepository mermaRepository;
    private final inventarioRepository inventarioRepository;

    public mermaserviceImpl(mermaRepository mermaRepository, inventarioRepository inventarioRepository) {
        this.mermaRepository = mermaRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @Override
    public List<merma> listarTodas() {
        return mermaRepository.findAll();
    }

    @Override
    public Optional<merma> buscarPorId(Integer id) {
        return mermaRepository.findById(id);
    }

    @Override
    @Transactional
    public merma guardar(merma merma) {
        if (merma.getProducto() == null || merma.getCantidad() == null || merma.getCantidad() <= 0) {
            throw new IllegalArgumentException(
                    "Producto y cantidad mayor a cero son obligatorios para registrar una merma.");
        }
        // Validar stock disponible; el descuento real lo ejecuta TRG_Restar_Stock_Merma al insertar en merma
        var inv = inventarioRepository.findByProductoIdproducto(merma.getProducto().getIdproducto())
                .orElseThrow(() -> new IllegalStateException("El producto no tiene registro en inventario."));
        int stockDisponible = inv.getStockactual() != null ? inv.getStockactual() : 0;
        if (stockDisponible < merma.getCantidad()) {
            throw new IllegalStateException(
                    "Stock insuficiente para registrar la merma de este producto (disponible: " + stockDisponible + ").");
        }
        if (merma.getFechahora() == null) {
            merma.setFechahora(LocalDateTime.now());
        }
        return mermaRepository.save(merma);
    }

    @Override
    public void desactivar(Integer id) {
        mermaRepository.deleteById(id);
    }
}
