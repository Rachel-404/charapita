package com.charapita.sistema.service.impl;

import org.springframework.stereotype.Service;

import com.charapita.sistema.service.ImotivomermaService;


@Service
public class motivomermaserviceImpl implements ImotivomermaService{
    private final com.charapita.sistema.repository.motivomermaRepository motivomermaRepository;

    public motivomermaserviceImpl(com.charapita.sistema.repository.motivomermaRepository motivomermaRepository) {
        this.motivomermaRepository = motivomermaRepository;
    }

    @Override
    public java.util.List<com.charapita.sistema.entity.motivomerma> listarTodos() {
        return motivomermaRepository.findAll();
    }

    @Override
    public java.util.Optional<com.charapita.sistema.entity.motivomerma> buscarPorId(Integer id) {
        return motivomermaRepository.findById(id);
    }

    @Override
    public com.charapita.sistema.entity.motivomerma guardar(com.charapita.sistema.entity.motivomerma motivomerma) {
        return motivomermaRepository.save(motivomerma);
    }

    @Override
    public void desactivar(Integer id) {
        motivomermaRepository.deleteById(id);
    }

}
