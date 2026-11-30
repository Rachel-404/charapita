package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.tipocliente;

public interface ItipoclienteService {
    List<tipocliente> listarTodos();
    Optional<tipocliente> buscarPorId(Integer id);
    tipocliente guardar(tipocliente tipocliente);
    void desactivar(Integer id);
}
