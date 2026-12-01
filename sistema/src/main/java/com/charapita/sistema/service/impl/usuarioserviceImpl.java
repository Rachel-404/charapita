package com.charapita.sistema.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.historial_acceso;
import com.charapita.sistema.entity.rol;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.repository.historialaccesoRepository;
import com.charapita.sistema.repository.rolRepository;
import com.charapita.sistema.repository.usuarioRepository;
import com.charapita.sistema.service.IusuarioService;

@Service
public class usuarioserviceImpl implements IusuarioService {

    private final usuarioRepository usuarioRepository;
    private final historialaccesoRepository historialRepository;
    private final rolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public usuarioserviceImpl(
            usuarioRepository usuarioRepository,
            historialaccesoRepository historialRepository,
            rolRepository rolRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public usuario login(String correo, String contrasena) {
        if (correo == null || correo.trim().isEmpty() || contrasena == null || contrasena.isEmpty()) {
            throw new IllegalArgumentException("Credenciales inválidas");
        }

        Optional<usuario> usuarioOpt = usuarioRepository.findByCorreo(correo.trim());

        if (usuarioOpt.isPresent()) {
            usuario user = usuarioOpt.get();
            String storedPass = user.getContrasena();
            boolean esBcrypt = storedPass != null
                    && (storedPass.startsWith("$2a$") || storedPass.startsWith("$2b$") || storedPass.startsWith("$2y$"));

            boolean passwordValida = false;
            if (storedPass != null) {
                if (esBcrypt) {
                    passwordValida = passwordEncoder.matches(contrasena, storedPass);
                } else if (contrasena.equals(storedPass)) {
                    passwordValida = true;
                    user.setContrasena(passwordEncoder.encode(contrasena));
                }
            }

            if (passwordValida) {
                if (user.getEstado() == null || user.getEstado() == 0 || Boolean.TRUE.equals(user.getEliminado())) {
                    throw new IllegalStateException(
                            "Cuenta inhabilitada o eliminada. Comuníquese con soporte técnico.");
                }
                if (user.getRol() == null || !user.getRol().isEstado()) {
                    throw new IllegalStateException(
                            "El rol asignado a su cuenta se encuentra deshabilitado. Comuníquese con el Administrador.");
                }

                user.setUltimoAcceso(LocalDateTime.now());
                usuarioRepository.save(user);

                historial_acceso nuevoAcceso = new historial_acceso(user, "Web Browser");
                historialRepository.save(nuevoAcceso);

                return user;
            }
        }

        throw new IllegalArgumentException("Credenciales inválidas");
    }

    @Override
    public List<usuario> listarTodos() {
        return usuarioRepository.listarUsuariosNoEliminados();
    }

    @Override
    public Optional<usuario> buscarPorId(Integer idusuario) {
        return usuarioRepository.findById(idusuario);
    }

    @Override
    public Optional<usuario> buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreo(correo);
    }

    @Override
    public usuario guardar(usuario usuario) {
        if (usuarioRepository.findByDni(usuario.getDni()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese DNI");
        }
        if (usuarioRepository.findByCorreo(usuario.getCorreo()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese correo");
        }
        if (usuario.getContrasena() == null || usuario.getContrasena().trim().isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        if (usuario.getEstado() == null) {
            usuario.setEstado(1);
        }
        if (usuario.getEliminado() == null) {
            usuario.setEliminado(false);
        }
        usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        return usuarioRepository.save(usuario);
    }

    @Override
    public usuario actualizar(Integer id, usuario datos) {
        usuario existente = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + id));

        if (datos.getCorreo() != null && !datos.getCorreo().equalsIgnoreCase(existente.getCorreo())) {
            if (usuarioRepository.findByCorreo(datos.getCorreo()).isPresent()) {
                throw new IllegalArgumentException("Ya existe otro usuario con ese correo");
            }
            existente.setCorreo(datos.getCorreo().trim());
        }
        if (datos.getNombre() != null && !datos.getNombre().isBlank()) {
            existente.setNombre(datos.getNombre().trim());
        }
        if (datos.getApellido() != null && !datos.getApellido().isBlank()) {
            existente.setApellido(datos.getApellido().trim());
        }
        if (datos.getDireccion() != null) {
            existente.setDireccion(datos.getDireccion().trim());
        }
        if (datos.getEstado() != null) {
            existente.setEstado(datos.getEstado());
        }
        if (datos.getRol() != null && datos.getRol().getIdrol() > 0) {
            rol r = rolRepository.findById(datos.getRol().getIdrol())
                    .orElseThrow(() -> new IllegalArgumentException("Rol no encontrado"));
            existente.setRol(r);
        }
        if (datos.getContrasena() != null && !datos.getContrasena().trim().isEmpty()) {
            existente.setContrasena(passwordEncoder.encode(datos.getContrasena()));
        }
        return usuarioRepository.save(existente);
    }

    @Override
    public void desactivar(Integer idusuario) {
        usuarioRepository.findById(idusuario).ifPresent(user -> {
            user.setEstado(0);
            user.setEliminado(true);
            usuarioRepository.save(user);
        });
    }

    @Override
    public boolean existePorCorreo(String correo) {
        return usuarioRepository.findByCorreo(correo).isPresent();
    }

    @Override
    public void actualizarEstado(Integer id, boolean estado) {
        usuarioRepository.actualizarEstadoDirecto(id, estado ? 1 : 0);
    }
}
