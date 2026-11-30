package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.caja;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.movimientocaja;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.cajaRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IcajaService;

@Service
public class cajaserviceImpl implements IcajaService {
    private final cajaRepository cajaRepository;
    private final movimientocajaRepository movimientocajaRepository;
    private final ventaRepository ventaRepository;
    private final VentaPagoRepository ventaPagoRepository;
    private final detalleventaRepository detalleventaRepository;

    public cajaserviceImpl(
            cajaRepository cajaRepository,
            movimientocajaRepository movimientocajaRepository,
            ventaRepository ventaRepository,
            VentaPagoRepository ventaPagoRepository,
            detalleventaRepository detalleventaRepository) {
        this.cajaRepository = cajaRepository;
        this.movimientocajaRepository = movimientocajaRepository;
        this.ventaRepository = ventaRepository;
        this.ventaPagoRepository = ventaPagoRepository;
        this.detalleventaRepository = detalleventaRepository;
    }

    @Override
    public List<caja> listarcajas() {
        return cajaRepository.findAll();
    }

    @Override
    public caja guardarcaja(caja caja) {
        return cajaRepository.save(caja);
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
        movimientocajaRepository.aperturarCaja(null, idcaja, idUsuario, montoInicial);
        movimientocaja activa = movimientocajaRepository.buscarCajaActivaPorUsuario(idUsuario)
                .orElseThrow(() -> new IllegalStateException("No se pudo confirmar la apertura de caja."));
        if (activa.getMontoTeorico() == null) {
            activa.setMontoTeorico(BigDecimal.valueOf(montoInicial).setScale(2, RoundingMode.HALF_UP));
            activa = movimientocajaRepository.save(activa);
        }
        return activa;
    }

