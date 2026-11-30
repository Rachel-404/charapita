package com.charapita.sistema.service.impl;



import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.categoria;
import com.charapita.sistema.repository.categoriaRepository;
import com.charapita.sistema.service.IcategoriaService;



@Service
public class categoriaserviceImpl implements IcategoriaService{
    private final categoriaRepository categoriaRepository;

    public categoriaserviceImpl(categoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public java.util.List<categoria> listarTodas() {
        return categoriaRepository.findAll();
    }

    @Override
    public java.util.Optional<categoria> buscarPorId(Integer id) {
        return categoriaRepository.findById(id);
    }

    @Override
    public categoria guardar(categoria categoria) {
        return categoriaRepository.save(categoria);
    }

    @Override
    public void desactivar(Integer id) {
        categoriaRepository.deleteById(id);
    }

}
