package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.categoria;
import com.charapita.sistema.repository.categoriaRepository;
import com.charapita.sistema.service.IcategoriaService;

@Service
public class categoriaserviceImpl implements IcategoriaService {
    private final categoriaRepository categoriaRepository;

    public categoriaserviceImpl(categoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public List<categoria> listarTodas() {
        return categoriaRepository.findAll();
    }

    @Override
    public Optional<categoria> buscarPorId(Integer id) {
        return categoriaRepository.findById(id);
    }

    @Override
    @Transactional
    public categoria guardar(categoria categoria) {
        if (categoria == null || categoria.getNombre() == null || categoria.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        String nombre = categoria.getNombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe una categoría con el nombre: " + nombre);
        }
        categoria.setNombre(nombre);
        categoria.setDescripcion(categoria.getDescripcion() != null ? categoria.getDescripcion().trim() : null);
        categoria.setEstado(true);
        return categoriaRepository.save(categoria);
    }

    @Override
    @Transactional
    public categoria actualizar(Integer id, categoria datos) {
        categoria existente = categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada con ID: " + id));
        if (datos == null || datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        String nombre = datos.getNombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdcategoriaNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otra categoría con el nombre: " + nombre);
        }
        existente.setNombre(nombre);
        if (datos.getDescripcion() != null) {
            existente.setDescripcion(datos.getDescripcion().trim());
        }
        return categoriaRepository.save(existente);
    }

    @Override
    @Transactional
    public categoria cambiarEstado(Integer id, boolean activo) {
        categoria existente = categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada con ID: " + id));
        existente.setEstado(activo);
        return categoriaRepository.save(existente);
    }
}
