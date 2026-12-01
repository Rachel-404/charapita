package com.charapita.sistema.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.charapita.sistema.entity.producto;
import com.charapita.sistema.entity.vwcatalogoproductos;

public interface IproductoService {
    List<producto> listarTodos();
    Optional<producto> buscarPorId(Integer idproducto);
    producto guardar(producto producto, Integer stockInicial, Integer stockMinimo);
    producto cambiarEstado(Integer idproducto, boolean activo);
    void desactivar(Integer idproducto);
    List<vwcatalogoproductos> listarCatalogoParaVenta();
    List<Map<String, Object>> obtenerHistorialProducto(Integer idproducto);
    List<Map<String, Object>> listarAlertasStock();
}
