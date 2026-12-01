package com.charapita.sistema.service.impl;

import org.springframework.stereotype.Service;

import com.charapita.sistema.service.ImovimientocajaService;

@Service
public class movimientocajaserviceImpl implements ImovimientocajaService{
    private final com.charapita.sistema.repository.movimientocajaRepository movimientocajaRepository;

    public movimientocajaserviceImpl(com.charapita.sistema.repository.movimientocajaRepository movimientocajaRepository) {
        this.movimientocajaRepository = movimientocajaRepository;
    }

    @Override
    public java.util.List<com.charapita.sistema.entity.movimientocaja> listarTodos() {
        return movimientocajaRepository.findAll();
    }

    @Override
    public java.util.Optional<com.charapita.sistema.entity.movimientocaja> buscarPorId(Integer id) {
        return movimientocajaRepository.findById(id);
    }

}
