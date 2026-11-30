package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.AuditoriaInventario;
import com.charapita.sistema.entity.TipoAjuste;
import com.charapita.sistema.entity.inventario;

public interface IinventarioService {
    List<inventario> listarTodos();
    Optional<inventario> buscarPorId(Integer id);
    inventario guardar(inventario inventario);
    void desactivar(Integer id);
    AuditoriaInventario ajustarStock(Integer idInventario, Integer idUsuario, TipoAjuste tipoAjuste, Integer cantidad, String motivo);
}
