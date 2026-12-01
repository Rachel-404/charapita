package com.charapita.sistema.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.charapita.sistema.entity.cliente;
import com.charapita.sistema.entity.tipocliente;
import com.charapita.sistema.repository.clienteRepository;
import com.charapita.sistema.repository.tipoclienteRepository;
import com.charapita.sistema.service.IclienteService;
import com.charapita.sistema.util.SunatDocumentoValidator;

@Service
public class clienteserviceImpl implements IclienteService {
    private final clienteRepository clienteRepository;
    private final tipoclienteRepository tipoclienteRepository;

    public clienteserviceImpl(
            clienteRepository clienteRepository,
            tipoclienteRepository tipoclienteRepository) {
        this.clienteRepository = clienteRepository;
        this.tipoclienteRepository = tipoclienteRepository;
    }

    @Override
    public List<cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    @Override
    public Optional<cliente> buscarPorId(Integer id) {
        return clienteRepository.findById(id);
    }

    @Override
    public List<cliente> buscar(String query) {
        if (query == null || query.trim().isEmpty()) {
            return clienteRepository.findAll();
        }
        return clienteRepository.buscarPorTermino(query.trim());
    }

    @Override
    public cliente guardar(cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("Los datos del cliente son obligatorios.");
        }
        if (cliente.getNro_documento() == null || cliente.getNro_documento().trim().isEmpty()) {
            throw new IllegalArgumentException("El número de documento es obligatorio.");
        }
        String doc = cliente.getNro_documento().trim();

        if (cliente.getTipocliente() == null || cliente.getTipocliente().getIdtipocliente() <= 0) {
            throw new IllegalArgumentException("El tipo de cliente es obligatorio.");
        }
        tipocliente tipo = tipoclienteRepository.findById(cliente.getTipocliente().getIdtipocliente())
                .orElseThrow(() -> new IllegalArgumentException("Tipo de cliente no encontrado."));

        String tipoNombre = tipo.getNombre() != null ? tipo.getNombre().toUpperCase() : "";
        boolean requiereRuc = tipoNombre.contains("JURID") || tipoNombre.contains("EMPRESA") || tipoNombre.contains("RUC");
        if (requiereRuc) {
            if (!SunatDocumentoValidator.isRucValido(doc)) {
                throw new IllegalArgumentException("Para persona jurídica/empresa se requiere un RUC válido de 11 dígitos (SUNAT).");
            }
        } else if (doc.length() == 11) {
            if (!SunatDocumentoValidator.isRucValido(doc)) {
                throw new IllegalArgumentException("El RUC ingresado no supera la validación SUNAT (11 dígitos y dígito verificador).");
            }
        } else if (doc.length() == 8) {
            if (!SunatDocumentoValidator.isDniValido(doc)) {
                throw new IllegalArgumentException("Ingrese un DNI válido de 8 dígitos.");
            }
        } else {
            throw new IllegalArgumentException("El documento debe ser un DNI válido (8 dígitos) o un RUC válido (11 dígitos).");
        }

        if (clienteRepository.findByNroDocumento(doc).isPresent()) {
            throw new IllegalArgumentException("Ya existe un cliente registrado con ese DNI/RUC.");
        }

        String nom = cliente.getNombre() != null ? cliente.getNombre().trim() : "";
        String ape = cliente.getApellido() != null ? cliente.getApellido().trim() : "";
        String rs = cliente.getRazonsocial() != null ? cliente.getRazonsocial().trim() : "";
        if (nom.isEmpty() && rs.isEmpty()) {
            throw new IllegalArgumentException("El nombre o razón social del cliente es obligatorio.");
        }
        if (nom.isEmpty()) {
            nom = rs;
        }
        String razonSync = ape.isEmpty() ? nom : (nom + " " + ape).trim();

        String tel = cliente.getTelefono() != null ? cliente.getTelefono().trim() : "";
        if (!SunatDocumentoValidator.isTelefonoValido(tel)) {
            throw new IllegalArgumentException("El teléfono debe tener entre 7 y 15 dígitos.");
        }
        String cor = cliente.getCorreo() != null ? cliente.getCorreo().trim() : "";
        if (!SunatDocumentoValidator.isCorreoValido(cor)) {
            throw new IllegalArgumentException("El formato del correo electrónico no es válido.");
        }

        cliente.setNro_documento(doc);
        cliente.setTipocliente(tipo);
        cliente.setNombre(nom);
        cliente.setApellido(ape.isEmpty() ? null : ape);
        cliente.setRazonsocial(razonSync);
        cliente.setTelefono(tel.isEmpty() ? null : tel);
        cliente.setCorreo(cor.isEmpty() ? null : cor);
        cliente.setEstado(true);
        return clienteRepository.save(cliente);
    }

    @Override
    public cliente actualizar(Integer id, cliente datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de actualización son obligatorios.");
        }
        cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado con ID: " + id));

        // Restringe modificación a Nombre, Apellido, Teléfono y Correo sin alterar nroDocumento ni tipoCliente
        if (datos.getNombre() != null) {
            String nom = datos.getNombre().trim();
            if (nom.isEmpty()) {
                throw new IllegalArgumentException("El nombre o razón social del cliente es obligatorio.");
            }
            existente.setNombre(nom);
        }
        if (datos.getApellido() != null) {
            String ape = datos.getApellido().trim();
            existente.setApellido(ape.isEmpty() ? null : ape);
        }
        if (datos.getTelefono() != null) {
            String tel = datos.getTelefono().trim();
            if (!SunatDocumentoValidator.isTelefonoValido(tel)) {
                throw new IllegalArgumentException("El teléfono debe tener entre 7 y 15 dígitos.");
            }
            existente.setTelefono(tel.isEmpty() ? null : tel);
        }
        if (datos.getCorreo() != null) {
            String cor = datos.getCorreo().trim();
            if (!SunatDocumentoValidator.isCorreoValido(cor)) {
                throw new IllegalArgumentException("El formato del correo electrónico no es válido.");
            }
            existente.setCorreo(cor.isEmpty() ? null : cor);
        }

        if (datos.getNombre() != null || datos.getApellido() != null) {
            String nomAct = existente.getNombre() != null ? existente.getNombre().trim() : "";
            String apeAct = existente.getApellido() != null ? existente.getApellido().trim() : "";
            existente.setRazonsocial(apeAct.isEmpty() ? nomAct : (nomAct + " " + apeAct).trim());
        } else if (datos.getRazonsocial() != null && !datos.getRazonsocial().trim().isEmpty()) {
            String rsAct = datos.getRazonsocial().trim();
            existente.setRazonsocial(rsAct);
            if (existente.getNombre() == null || existente.getNombre().isBlank()) {
                existente.setNombre(rsAct);
            }
        }
        return clienteRepository.save(existente);
    }

    @Override
    public cliente cambiarEstado(Integer id, boolean activo) {
        cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado con ID: " + id));
        existente.setEstado(activo);
        return clienteRepository.save(existente);
    }

    @Override
    public void desactivar(Integer id) {
        cambiarEstado(id, false);
    }
}
