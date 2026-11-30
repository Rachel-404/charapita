package com.charapita.sistema.service.impl;


import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.presentacion;
import com.charapita.sistema.repository.presentacionRepository;
import com.charapita.sistema.service.IpresentacionService;


@Service
public class presentacionserviceImpl implements IpresentacionService{
    private final presentacionRepository presentacionRepository;

    public presentacionserviceImpl(presentacionRepository presentacionRepository) {
        this.presentacionRepository = presentacionRepository;
    }

    @Override
    public java.util.List<presentacion> listarTodas() {
        return presentacionRepository.findAll();
    }

    @Override
    public presentacion buscarPorId(Integer id) {
        return presentacionRepository.findById(id).orElse(null);
    }

    @Override
    public presentacion guardar(presentacion presentacion) {
        return presentacionRepository.save(presentacion);
    }

    @Override
    public void desactivar(Integer id) {
        presentacionRepository.deleteById(id);
    }

}
