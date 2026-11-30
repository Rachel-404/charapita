package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.ingresoproduccion;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.repository.detalleingresoRepository;
import com.charapita.sistema.repository.ingresoproduccionRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.service.IingresoproduccionService;

@Service
public class ingresoproduccionserviceImpl implements IingresoproduccionService {

    private final ingresoproduccionRepository ingresoproduccionRepository;
    private final detalleingresoRepository detalleingresoRepository;
    private final inventarioRepository inventarioRepository;

    public ingresoproduccionserviceImpl(
            ingresoproduccionRepository ingresoproduccionRepository,
            detalleingresoRepository detalleingresoRepository,
            inventarioRepository inventarioRepository) {
        this.ingresoproduccionRepository = ingresoproduccionRepository;
        this.detalleingresoRepository = detalleingresoRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @Override
    @Transactional
    public void registrarIngreso(ingresoproduccion ingreso, List<detalleingreso> lotes) {
        if (lotes == null || lotes.isEmpty()) {
            throw new IllegalArgumentException("Debe incluir al menos un lote de producto.");
        }
        ingresoproduccion ingresoGuardado = ingresoproduccionRepository.save(ingreso);

        for (detalleingreso lote : lotes) {
            if (lote.getProducto() == null || lote.getCantidad() == null || lote.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cada lote debe indicar un producto y una cantidad mayor a cero.");
            }
            // Asegurar fila de inventario antes del INSERT para que TRG_Sumar_Stock_Ingreso sume una sola vez
            if (inventarioRepository.findByProductoIdproducto(lote.getProducto().getIdproducto()).isEmpty()) {
                inventario inv = new inventario();
                inv.setProducto(lote.getProducto());
                inv.setStockactual(0);
                inv.setStockminimo(5);
                inventarioRepository.save(inv);
            }
            lote.setIngresoproduccion(ingresoGuardado);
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

    @Override
    public void desactivar(Integer id) {
        ingresoproduccionRepository.deleteById(id);
    }
}
