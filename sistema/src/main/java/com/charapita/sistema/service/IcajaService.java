package com.charapita.sistema.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.movimientocaja;

public interface IcajaService {
    List<caja> listarcajas();

    caja guardarcaja(caja caja);

    List<movimientocaja> listarMovimientos();

    movimientocaja abrircaja(Integer idcaja, Integer idUsuario, Double montoInicial);

    Map<String, Object> cerrarcaja(Integer idMovimiento, Double montoFinal);

    Optional<movimientocaja> buscarMovimientoActivoPorUsuario(Integer idUsuario);

    Map<String, Object> obtenerResumenActivoPorUsuario(Integer idUsuario);
}
