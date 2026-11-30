package com.charapita.sistema.service.impl;

import org.springframework.stereotype.Service;

import com.charapita.sistema.service.ImetodopagoService;

@Service
public class metodopagoserviceImpl implements ImetodopagoService{
    private final com.charapita.sistema.repository.metodopagoRepository metodopagoRepository;

    public metodopagoserviceImpl(com.charapita.sistema.repository.metodopagoRepository metodopagoRepository) {
        this.metodopagoRepository = metodopagoRepository;
    }

    @Override
    public java.util.List<com.charapita.sistema.entity.metodopago> listarTodos() {
        return metodopagoRepository.findAll();
    }

    @Override
    public java.util.Optional<com.charapita.sistema.entity.metodopago> buscarPorId(Integer id) {
        return metodopagoRepository.findById(id);
    }

    @Override
    public com.charapita.sistema.entity.metodopago guardar(com.charapita.sistema.entity.metodopago metodopago) {
        return metodopagoRepository.save(metodopago);
    }

    @Override
    public void desactivar(Integer id) {
        metodopagoRepository.deleteById(id);
    }

}