    @Override
    @Transactional
    public Map<String, Object> cerrarcaja(Integer idMovimiento, Double montoFinal) {
        if (idMovimiento == null || montoFinal == null || montoFinal < 0) {
            throw new IllegalArgumentException("El movimiento y el monto final contado son obligatorios.");
        }
        movimientocaja mov = movimientocajaRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento de caja no encontrado."));
        if (mov.getFh_cierre() != null) {
            throw new IllegalStateException("Esta caja ya fue cerrada.");
        }

        Map<String, Object> resumen = calcularResumenTurno(mov);
        BigDecimal montoTeorico = (BigDecimal) resumen.get("montoTeorico");
        BigDecimal montoReal = BigDecimal.valueOf(montoFinal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferencia = montoReal.subtract(montoTeorico).setScale(2, RoundingMode.HALF_UP);

        movimientocajaRepository.cerrarCaja(idMovimiento, montoFinal);

        movimientocaja cerrado = movimientocajaRepository.findById(idMovimiento).orElse(mov);
        cerrado.setMontoTeorico(montoTeorico);
        cerrado.setMontofinal(montoReal);
        cerrado.setDiferencia(diferencia);
        if (cerrado.getFh_cierre() == null) {
            cerrado.setFh_cierre(LocalDateTime.now());
        }
        movimientocajaRepository.save(cerrado);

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
    public Map<String, Object> obtenerResumenActivoPorUsuario(Integer idUsuario) {
        movimientocaja mov = movimientocajaRepository.buscarCajaActivaPorUsuario(idUsuario)
                .orElseThrow(() -> new IllegalStateException("No hay caja abierta para el usuario."));
        return calcularResumenTurno(mov);
    }

    private Map<String, Object> calcularResumenTurno(movimientocaja mov) {
        BigDecimal saldoInicial = mov.getMontoinicial() != null
                ? mov.getMontoinicial().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        LocalDateTime apertura = mov.getFh_apertura();
        Integer idUsuario = mov.getUsuario() != null ? mov.getUsuario().getIdusuario() : null;

        BigDecimal ventasEfectivo = BigDecimal.ZERO;
        BigDecimal anulacionesEgresos = BigDecimal.ZERO;
        List<Map<String, Object>> digitales = new ArrayList<>();

        List<venta> ventasTurno = ventaRepository.findAll().stream()
                .filter(v -> idUsuario == null || (v.getUsuario() != null && v.getUsuario().getIdusuario() == idUsuario))
                .filter(v -> {
                    if (apertura == null || v.getFecha() == null) return true;
                    try {
                        LocalDateTime fv = LocalDateTime.parse(v.getFecha().replace(" ", "T").substring(0, 19));
                        return !fv.isBefore(apertura);
                    } catch (Exception e) {
                        return true;
                    }
                })
                .toList();

        for (venta v : ventasTurno) {
            List<VentaPago> pagos = ventaPagoRepository.findByVentaIdventa(v.getIdventa());
            boolean esAnulada = v.getEstadoVenta() == EstadoVenta.ANULADA || !v.isEstado();

            if (pagos.isEmpty()) {
                BigDecimal totalV = detalleventaRepository.findByVentaIdventa(v.getIdventa()).stream()
                        .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                String metodo = v.getMetodopago() != null && v.getMetodopago().getNombre() != null
                        ? v.getMetodopago().getNombre().toUpperCase()
                        : "EFECTIVO";
                if (metodo.contains("EFECTIVO")) {
                    if (esAnulada) anulacionesEgresos = anulacionesEgresos.add(totalV);
                    else ventasEfectivo = ventasEfectivo.add(totalV);
                } else if (!esAnulada) {
                    digitales.add(Map.of(
                            "metodo", metodo,
                            "monto", totalV,
                            "fecha", v.getFecha() != null ? v.getFecha() : "",
                            "cliente", v.getCliente() != null ? (v.getCliente().getNombre() != null ? v.getCliente().getNombre() : "Cliente") : "Ocasional"
                    ));
                }
            } else {
                for (VentaPago p : pagos) {
                    String metodo = p.getMetodopago() != null && p.getMetodopago().getNombre() != null
                            ? p.getMetodopago().getNombre().toUpperCase()
                            : "EFECTIVO";
                    BigDecimal m = p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO;
                    if (metodo.contains("EFECTIVO")) {
                        if (esAnulada) anulacionesEgresos = anulacionesEgresos.add(m);
                        else ventasEfectivo = ventasEfectivo.add(m);
                    } else if (!esAnulada) {
                        digitales.add(Map.of(
                                "metodo", metodo,
                                "monto", m,
                                "fecha", v.getFecha() != null ? v.getFecha() : "",
                                "cliente", v.getCliente() != null ? (v.getCliente().getNombre() != null ? v.getCliente().getNombre() : "Cliente") : "Ocasional"
                        ));
                    }
                }
            }
        }

        BigDecimal montoTeorico = saldoInicial.add(ventasEfectivo).subtract(anulacionesEgresos).setScale(2, RoundingMode.HALF_UP);
        if (mov.getMontoTeorico() != null && ventasTurno.isEmpty()) {
            montoTeorico = mov.getMontoTeorico().setScale(2, RoundingMode.HALF_UP);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("idMovimiento", mov.getIdmovimiento());
        out.put("idcaja", mov.getCaja() != null ? mov.getCaja().getIdcaja() : null);
        out.put("nombreCaja", mov.getCaja() != null ? mov.getCaja().getNombre() : "Caja");
        out.put("nombreCajero", mov.getUsuario() != null ? (mov.getUsuario().getNombre() + " " + mov.getUsuario().getApellido()).trim() : "Cajero");
        out.put("fhApertura", mov.getFh_apertura());
        out.put("saldoInicial", saldoInicial);
        out.put("ventasEfectivo", ventasEfectivo.setScale(2, RoundingMode.HALF_UP));
        out.put("anulacionesEgresos", anulacionesEgresos.setScale(2, RoundingMode.HALF_UP));
        out.put("montoTeorico", montoTeorico);
        out.put("digitales", digitales);
        return out;
    }
}
