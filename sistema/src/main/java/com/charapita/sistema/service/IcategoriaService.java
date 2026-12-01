package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.categoria;

public interface IcategoriaService {
    List<categoria> listarTodas();
    Optional<categoria> buscarPorId(Integer id);
    categoria guardar(categoria categoria);
    categoria actualizar(Integer id, categoria datos);
    categoria cambiarEstado(Integer id, boolean activo);
}
