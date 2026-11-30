package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.tipocomprobante;
import com.charapita.sistema.repository.tipocomprobanteRepository;
import com.charapita.sistema.service.ItipocomprobanteService;

@Service
public class tipocomprobanteserviceImpl implements ItipocomprobanteService{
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
    public tipocomprobante guardar(tipocomprobante tipocomprobante) {
        return tipocomprobanteRepository.save(tipocomprobante);
    }
    @Override
    public void desactivar(Integer id) {
        tipocomprobanteRepository.deleteById(id);
    }

}