package com.charapita.sistema.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.merma;
import com.charapita.sistema.entity.motivomerma;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.mermaRepository;
import com.charapita.sistema.repository.motivomermaRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.service.ImermaService;

@Service
public class mermaserviceImpl implements ImermaService {
    private final mermaRepository mermaRepository;
    private final inventarioRepository inventarioRepository;
    private final productoRepository productoRepository;
    private final motivomermaRepository motivomermaRepository;

    public mermaserviceImpl(
            mermaRepository mermaRepository,
            inventarioRepository inventarioRepository,
            productoRepository productoRepository,
            motivomermaRepository motivomermaRepository) {
        this.mermaRepository = mermaRepository;
        this.inventarioRepository = inventarioRepository;
        this.productoRepository = productoRepository;
        this.motivomermaRepository = motivomermaRepository;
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
        if (merma == null || merma.getProducto() == null || merma.getCantidad() == null || merma.getCantidad() <= 0) {
            throw new IllegalArgumentException(
                    "Producto y cantidad mayor a cero son obligatorios para registrar una merma.");
        }
        if (merma.getMotivomerma() == null || merma.getMotivomerma().getIdmotivo() <= 0) {
            throw new IllegalArgumentException("El motivo de merma es obligatorio.");
        }

        producto prod = productoRepository.findById(merma.getProducto().getIdproducto())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Producto no encontrado: " + merma.getProducto().getIdproducto()));
        motivomerma motivo = motivomermaRepository.findById(merma.getMotivomerma().getIdmotivo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Motivo de merma no encontrado: " + merma.getMotivomerma().getIdmotivo()));

        inventario inv = inventarioRepository.findByProductoIdproductoForUpdate(prod.getIdproducto())
                .orElseThrow(() -> new IllegalStateException("El producto no tiene registro en inventario."));
        int stockDisponible = inv.getStockactual() != null ? inv.getStockactual() : 0;
        if (stockDisponible < merma.getCantidad()) {
            throw new IllegalStateException(
                    "Stock insuficiente para registrar la merma de este producto (disponible: " + stockDisponible + ").");
        }

        inv.setStockactual(stockDisponible - merma.getCantidad());
        inventarioRepository.save(inv);

        merma.setProducto(prod);
        merma.setMotivomerma(motivo);
        if (merma.getFechahora() == null) {
            merma.setFechahora(LocalDateTime.now());
        }
        return mermaRepository.save(merma);
    }
}
