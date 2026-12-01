package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.motivomerma;

public interface ImotivomermaService {
    List<motivomerma> listarTodos();
    Optional<motivomerma> buscarPorId(Integer id);
    motivomerma guardar(motivomerma motivomerma);
    motivomerma actualizar(Integer id, motivomerma datos);
    motivomerma cambiarEstado(Integer id, boolean activo);
}
