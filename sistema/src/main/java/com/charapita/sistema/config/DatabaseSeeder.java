package com.charapita.sistema.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.rol;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.repository.rolRepository;
import com.charapita.sistema.repository.usuarioRepository;

/**
 * Garantiza de forma idempotente la existencia de roles y cuentas iniciales con hash BCrypt.
 */
@Component
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private static final List<String> ROLES_OFICIALES = List.of(
            "ADMINISTRADOR",
            "SUPERVISOR",
            "CAJERO",
            "VENDEDOR",
            "ALMACENERO",
            "CONTADOR"
    );

    private final rolRepository rolRepository;
    private final usuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(
            rolRepository rolRepository,
            usuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (String nombreRol : ROLES_OFICIALES) {
            rolRepository.findByNombreIgnoreCase(nombreRol).orElseGet(() -> {
                rol nuevo = new rol();
                nuevo.setNombre(nombreRol);
                nuevo.setEstado(true);
                return rolRepository.save(nuevo);
            });
        }

        crearUsuarioSiNoExiste(12345678, "Rachel", "Admin", "admin@charapita.pe", "Admin123!", "ADMINISTRADOR");
        crearUsuarioSiNoExiste(23456789, "Carlos", "Supervisor", "supervisor@charapita.pe", "Super123!", "SUPERVISOR");
        crearUsuarioSiNoExiste(34567890, "José", "Cajero", "cajero@charapita.pe", "Cajero123!", "CAJERO");
        crearUsuarioSiNoExiste(45678901, "Benjamín", "Vendedor", "vendedor@charapita.pe", "Vende123!", "VENDEDOR");
        crearUsuarioSiNoExiste(56789012, "Andrea", "Almacenero", "almacenero@charapita.pe", "Almacen123!", "ALMACENERO");
        crearUsuarioSiNoExiste(67890123, "Lucas", "Contador", "contador@charapita.pe", "Conta123!", "CONTADOR");
    }

    private void crearUsuarioSiNoExiste(
            Integer dni,
            String nombre,
            String apellido,
            String correo,
            String rawPassword,
            String nombreRol) {
        if (usuarioRepository.findByCorreo(correo).isPresent() || usuarioRepository.findByDni(dni).isPresent()) {
            return;
        }
        rol rolAsignado = rolRepository.findByNombreIgnoreCase(nombreRol)
                .orElseThrow(() -> new IllegalStateException("Rol no inicializado: " + nombreRol));

        usuario u = new usuario();
        u.setDni(dni);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setDireccion("Tarapoto - San Martín");
        u.setCorreo(correo);
        u.setContrasena(passwordEncoder.encode(rawPassword));
        u.setEstado(1);
        u.setEliminado(false);
        u.setRol(rolAsignado);
        usuarioRepository.save(u);
        log.info("Usuario semilla creado: {} ({})", correo, nombreRol);
    }
}
