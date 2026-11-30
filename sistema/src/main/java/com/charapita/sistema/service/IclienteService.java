package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.cliente;

public interface IclienteService {
    List<cliente> listarTodos();
    Optional<cliente> buscarPorId(Integer id);
    List<cliente> buscar(String query);
    cliente guardar(cliente cliente);
    cliente actualizar(Integer id, cliente datos);
    cliente cambiarEstado(Integer id, boolean activo);
    void desactivar(Integer id);
}
