package com.charapita.sistema.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.venta;

public interface Iventaservice {
    Integer registrarventa(venta cabecera, List<detalleventa> carrito, List<VentaPago> pagos, Integer idDescuento);
    Map<String, Object> registrarVentaCompleta(venta cabecera, List<detalleventa> carrito, List<VentaPago> pagos, Integer idDescuento, TipoComprobanteDoc tipoDoc, String documentoReceptor, String razonSocialReceptor);
    void anularVenta(Integer idVenta, String motivo, Integer idUsuario);
    List<venta> listarTodas();
    Optional<venta> buscarPorId(Integer idventa);
    Map<String, Object> obtenerDetallesVenta(Integer idventa);
    Page<Map<String, Object>> obtenerHistorialPaginado(String fechaInicio, String fechaFin, EstadoVenta estado, String nroPedido, Pageable pageable);
}
