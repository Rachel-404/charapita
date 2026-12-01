package com.charapita.sistema.config;

import java.util.Arrays;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.repository.usuarioRepository;

/**
 * Resuelve y valida al usuario autenticado desde el contexto de Spring Security.
 */
@Component
public class AuthenticatedUserProvider {

    private final usuarioRepository usuarioRepository;

    public AuthenticatedUserProvider(usuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public usuario getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new AccessDeniedException("Sesión no autenticada.");
        }
        usuario user = usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Usuario autenticado no encontrado."));

        if (user.getEstado() == null || user.getEstado() == 0 || Boolean.TRUE.equals(user.getEliminado())) {
            throw new AccessDeniedException("La cuenta de usuario se encuentra inactiva o eliminada.");
        }
        if (user.getRol() == null || !user.getRol().isEstado()) {
            throw new AccessDeniedException("El rol asignado al usuario se encuentra inactivo.");
        }
        return user;
    }

    public String getRolUpper(usuario user) {
        if (user == null || user.getRol() == null || user.getRol().getNombre() == null) {
            return "";
        }
        return user.getRol().getNombre().trim().toUpperCase();
    }

    public boolean hasAnyRole(usuario user, String... roles) {
        String actual = getRolUpper(user);
        return Arrays.stream(roles).anyMatch(r -> r.equalsIgnoreCase(actual));
    }
}
