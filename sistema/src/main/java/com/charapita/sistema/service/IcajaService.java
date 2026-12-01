package com.charapita.sistema.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.usuario;

public interface IcajaService {
    List<caja> listarcajas();

    List<Map<String, Object>> listarDisponibilidadCajas();

    List<movimientocaja> listarMovimientos();

    movimientocaja abrircaja(Integer idcaja, Integer idUsuario, Double montoInicial);

    Map<String, Object> cerrarcaja(Integer idMovimiento, Double montoFinal, usuario usuarioActual);

    Optional<movimientocaja> buscarMovimientoActivoPorUsuario(Integer idUsuario);

    Optional<movimientocaja> buscarMovimientoActivoOperativo(usuario user);

    Map<String, Object> obtenerResumenActivoPorUsuario(Integer idUsuario);

    caja crearCaja(caja entidad);

    caja actualizarCaja(Integer id, caja datos);

    caja cambiarEstadoCaja(Integer id, boolean activo);
}
