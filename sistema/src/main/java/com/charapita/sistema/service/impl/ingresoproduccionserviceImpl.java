package com.charapita.sistema.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.detalleingresoId;
import com.charapita.sistema.entity.ingresoproduccion;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.repository.detalleingresoRepository;
import com.charapita.sistema.repository.ingresoproduccionRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.service.IingresoproduccionService;

@Service
public class ingresoproduccionserviceImpl implements IingresoproduccionService {

    private final ingresoproduccionRepository ingresoproduccionRepository;
    private final detalleingresoRepository detalleingresoRepository;
    private final inventarioRepository inventarioRepository;
    private final productoRepository productoRepository;

    public ingresoproduccionserviceImpl(
            ingresoproduccionRepository ingresoproduccionRepository,
            detalleingresoRepository detalleingresoRepository,
            inventarioRepository inventarioRepository,
            productoRepository productoRepository) {
        this.ingresoproduccionRepository = ingresoproduccionRepository;
        this.detalleingresoRepository = detalleingresoRepository;
        this.inventarioRepository = inventarioRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional
    public void registrarIngreso(ingresoproduccion ingreso, List<detalleingreso> lotes) {
        if (ingreso == null) {
            throw new IllegalArgumentException("La cabecera del ingreso es obligatoria.");
        }
        if (lotes == null || lotes.isEmpty()) {
            throw new IllegalArgumentException("Debe incluir al menos un lote de producto.");
        }
        for (detalleingreso lote : lotes) {
            if (lote.getProducto() == null || lote.getCantidad() == null || lote.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cada lote debe indicar un producto y una cantidad mayor a cero.");
            }
        }

        ingresoproduccion ingresoGuardado = ingresoproduccionRepository.save(ingreso);

        List<detalleingreso> lotesOrdenados = lotes.stream()
                .sorted(Comparator.comparingInt(l -> l.getProducto().getIdproducto()))
                .toList();

        for (detalleingreso lote : lotesOrdenados) {
            producto prod = productoRepository.findById(lote.getProducto().getIdproducto())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado: " + lote.getProducto().getIdproducto()));

            Optional<inventario> optInv = inventarioRepository.findByProductoIdproductoForUpdate(prod.getIdproducto());
            if (optInv.isPresent()) {
                inventario inv = optInv.get();
                int actual = inv.getStockactual() != null ? inv.getStockactual() : 0;
                inv.setStockactual(actual + lote.getCantidad());
                inventarioRepository.save(inv);
            } else {
                inventario inv = new inventario();
                inv.setProducto(prod);
                inv.setStockactual(lote.getCantidad());
                inv.setStockminimo(5);
                inventarioRepository.save(inv);
            }

            lote.setProducto(prod);
            lote.setIngresoproduccion(ingresoGuardado);
            lote.setId(new detalleingresoId(ingresoGuardado.getIdingreso(), prod.getIdproducto()));
            detalleingresoRepository.save(lote);
        }
    }

    @Override
    public List<ingresoproduccion> listarTodos() {
        return ingresoproduccionRepository.findAll();
    }

    @Override
    public Optional<ingresoproduccion> buscarPorId(Integer id) {
        return ingresoproduccionRepository.findById(id);
    }

    @Override
    public ingresoproduccion guardar(ingresoproduccion ingreso) {
        return ingresoproduccionRepository.save(ingreso);
    }
}
