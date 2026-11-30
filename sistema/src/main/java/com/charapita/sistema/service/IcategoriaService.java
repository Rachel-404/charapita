package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.categoria;

public interface IcategoriaService {
    List<categoria> listarTodas();
    Optional<categoria> buscarPorId(Integer id);
    categoria guardar(categoria categoria);
    void desactivar(Integer id);
}
