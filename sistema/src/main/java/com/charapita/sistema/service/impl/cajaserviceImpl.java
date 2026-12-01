package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.usuario;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.cajaRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.usuarioRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IcajaService;

@Service
public class cajaserviceImpl implements IcajaService {
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final cajaRepository cajaRepository;
    private final movimientocajaRepository movimientocajaRepository;
    private final usuarioRepository usuarioRepository;
    private final ventaRepository ventaRepository;
    private final VentaPagoRepository ventaPagoRepository;
    private final detalleventaRepository detalleventaRepository;

    public cajaserviceImpl(
            cajaRepository cajaRepository,
            movimientocajaRepository movimientocajaRepository,
            usuarioRepository usuarioRepository,
            ventaRepository ventaRepository,
            VentaPagoRepository ventaPagoRepository,
            detalleventaRepository detalleventaRepository) {
        this.cajaRepository = cajaRepository;
        this.movimientocajaRepository = movimientocajaRepository;
        this.usuarioRepository = usuarioRepository;
        this.ventaRepository = ventaRepository;
        this.ventaPagoRepository = ventaPagoRepository;
        this.detalleventaRepository = detalleventaRepository;
    }

    @Override
    public List<caja> listarcajas() {
        return cajaRepository.findAll();
    }

    @Override
    public List<Map<String, Object>> listarDisponibilidadCajas() {
        List<caja> cajas = cajaRepository.findAll();
        Map<Integer, movimientocaja> activasPorCaja = movimientocajaRepository.buscarCajasActivas()
                .stream()
                .filter(m -> m.getCaja() != null)
                .collect(Collectors.toMap(m -> m.getCaja().getIdcaja(), m -> m, (a, b) -> a));

        return cajas.stream()
                .filter(caja::isEstado)
                .map(c -> {
                    movimientocaja act = activasPorCaja.get(c.getIdcaja());
                    String ocupante = null;
                    if (act != null && act.getUsuario() != null) {
                        String n = act.getUsuario().getNombre() != null ? act.getUsuario().getNombre() : "";
                        String a = act.getUsuario().getApellido() != null ? act.getUsuario().getApellido() : "";
                        ocupante = (n + " " + a).trim();
                        if (ocupante.isEmpty()) {
                            ocupante = act.getUsuario().getCorreo();
                        }
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("idcaja", c.getIdcaja());
                    row.put("nombre", c.getNombre());
                    row.put("estado", c.isEstado());
                    row.put("ocupada", act != null);
                    row.put("usuarioOcupante", ocupante);
                    return row;
                })
                .toList();
    }

    @Override
    public List<movimientocaja> listarMovimientos() {
        return movimientocajaRepository.findAll();
    }

    @Override
    @Transactional
    public movimientocaja abrircaja(Integer idcaja, Integer idUsuario, Double montoInicial) {
        if (idcaja == null || idUsuario == null || montoInicial == null || montoInicial < 0) {
            throw new IllegalArgumentException("Caja, usuario y monto inicial válido son obligatorios.");
        }
        if (movimientocajaRepository.buscarCajaActivaPorUsuario(idUsuario).isPresent()) {
            throw new IllegalStateException("El usuario ya tiene una caja abierta.");
        }

        // Bloqueo pesimista sobre la caja física para impedir aperturas concurrentes de dos usuarios
        caja cajaEntity = cajaRepository.findByIdForUpdate(idcaja)
                .orElseThrow(() -> new IllegalArgumentException("Caja no encontrada con ID: " + idcaja));
        if (!cajaEntity.isEstado()) {
            throw new IllegalStateException("La caja seleccionada se encuentra inactiva.");
        }
        if (movimientocajaRepository.buscarCajaActivaPorCaja(idcaja).isPresent()) {
            throw new IllegalStateException("La caja '" + cajaEntity.getNombre() + "' ya se encuentra abierta por otro usuario.");
        }

        usuario user = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario));

        BigDecimal inicial = BigDecimal.valueOf(montoInicial).setScale(2, RoundingMode.HALF_UP);

