package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.AuditoriaInventario;
import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.inventario;
import com.charapita.sistema.entity.merma;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.entity.vwcatalogoproductos;
import com.charapita.sistema.repository.AuditoriaInventarioRepository;
import com.charapita.sistema.repository.detalleingresoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.mermaRepository;
import com.charapita.sistema.repository.productoRepository;
import com.charapita.sistema.repository.vwcatalogoproductosRepository;
import com.charapita.sistema.service.IproductoService;

@Service
public class productoserviceImpl implements IproductoService {

    private final productoRepository productoRepository;
    private final vwcatalogoproductosRepository catalogoRepository;
    private final inventarioRepository inventarioRepository;
    private final AuditoriaInventarioRepository auditoriaRepository;
    private final detalleingresoRepository detalleingresoRepository;
    private final mermaRepository mermaRepository;
    private final detalleventaRepository detalleventaRepository;

    public productoserviceImpl(
            productoRepository productoRepository,
            vwcatalogoproductosRepository catalogoRepository,
            inventarioRepository inventarioRepository,
            AuditoriaInventarioRepository auditoriaRepository,
            detalleingresoRepository detalleingresoRepository,
            mermaRepository mermaRepository,
            detalleventaRepository detalleventaRepository) {
        this.productoRepository = productoRepository;
        this.catalogoRepository = catalogoRepository;
        this.inventarioRepository = inventarioRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.detalleingresoRepository = detalleingresoRepository;
        this.mermaRepository = mermaRepository;
        this.detalleventaRepository = detalleventaRepository;
    }

    @Override
    public List<producto> listarTodos() {
        return productoRepository.findAll();
    }

    @Override
    public Optional<producto> buscarPorId(Integer id) {
        return productoRepository.findById(id);
    }

    @Override
    @Transactional
    public producto guardar(producto prod, Integer stockInicial, Integer stockMinimo) {
        if (prod.getSku() == null || prod.getSku().trim().isEmpty()) {
            throw new IllegalArgumentException("El SKU del producto es obligatorio.");
        }
        if (prod.getNombre() == null || prod.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        }
        if (prod.getPrecio() == null || prod.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio del producto debe ser mayor o igual a cero.");
        }
        prod.setNombre(prod.getNombre().trim());
        String sku = prod.getSku().trim().toUpperCase();
        prod.setSku(sku);
        Optional<producto> dup = productoRepository.findBySkuIgnoreCase(sku);
        if (dup.isPresent() && dup.get().getIdproducto() != prod.getIdproducto()) {
            throw new IllegalArgumentException("Ya existe un producto registrado con el SKU: " + sku);
        }
        boolean esNuevo = prod.getIdproducto() <= 0;
        producto guardado = productoRepository.save(prod);

        if (esNuevo) {
            inventario inv = new inventario();
            inv.setProducto(guardado);
            inv.setStockactual(stockInicial != null && stockInicial >= 0 ? stockInicial : 0);
            inv.setStockminimo(stockMinimo != null && stockMinimo >= 0 ? stockMinimo : 5);
            inventarioRepository.save(inv);
        } else if (stockMinimo != null && stockMinimo >= 0) {
            inventarioRepository.findByProductoIdproducto(guardado.getIdproducto()).ifPresent(inv -> {
                inv.setStockminimo(stockMinimo);
                inventarioRepository.save(inv);
            });
        }
        return guardado;
    }

    @Override
    public producto cambiarEstado(Integer idProducto, boolean activo) {
        producto p = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado con ID: " + idProducto));
        p.setEstado(activo);
        return productoRepository.save(p);
    }

    @Override
    public void desactivar(Integer idProducto) {
        cambiarEstado(idProducto, false);
    }

    @Override
    public List<vwcatalogoproductos> listarCatalogoParaVenta() {
        return catalogoRepository.findAll();
    }

    @Override
    public List<Map<String, Object>> listarAlertasStock() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (vwcatalogoproductos v : catalogoRepository.buscarAlertasStock()) {
            int stock = v.getStockactual() != null ? v.getStockactual() : 0;
            int minimo = v.getStockminimo() != null ? v.getStockminimo() : 0;
            String nivel = stock <= 0 ? "AGOTADO" : (stock <= minimo ? "CRITICO" : "BAJO");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idproducto", v.getIdproducto());
            item.put("sku", v.getSku());
            item.put("producto", v.getProducto());
            item.put("categoria", v.getCategoria());
            item.put("stockactual", stock);
            item.put("stockminimo", minimo);
            item.put("nivel", nivel);
            out.add(item);
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> obtenerHistorialProducto(Integer idproducto) {
        List<Map<String, Object>> eventos = new ArrayList<>();

        for (AuditoriaInventario a : auditoriaRepository
                .findByInventarioProductoIdproductoOrderByFechaDesc(idproducto)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fecha", a.getFecha() != null ? a.getFecha().toString() : "");
            item.put("tipo", "AJUSTE (" + a.getTipoAjuste() + ")");
            item.put("cantidad", a.getCantidad());
            item.put("responsable",
                    a.getUsuario() != null ? (a.getUsuario().getNombre() + " " + a.getUsuario().getApellido()).trim()
                            : "-");
            item.put("detalle", a.getMotivo());
            eventos.add(item);
        }

        for (detalleingreso di : detalleingresoRepository.findByProductoIdproducto(idproducto)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fecha", di.getFechaVencimiento() != null ? di.getFechaVencimiento() : "");
            item.put("tipo", "INGRESO");
            item.put("cantidad", di.getCantidad());
            item.put("responsable",
                    di.getIngresoproduccion() != null ? di.getIngresoproduccion().getNombre_responsable() : "-");
            item.put("detalle", "Lote " + di.getNroLote());
            eventos.add(item);
        }

        for (merma m : mermaRepository.findByProductoIdproductoOrderByFechahoraDesc(idproducto)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fecha", m.getFechahora() != null ? m.getFechahora().toString() : "");
            item.put("tipo", "MERMA");
            item.put("cantidad", m.getCantidad());
            item.put("responsable", "-");
            item.put("detalle", m.getMotivomerma() != null ? m.getMotivomerma().getDescripcion() : "Merma");
            eventos.add(item);
        }

        for (detalleventa dv : detalleventaRepository.buscarVentasActivasPorProducto(idproducto)) {
            if (dv.getVenta() == null)
                continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fecha", dv.getVenta().getFecha() != null ? dv.getVenta().getFecha() : "");
            item.put("tipo", "VENTA");
            item.put("cantidad", dv.getCantidad());
            item.put("responsable",
                    dv.getVenta().getUsuario() != null ? dv.getVenta().getUsuario().getNombre() : "-");
            item.put("detalle", "Venta " + (dv.getVenta().getNro_pedido() != null ? dv.getVenta().getNro_pedido()
                    : "#" + dv.getVenta().getIdventa()));
            eventos.add(item);
        }

        return eventos;
    }
}
