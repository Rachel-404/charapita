package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.motivomerma;
import com.charapita.sistema.repository.motivomermaRepository;
import com.charapita.sistema.service.ImotivomermaService;

@Service
public class motivomermaserviceImpl implements ImotivomermaService {
    private final motivomermaRepository motivomermaRepository;

    public motivomermaserviceImpl(motivomermaRepository motivomermaRepository) {
        this.motivomermaRepository = motivomermaRepository;
    }

    @Override
    public List<motivomerma> listarTodos() {
        return motivomermaRepository.findAll();
    }

    @Override
    public Optional<motivomerma> buscarPorId(Integer id) {
        return motivomermaRepository.findById(id);
    }

    @Override
    @Transactional
    public motivomerma guardar(motivomerma motivomerma) {
        if (motivomerma == null || motivomerma.getDescripcion() == null || motivomerma.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del motivo de merma es obligatoria.");
        }
        String desc = motivomerma.getDescripcion().trim();
        if (motivomermaRepository.existsByDescripcionIgnoreCase(desc)) {
            throw new IllegalArgumentException("Ya existe un motivo de merma con la descripción: " + desc);
        }
        motivomerma.setDescripcion(desc);
        motivomerma.setEstado(true);
        return motivomermaRepository.save(motivomerma);
    }

    @Override
    @Transactional
    public motivomerma actualizar(Integer id, motivomerma datos) {
        motivomerma existente = motivomermaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Motivo de merma no encontrado con ID: " + id));
        if (datos == null || datos.getDescripcion() == null || datos.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del motivo de merma es obligatoria.");
        }
        String desc = datos.getDescripcion().trim();
        if (motivomermaRepository.existsByDescripcionIgnoreCaseAndIdmotivoNot(desc, id)) {
            throw new IllegalArgumentException("Ya existe otro motivo de merma con la descripción: " + desc);
        }
        existente.setDescripcion(desc);
        return motivomermaRepository.save(existente);
    }

    @Override
    @Transactional
    public motivomerma cambiarEstado(Integer id, boolean activo) {
        motivomerma existente = motivomermaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Motivo de merma no encontrado con ID: " + id));
        existente.setEstado(activo);
        return motivomermaRepository.save(existente);
    }
}
