package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.rol;
import com.charapita.sistema.repository.rolRepository;
import com.charapita.sistema.service.IrolService;

@Service
public class rolserviceImpl implements IrolService {
    
    private final rolRepository rolRepository;

    public rolserviceImpl(rolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Override
    public List<rol> listarTodos() {
        return rolRepository.findAll();
    }

    @Override
    public Optional<rol> buscarPorId(Integer id) {
        return rolRepository.findById(id);
    }

    @Override
    public rol guardar(rol rol) {
        return rolRepository.save(rol);
    }

    @Override
    public void desactivar(Integer id) {
        // Puedes usar deleteById si quieres borrarlo completamente
        rolRepository.deleteById(id);

        rolRepository.findById(id).ifPresent(r -> {
            r.setEstado(false);
            rolRepository.save(r);
        });
        
    }
}