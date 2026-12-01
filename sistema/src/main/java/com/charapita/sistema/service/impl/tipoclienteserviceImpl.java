package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.tipocliente;
import com.charapita.sistema.repository.tipoclienteRepository;
import com.charapita.sistema.service.ItipoclienteService;

@Service
public class tipoclienteserviceImpl implements ItipoclienteService {
    private final tipoclienteRepository tipoclienteRepository;

    public tipoclienteserviceImpl(tipoclienteRepository tipoclienteRepository) {
        this.tipoclienteRepository = tipoclienteRepository;
    }

    @Override
    public List<tipocliente> listarTodos() {
        return tipoclienteRepository.findAll();
    }

    @Override
    public Optional<tipocliente> buscarPorId(Integer id) {
        return tipoclienteRepository.findById(id);
    }

    @Override
    @Transactional
    public tipocliente guardar(tipocliente tipocliente) {
        if (tipocliente == null || tipocliente.getNombre() == null || tipocliente.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del tipo de cliente es obligatorio.");
        }
        String nombre = tipocliente.getNombre().trim();
        if (tipoclienteRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe un tipo de cliente con el nombre: " + nombre);
        }
        tipocliente.setNombre(nombre);
        tipocliente.setEstado(true);
        return tipoclienteRepository.save(tipocliente);
    }

    @Override
    @Transactional
    public tipocliente actualizar(Integer id, tipocliente datos) {
        tipocliente existente = tipoclienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de cliente no encontrado con ID: " + id));
        if (datos == null || datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del tipo de cliente es obligatorio.");
        }
        String nombre = datos.getNombre().trim();
        if (tipoclienteRepository.existsByNombreIgnoreCaseAndIdtipoclienteNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otro tipo de cliente con el nombre: " + nombre);
        }
        existente.setNombre(nombre);
        return tipoclienteRepository.save(existente);
    }

    @Override
    @Transactional
    public tipocliente cambiarEstado(Integer id, boolean activo) {
        tipocliente existente = tipoclienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de cliente no encontrado con ID: " + id));
        existente.setEstado(activo);
        return tipoclienteRepository.save(existente);
    }
}
