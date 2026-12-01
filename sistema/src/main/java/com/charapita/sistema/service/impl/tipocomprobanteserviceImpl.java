package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.tipocomprobante;
import com.charapita.sistema.repository.tipocomprobanteRepository;
import com.charapita.sistema.service.ItipocomprobanteService;

@Service
public class tipocomprobanteserviceImpl implements ItipocomprobanteService {
    private final tipocomprobanteRepository tipocomprobanteRepository;

    public tipocomprobanteserviceImpl(tipocomprobanteRepository tipocomprobanteRepository) {
        this.tipocomprobanteRepository = tipocomprobanteRepository;
    }

    @Override
    public List<tipocomprobante> listarTodos() {
        return tipocomprobanteRepository.findAll();
    }

    @Override
    public Optional<tipocomprobante> buscarPorId(Integer id) {
        return tipocomprobanteRepository.findById(id);
    }

    @Override
    @Transactional
    public tipocomprobante guardar(tipocomprobante tipocomprobante) {
        if (tipocomprobante == null || tipocomprobante.getNombre() == null || tipocomprobante.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del tipo de comprobante es obligatorio.");
        }
        String nombre = tipocomprobante.getNombre().trim();
        if (tipocomprobanteRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe un tipo de comprobante con el nombre: " + nombre);
        }
        tipocomprobante.setIdtipo(tipocomprobanteRepository.obtenerMaxId() + 1);
        tipocomprobante.setNombre(nombre);
        tipocomprobante.setEstado(true);
        return tipocomprobanteRepository.save(tipocomprobante);
    }

    @Override
    @Transactional
    public tipocomprobante actualizar(Integer id, tipocomprobante datos) {
        tipocomprobante existente = tipocomprobanteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de comprobante no encontrado con ID: " + id));
        if (datos == null || datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del tipo de comprobante es obligatorio.");
        }
        String nombre = datos.getNombre().trim();
        if (tipocomprobanteRepository.existsByNombreIgnoreCaseAndIdtipoNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otro tipo de comprobante con el nombre: " + nombre);
        }
        existente.setNombre(nombre);
        return tipocomprobanteRepository.save(existente);
    }

    @Override
    @Transactional
    public tipocomprobante cambiarEstado(Integer id, boolean activo) {
        tipocomprobante existente = tipocomprobanteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de comprobante no encontrado con ID: " + id));
        existente.setEstado(activo);
        return tipocomprobanteRepository.save(existente);
    }
}