        movimientocaja nuevoMovimiento = new movimientocaja();
        nuevoMovimiento.setCaja(cajaEntity);
        nuevoMovimiento.setUsuario(user);
        nuevoMovimiento.setFh_apertura(LocalDateTime.now(ZONA_LIMA));
        nuevoMovimiento.setMontoinicial(inicial);
        nuevoMovimiento.setMontoTeorico(inicial);

        return movimientocajaRepository.save(nuevoMovimiento);
    }

    @Override
    @Transactional
    public Map<String, Object> cerrarcaja(Integer idMovimiento, Double montoFinal, usuario usuarioActual) {
        if (idMovimiento == null || montoFinal == null || montoFinal < 0) {
            throw new IllegalArgumentException("El movimiento y el monto final contado son obligatorios.");
        }
        movimientocaja mov = movimientocajaRepository.findByIdForUpdate(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento de caja no encontrado."));
        if (mov.getFh_cierre() != null) {
            throw new IllegalStateException("Esta caja ya fue cerrada.");
        }

        if (usuarioActual != null && mov.getUsuario() != null
                && mov.getUsuario().getIdusuario() != usuarioActual.getIdusuario()) {
            String rol = usuarioActual.getRol() != null && usuarioActual.getRol().getNombre() != null
                    ? usuarioActual.getRol().getNombre().trim().toUpperCase()
                    : "";
            if (!"ADMINISTRADOR".equals(rol) && !"SUPERVISOR".equals(rol)) {
                throw new AccessDeniedException("Solo el titular del turno, Administrador o Supervisor pueden cerrar esta caja.");
            }
        }

        Map<String, Object> resumen = calcularResumenTurno(mov);
        BigDecimal montoTeorico = (BigDecimal) resumen.get("montoTeorico");
        BigDecimal montoReal = BigDecimal.valueOf(montoFinal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferencia = montoReal.subtract(montoTeorico).setScale(2, RoundingMode.HALF_UP);

        mov.setMontoTeorico(montoTeorico);
        mov.setMontofinal(montoReal);
        mov.setDiferencia(diferencia);
        mov.setFh_cierre(LocalDateTime.now(ZONA_LIMA));
        movimientocaja cerrado = movimientocajaRepository.save(mov);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("idMovimiento", cerrado.getIdmovimiento());
        out.put("nombreCaja", cerrado.getCaja() != null ? cerrado.getCaja().getNombre() : "Caja");
        out.put("saldoInicial", resumen.get("saldoInicial"));
        out.put("montoTeorico", montoTeorico);
        out.put("montoFinal", montoReal);
        out.put("diferencia", diferencia);
        return out;
    }

    @Override
    public Optional<movimientocaja> buscarMovimientoActivoPorUsuario(Integer idUsuario) {
        return movimientocajaRepository.buscarCajaActivaPorUsuario(idUsuario);
    }

    @Override
    public Optional<movimientocaja> buscarMovimientoActivoOperativo(usuario user) {
        if (user == null) {
            return Optional.empty();
        }
        Optional<movimientocaja> propia = movimientocajaRepository.buscarCajaActivaPorUsuario(user.getIdusuario());
        if (propia.isPresent()) {
            return propia;
        }
        String rol = user.getRol() != null && user.getRol().getNombre() != null
                ? user.getRol().getNombre().trim().toUpperCase()
                : "";
        if ("VENDEDOR".equals(rol)) {
            return movimientocajaRepository.buscarCajasActivas().stream().findFirst();
        }
        return Optional.empty();
    }

    @Override
    public Map<String, Object> obtenerResumenActivoPorUsuario(Integer idUsuario) {
        movimientocaja mov = movimientocajaRepository.buscarCajaActivaPorUsuario(idUsuario)
                .orElseThrow(() -> new IllegalStateException("No hay caja abierta para el usuario."));
        return calcularResumenTurno(mov);
    }

    @Override
    @Transactional
    public caja crearCaja(caja entidad) {
        if (entidad == null || entidad.getNombre() == null || entidad.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la caja es obligatorio.");
        }
        String nombre = entidad.getNombre().trim();
        if (cajaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe una caja con el nombre: " + nombre);
        }
        entidad.setIdcaja(cajaRepository.obtenerMaxId() + 1);
        entidad.setNombre(nombre);
        entidad.setEstado(true);
        return cajaRepository.save(entidad);
    }

    @Override
    @Transactional
    public caja actualizarCaja(Integer id, caja datos) {
        caja existente = cajaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Caja no encontrada con ID: " + id));
        if (datos == null || datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la caja es obligatorio.");
        }
        String nombre = datos.getNombre().trim();
        if (cajaRepository.existsByNombreIgnoreCaseAndIdcajaNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otra caja con el nombre: " + nombre);
        }
        existente.setNombre(nombre);
        return cajaRepository.save(existente);
    }

    @Override
    @Transactional
    public caja cambiarEstadoCaja(Integer id, boolean activo) {
        caja existente = cajaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Caja no encontrada con ID: " + id));
        if (!activo && movimientocajaRepository.buscarCajaActivaPorCaja(id).isPresent()) {
            throw new IllegalStateException("No se puede desactivar una caja que tiene un turno abierto.");
        }
        existente.setEstado(activo);
        return cajaRepository.save(existente);
    }

    private Map<String, Object> calcularResumenTurno(movimientocaja mov) {
        BigDecimal saldoInicial = mov.getMontoinicial() != null
                ? mov.getMontoinicial().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        LocalDateTime apertura = mov.getFh_apertura();
        Integer idUsuario = mov.getUsuario() != null ? mov.getUsuario().getIdusuario() : null;
        String aperturaStr = apertura != null ? apertura.format(FECHA_FMT) : null;
        String cierreStr = mov.getFh_cierre() != null ? mov.getFh_cierre().format(FECHA_FMT) : null;

        BigDecimal ventasEfectivoBrutas = BigDecimal.ZERO;
        BigDecimal anulacionesEfectivo = BigDecimal.ZERO;
        BigDecimal totalDigital = BigDecimal.ZERO;
        List<Map<String, Object>> digitales = new ArrayList<>();

        List<venta> ventasTurno = ventaRepository.buscarVentasParaTurno(idUsuario, aperturaStr, cierreStr);
        if (!ventasTurno.isEmpty()) {
            List<Integer> idsVentas = ventasTurno.stream().map(venta::getIdventa).toList();
            Map<Integer, List<VentaPago>> pagosPorVenta = ventaPagoRepository.findByVentaIdventaIn(idsVentas)
                    .stream()
                    .collect(Collectors.groupingBy(p -> p.getVenta().getIdventa()));

            List<Integer> idsSinPagos = ventasTurno.stream()
                    .map(venta::getIdventa)
                    .filter(id -> !pagosPorVenta.containsKey(id))
                    .toList();
            Map<Integer, List<detalleventa>> detallesPorVenta = idsSinPagos.isEmpty()
                    ? Map.of()
                    : detalleventaRepository.findByVentaIdventaIn(idsSinPagos)
                            .stream()
                            .collect(Collectors.groupingBy(d -> d.getVenta().getIdventa()));

            for (venta v : ventasTurno) {
                List<VentaPago> pagos = pagosPorVenta.getOrDefault(v.getIdventa(), List.of());
                boolean esAnulada = v.getEstadoVenta() == EstadoVenta.ANULADA || !v.isEstado();
                String clienteNombre = v.getCliente() != null
                        ? (v.getCliente().getNombre() != null && !v.getCliente().getNombre().isBlank()
                                ? v.getCliente().getNombre()
                                : (v.getCliente().getRazonsocial() != null ? v.getCliente().getRazonsocial() : "Cliente"))
                        : "Ocasional";

                if (pagos.isEmpty()) {
                    boolean tieneDesc = v.getMontoDescuento() != null
                            && v.getMontoDescuento().compareTo(BigDecimal.ZERO) > 0;
                    BigDecimal desc = v.getMontoDescuento() != null ? v.getMontoDescuento() : BigDecimal.ZERO;
                    BigDecimal totalV = (v.getTotalNeto() != null
                            && (v.getTotalNeto().compareTo(BigDecimal.ZERO) > 0 || tieneDesc))
                            ? v.getTotalNeto().setScale(2, RoundingMode.HALF_UP)
                            : detallesPorVenta.getOrDefault(v.getIdventa(), List.of()).stream()
                                    .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                                    .subtract(desc)
                                    .max(BigDecimal.ZERO)
                                    .setScale(2, RoundingMode.HALF_UP);

                    String metodo = v.getMetodopago() != null && v.getMetodopago().getNombre() != null
                            ? v.getMetodopago().getNombre().toUpperCase()
                            : "EFECTIVO";
                    if (metodo.contains("EFECTIVO")) {
                        ventasEfectivoBrutas = ventasEfectivoBrutas.add(totalV);
                        if (esAnulada) {
                            anulacionesEfectivo = anulacionesEfectivo.add(totalV);
                        }
                    } else if (!esAnulada) {
                        totalDigital = totalDigital.add(totalV);
                        Map<String, Object> tx = new LinkedHashMap<>();
                        tx.put("metodo", metodo);
                        tx.put("monto", totalV);
                        tx.put("codigoOperacion", "");
                        tx.put("fecha", v.getFecha() != null ? v.getFecha() : "");
                        tx.put("cliente", clienteNombre);
                        digitales.add(tx);
                    }
                } else {
                    for (VentaPago p : pagos) {
                        String metodo = p.getMetodopago() != null && p.getMetodopago().getNombre() != null
                                ? p.getMetodopago().getNombre().toUpperCase()
                                : "EFECTIVO";
                        BigDecimal m = p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO;
                        if (metodo.contains("EFECTIVO")) {
                            ventasEfectivoBrutas = ventasEfectivoBrutas.add(m);
                            if (esAnulada) {
                                anulacionesEfectivo = anulacionesEfectivo.add(m);
                            }
                        } else if (!esAnulada) {
                            totalDigital = totalDigital.add(m);
                            Map<String, Object> tx = new LinkedHashMap<>();
                            tx.put("metodo", metodo);
                            tx.put("monto", m);
                            tx.put("codigoOperacion", p.getCodigoOperacion() != null ? p.getCodigoOperacion() : "");
                            tx.put("fecha", v.getFecha() != null ? v.getFecha() : "");
                            tx.put("cliente", clienteNombre);
                            digitales.add(tx);
                        }
                    }
                }
            }
        }

        // Teórico exacto de gaveta en efectivo: Saldo Inicial + Efectivo cobrado - Egresos por anulación en efectivo
        BigDecimal montoTeorico = saldoInicial
                .add(ventasEfectivoBrutas)
                .subtract(anulacionesEfectivo)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal ventasEfectivoNeto = ventasEfectivoBrutas.subtract(anulacionesEfectivo)
                .setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("idMovimiento", mov.getIdmovimiento());
        out.put("idcaja", mov.getCaja() != null ? mov.getCaja().getIdcaja() : null);
        out.put("nombreCaja", mov.getCaja() != null ? mov.getCaja().getNombre() : "Caja");
        out.put("nombreCajero", mov.getUsuario() != null ? (mov.getUsuario().getNombre() + " " + mov.getUsuario().getApellido()).trim() : "Cajero");
        out.put("fhApertura", mov.getFh_apertura());
        out.put("saldoInicial", saldoInicial);
        out.put("ventasEfectivo", ventasEfectivoBrutas.setScale(2, RoundingMode.HALF_UP));
        out.put("anulacionesEgresos", anulacionesEfectivo.setScale(2, RoundingMode.HALF_UP));
        out.put("ventasEfectivoNeto", ventasEfectivoNeto);
        out.put("totalDigital", totalDigital.setScale(2, RoundingMode.HALF_UP));
        out.put("montoTeorico", montoTeorico);
        out.put("digitales", digitales);
        return out;
    }
}
