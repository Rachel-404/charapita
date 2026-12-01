package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.metodopago;
import com.charapita.sistema.repository.metodopagoRepository;
import com.charapita.sistema.service.ImetodopagoService;

@Service
public class metodopagoserviceImpl implements ImetodopagoService {
    private final metodopagoRepository metodopagoRepository;

    public metodopagoserviceImpl(metodopagoRepository metodopagoRepository) {
        this.metodopagoRepository = metodopagoRepository;
    }

    @Override
    public List<metodopago> listarTodos() {
        return metodopagoRepository.findAll();
    }

    @Override
    public Optional<metodopago> buscarPorId(Integer id) {
        return metodopagoRepository.findById(id);
    }

    @Override
    @Transactional
    public metodopago guardar(metodopago metodopago) {
        if (metodopago == null || metodopago.getNombre() == null || metodopago.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del método de pago es obligatorio.");
        }
        String nombre = metodopago.getNombre().trim();
        if (metodopagoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe un método de pago con el nombre: " + nombre);
        }
        metodopago.setIdmetodo(metodopagoRepository.obtenerMaxId() + 1);
        metodopago.setNombre(nombre);
        metodopago.setEstado(true);
        return metodopagoRepository.save(metodopago);
    }

    @Override
    @Transactional
    public metodopago actualizar(Integer id, metodopago datos) {
        metodopago existente = metodopagoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Método de pago no encontrado con ID: " + id));
        if (datos == null || datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del método de pago es obligatorio.");
        }
        String nombre = datos.getNombre().trim();
        if (metodopagoRepository.existsByNombreIgnoreCaseAndIdmetodoNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otro método de pago con el nombre: " + nombre);
        }
        existente.setNombre(nombre);
        return metodopagoRepository.save(existente);
    }

    @Override
    @Transactional
    public metodopago cambiarEstado(Integer id, boolean activo) {
        metodopago existente = metodopagoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Método de pago no encontrado con ID: " + id));
        existente.setEstado(activo);
        return metodopagoRepository.save(existente);
    }
}
