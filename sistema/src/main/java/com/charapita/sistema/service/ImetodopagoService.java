package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.metodopago;

public interface ImetodopagoService {
    List<metodopago> listarTodos();
    Optional<metodopago> buscarPorId(Integer id);
    metodopago guardar(metodopago metodopago);
    metodopago actualizar(Integer id, metodopago datos);
    metodopago cambiarEstado(Integer id, boolean activo);
}
