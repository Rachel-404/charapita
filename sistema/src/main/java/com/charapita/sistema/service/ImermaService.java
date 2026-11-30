package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.merma;

public interface ImermaService {
    List<merma> listarTodas();
    Optional<merma> buscarPorId(Integer id);
    merma guardar(merma merma);
    void desactivar(Integer id);

}
