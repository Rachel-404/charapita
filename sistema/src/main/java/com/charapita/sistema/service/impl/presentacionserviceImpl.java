package com.charapita.sistema.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.presentacion;
import com.charapita.sistema.repository.presentacionRepository;
import com.charapita.sistema.service.IpresentacionService;

@Service
public class presentacionserviceImpl implements IpresentacionService {
    private final presentacionRepository presentacionRepository;

    public presentacionserviceImpl(presentacionRepository presentacionRepository) {
        this.presentacionRepository = presentacionRepository;
    }

    @Override
    public List<presentacion> listarTodas() {
        return presentacionRepository.findAll();
    }

    @Override
    public presentacion buscarPorId(Integer id) {
        return presentacionRepository.findById(id).orElse(null);
    }

    @Override
    @Transactional
    public presentacion guardar(presentacion presentacion) {
        if (presentacion == null || presentacion.getDescripcion() == null || presentacion.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción de la presentación es obligatoria.");
        }
        String desc = presentacion.getDescripcion().trim();
        if (presentacionRepository.existsByDescripcionIgnoreCase(desc)) {
            throw new IllegalArgumentException("Ya existe una presentación con la descripción: " + desc);
        }
        presentacion.setDescripcion(desc);
        presentacion.setEstado(true);
        return presentacionRepository.save(presentacion);
    }

    @Override
    @Transactional
    public presentacion actualizar(Integer id, presentacion datos) {
        presentacion existente = presentacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Presentación no encontrada con ID: " + id));
        if (datos == null || datos.getDescripcion() == null || datos.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción de la presentación es obligatoria.");
        }
        String desc = datos.getDescripcion().trim();
        if (presentacionRepository.existsByDescripcionIgnoreCaseAndIdpresentacionNot(desc, id)) {
            throw new IllegalArgumentException("Ya existe otra presentación con la descripción: " + desc);
        }
        existente.setDescripcion(desc);
        return presentacionRepository.save(existente);
    }

    @Override
    @Transactional
    public presentacion cambiarEstado(Integer id, boolean activo) {
        presentacion existente = presentacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Presentación no encontrada con ID: " + id));
        existente.setEstado(activo);
        return presentacionRepository.save(existente);
    }
}
