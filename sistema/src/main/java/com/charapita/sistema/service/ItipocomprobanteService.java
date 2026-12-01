package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.tipocomprobante;

public interface ItipocomprobanteService {
    List<tipocomprobante> listarTodos();
    Optional<tipocomprobante> buscarPorId(Integer id);
    tipocomprobante guardar(tipocomprobante tipocomprobante);
    tipocomprobante actualizar(Integer id, tipocomprobante datos);
    tipocomprobante cambiarEstado(Integer id, boolean activo);
}
