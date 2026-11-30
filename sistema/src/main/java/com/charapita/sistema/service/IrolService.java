package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.rol;

public interface IrolService {
    List<rol> listarTodos();
    Optional<rol> buscarPorId(Integer id);
    rol guardar(rol rol);
    void desactivar(Integer id);
}