package com.charapita.sistema.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.historial_acceso;
import com.charapita.sistema.repository.historialaccesoRepository;
import com.charapita.sistema.service.IhistorialService;

@Service
public class historialserviceImpl implements IhistorialService{
    private final historialaccesoRepository historialRepository;

    public historialserviceImpl(historialaccesoRepository historialRepository) {
        this.historialRepository = historialRepository;
    }

    @Override
    public List<historial_acceso> listarTodoOrdenadoPorFecha() {
        return historialRepository.findAllByOrderByFechaIngresoDesc();
    }

}
