package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.repository.clienteRepository;
import com.charapita.sistema.service.IclienteService;

@Service
public class clienteserviceImpl implements IclienteService {
    private final clienteRepository clienteRepository;

    public clienteserviceImpl(clienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Override
    public List<cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    @Override
    public Optional<cliente> buscarPorId(Integer id) {
        return clienteRepository.findById(id);
    }

    @Override
    public List<cliente> buscar(String query) {
        if (query == null || query.trim().isEmpty()) {
            return clienteRepository.findAll();
        }
        return clienteRepository.buscarPorTermino(query.trim());
    }

    @Override
    public cliente guardar(cliente cliente) {
        if (cliente.getNro_documento() == null || cliente.getNro_documento().trim().isEmpty()) {
            throw new IllegalArgumentException("El número de documento es obligatorio.");
        }
        if (clienteRepository.findByNroDocumento(cliente.getNro_documento().trim()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un cliente registrado con ese DNI/RUC.");
        }
        cliente.setNro_documento(cliente.getNro_documento().trim());
        return clienteRepository.save(cliente);
    }

    @Override
    public cliente actualizar(Integer id, cliente datos) {
        cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado con ID: " + id));

        // Restringe modificación a Nombre, Apellido, Teléfono y Correo sin alterar nroDocumento
        if (datos.getNombre() != null) {
            existente.setNombre(datos.getNombre());
        }
        if (datos.getApellido() != null) {
            existente.setApellido(datos.getApellido());
        }
        if (datos.getTelefono() != null) {
            existente.setTelefono(datos.getTelefono());
        }
        if (datos.getCorreo() != null) {
            existente.setCorreo(datos.getCorreo());
        }
        return clienteRepository.save(existente);
    }

    @Override
    public cliente cambiarEstado(Integer id, boolean activo) {
        cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado con ID: " + id));
        existente.setEstado(activo);
        return clienteRepository.save(existente);
    }

    @Override
    public void desactivar(Integer id) {
        cambiarEstado(id, false);
    }
}
