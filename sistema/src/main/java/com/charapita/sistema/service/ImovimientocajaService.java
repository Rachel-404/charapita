package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.movimientocaja;

public interface ImovimientocajaService {
    List<movimientocaja> listarTodos();
    movimientocaja guardar(movimientocaja movimientocaja);
    void desactivar(Integer id);
    Optional<movimientocaja> buscarPorId(Integer id);
    
}
