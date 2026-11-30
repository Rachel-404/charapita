package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.detalleingreso;
import com.charapita.sistema.entity.ingresoproduccion;

public interface IingresoproduccionService {
    
    // Guarda el responsable del ingreso y toda la lista de lotes/productos
    void registrarIngreso(ingresoproduccion ingreso, List<detalleingreso> lotes);
    void desactivar(Integer idIngreso);
    ingresoproduccion guardar(ingresoproduccion ingreso);
    
    // Consultas históricas
    List<ingresoproduccion> listarTodos();
    Optional<ingresoproduccion> buscarPorId(Integer idIngreso);
}