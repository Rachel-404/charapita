package com.charapita.sistema.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.entity.DireccionCliente;
import com.charapita.sistema.entity.Paradero;
import com.charapita.sistema.entity.Region;
import com.charapita.sistema.repository.DireccionClienteRepository;
import com.charapita.sistema.repository.ParaderoRepository;
import com.charapita.sistema.repository.RegionRepository;
import com.charapita.sistema.repository.clienteRepository;

@RestController
@RequestMapping("/api/logistica")
public class LogisticaController {

    private final RegionRepository regionRepository;
    private final ParaderoRepository paraderoRepository;
    private final DireccionClienteRepository direccionRepository;
    private final clienteRepository clienteRepository;

    public LogisticaController(
            RegionRepository regionRepository,
            ParaderoRepository paraderoRepository,
            DireccionClienteRepository direccionRepository,
            clienteRepository clienteRepository) {
        this.regionRepository = regionRepository;
        this.paraderoRepository = paraderoRepository;
        this.direccionRepository = direccionRepository;
        this.clienteRepository = clienteRepository;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO')")
    @GetMapping("/regiones")
    public ResponseEntity<List<Region>> listarRegiones() {
        return ResponseEntity.ok(regionRepository.findAll());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PostMapping("/regiones")
    public ResponseEntity<Region> crearRegion(@RequestBody Region region) {
        if (region.getNombre() == null || region.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la región es obligatorio.");
        }
        region.setNombre(region.getNombre().trim());
        return ResponseEntity.ok(regionRepository.save(region));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PutMapping("/regiones/{id}")
    public ResponseEntity<Region> actualizarRegion(@PathVariable Integer id, @RequestBody Region datos) {
        Region r = regionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Región no encontrada"));
        if (datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la región es obligatorio.");
        }
        r.setNombre(datos.getNombre().trim());
        return ResponseEntity.ok(regionRepository.save(r));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @DeleteMapping("/regiones/{id}")
    public ResponseEntity<Void> eliminarRegion(@PathVariable Integer id) {
        regionRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO')")
    @GetMapping("/paraderos")
    public ResponseEntity<List<Paradero>> listarParaderos() {
        return ResponseEntity.ok(paraderoRepository.findAll());
    }

    public static class ParaderoRequest {
        public String nombre;
        public String telefono;
        public String direccion;
        public List<Integer> idregiones;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PostMapping("/paraderos")
    public ResponseEntity<Paradero> crearParadero(@RequestBody ParaderoRequest req) {
        Paradero p = new Paradero();
        aplicarDatosParadero(p, req);
        return ResponseEntity.ok(paraderoRepository.save(p));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @PutMapping("/paraderos/{id}")
    public ResponseEntity<Paradero> actualizarParadero(@PathVariable Integer id, @RequestBody ParaderoRequest req) {
        Paradero p = paraderoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Paradero no encontrado"));
        aplicarDatosParadero(p, req);
        return ResponseEntity.ok(paraderoRepository.save(p));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'ALMACENERO')")
    @DeleteMapping("/paraderos/{id}")
    public ResponseEntity<Void> eliminarParadero(@PathVariable Integer id) {
        paraderoRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR', 'ALMACENERO')")
    @GetMapping("/direcciones/{idCliente}")
    public ResponseEntity<List<DireccionCliente>> listarDirecciones(@PathVariable Integer idCliente) {
        return ResponseEntity.ok(direccionRepository.findByClienteIdcliente(idCliente));
    }

    public static class DireccionRequest {
        public Integer idcliente;
        public Integer idregion;
        public String direccionDetallada;
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PostMapping("/direcciones")
    public ResponseEntity<DireccionCliente> guardarDireccion(@RequestBody DireccionRequest req) {
        if (req.idcliente == null || req.idregion == null || req.direccionDetallada == null || req.direccionDetallada.trim().isEmpty()) {
            throw new IllegalArgumentException("Cliente, región y dirección detallada son obligatorios.");
        }
        DireccionCliente dir = new DireccionCliente();
        dir.setCliente(clienteRepository.findById(req.idcliente)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado")));
        dir.setRegion(regionRepository.findById(req.idregion)
                .orElseThrow(() -> new IllegalArgumentException("Región no encontrada")));
        dir.setDireccionDetallada(req.direccionDetallada.trim());
        return ResponseEntity.ok(direccionRepository.save(dir));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @PutMapping("/direcciones/{id}")
    public ResponseEntity<DireccionCliente> actualizarDireccion(@PathVariable Integer id, @RequestBody DireccionRequest req) {
        DireccionCliente dir = direccionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Dirección no encontrada"));
        if (req.idregion == null || req.direccionDetallada == null || req.direccionDetallada.trim().isEmpty()) {
            throw new IllegalArgumentException("Región y dirección detallada son obligatorias.");
        }
        dir.setRegion(regionRepository.findById(req.idregion)
                .orElseThrow(() -> new IllegalArgumentException("Región no encontrada")));
        dir.setDireccionDetallada(req.direccionDetallada.trim());
        return ResponseEntity.ok(direccionRepository.save(dir));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CAJERO', 'VENDEDOR')")
    @DeleteMapping("/direcciones/{id}")
    public ResponseEntity<Void> eliminarDireccion(@PathVariable Integer id) {
        if (!direccionRepository.existsById(id)) {
            throw new IllegalArgumentException("Dirección no encontrada");
        }
        direccionRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    private void aplicarDatosParadero(Paradero p, ParaderoRequest req) {
        if (req.nombre == null || req.nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del paradero es obligatorio.");
        }
        p.setNombre(req.nombre.trim());
        p.setTelefono(req.telefono != null ? req.telefono.trim() : null);
        p.setDireccion(req.direccion != null ? req.direccion.trim() : null);
        List<Region> regs = (req.idregiones != null && !req.idregiones.isEmpty())
                ? regionRepository.findAllById(req.idregiones)
                : List.of();
        p.setRegionesCobertura(regs);
    }
}
