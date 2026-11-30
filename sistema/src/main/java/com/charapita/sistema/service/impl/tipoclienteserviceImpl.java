package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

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
    public tipocliente guardar(tipocliente tipocliente) {
        return tipoclienteRepository.save(tipocliente);
    }
    @Override
    public void desactivar(Integer id) {
        tipoclienteRepository.deleteById(id);
    }

}