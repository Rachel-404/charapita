package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.service.IusuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/usuarios")
public class usuarioController {

    private final IusuarioService usuarioService;

    public usuarioController(IusuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public static class LoginRequest {
        public String correo;
        public String contrasena;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        usuario user = usuarioService.login(request.correo, request.contrasena);

        String nombreRol = (user.getRol() != null && user.getRol().getNombre() != null)
                ? user.getRol().getNombre().trim().toUpperCase()
                : "VENDEDOR";

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user.getCorreo(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + nombreRol)));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        HttpSession session = httpRequest.getSession(true);
        session.setMaxInactiveInterval(15 * 60);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(new ErrorResponse(true, "Sesión cerrada correctamente."));
    }

    @GetMapping("/me")
    public ResponseEntity<?> obtenerUsuarioActual(Authentication authentication, HttpServletRequest request) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(false, "No autenticado."));
        }
        return usuarioService.buscarPorCorreo(authentication.getName())
                .<ResponseEntity<?>>map(user -> {
                    boolean activo = user.getEstado() != null && user.getEstado() != 0
                            && !Boolean.TRUE.equals(user.getEliminado())
                            && user.getRol() != null && user.getRol().isEstado();
                    if (!activo) {
                        HttpSession session = request.getSession(false);
                        if (session != null) session.invalidate();
                        SecurityContextHolder.clearContext();
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(new ErrorResponse(false, "Cuenta o rol inactivo."));
                    }
                    return ResponseEntity.ok(user);
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ErrorResponse(false, "Sesión no válida.")));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @GetMapping
    public ResponseEntity<List<usuario>> listarTodos() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping
    public ResponseEntity<?> guardar(@RequestBody usuario usuario) {
        if (usuario.getCorreo() == null || usuario.getCorreo().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(false, "El correo electrónico es obligatorio."));
        }
        if (!usuario.getCorreo().contains("@")) {
            return ResponseEntity.badRequest().body(new ErrorResponse(false, "El correo electrónico no es válido."));
        }

        String dniStr = usuario.getDni() != null ? String.valueOf(usuario.getDni()) : "";
        if (!dniStr.matches("^[0-9]{8}$")) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(false, "El DNI no es válido. Debe tener exactamente 8 dígitos numéricos."));
        }

        if (usuario.getNombre() == null || usuario.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(false, "El campo Nombre es obligatorio."));
        }

        if (usuario.getApellido() == null || usuario.getApellido().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(false, "El campo Apellido es obligatorio."));
        }

        usuario usuarioGuardado = usuarioService.guardar(usuario);
        return ResponseEntity.ok(usuarioGuardado);
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PutMapping("/{id}")
    public ResponseEntity<usuario> actualizar(@PathVariable Integer id, @RequestBody usuario datos) {
        return ResponseEntity.ok(usuarioService.actualizar(id, datos));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Integer id) {
        usuarioService.desactivar(id);
        return ResponseEntity.ok().build();
    }

    public static class ErrorResponse {
        private boolean success;
        private String message;

        public ErrorResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PutMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        usuarioService.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuarioService.actualizarEstado(id, activo);
        return ResponseEntity.ok().body(new ErrorResponse(true, "Estado modificado correctamente."));
    }
}
