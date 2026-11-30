package com.charapita.sistema.service;

import java.util.List;

import com.charapita.sistema.entity.historial_acceso;

public interface IhistorialService {
    List<historial_acceso> listarTodoOrdenadoPorFecha();
}
