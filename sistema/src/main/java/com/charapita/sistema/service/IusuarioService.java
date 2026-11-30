package com.charapita.sistema.service;

import java.util.List;
import java.util.Optional;

import com.charapita.sistema.entity.usuario;

public interface IusuarioService {
    usuario login(String correo, String contrasena);
    List<usuario> listarTodos();
    Optional<usuario> buscarPorId(Integer idusuario);
    Optional<usuario> buscarPorCorreo(String correo);
    usuario guardar(usuario usuario);
    usuario actualizar(Integer id, usuario datos);
    void desactivar(Integer idusuario);
    boolean existePorCorreo(String correo);
    void actualizarEstado(Integer id, boolean estado);
}
