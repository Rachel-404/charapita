package com.charapita.sistema.service;

import java.util.List;

import com.charapita.sistema.entity.presentacion;

public interface IpresentacionService {
    List<presentacion> listarTodas();
    presentacion buscarPorId(Integer id);
    presentacion guardar(presentacion presentacion);
    void desactivar(Integer id);
}
