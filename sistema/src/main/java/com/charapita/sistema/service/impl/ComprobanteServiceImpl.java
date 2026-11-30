package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IComprobanteService;

@Service
public class ComprobanteServiceImpl implements IComprobanteService {

    private static final BigDecimal LIMITE_BOLETA_SIN_DNI = new BigDecimal("700.00");
    private static final BigDecimal DIVISOR_IGV = new BigDecimal("1.18");

    private final ComprobanteElectronicoRepository comprobanteRepository;
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;

    public ComprobanteServiceImpl(
            ComprobanteElectronicoRepository comprobanteRepository,
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository) {
        this.comprobanteRepository = comprobanteRepository;
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
    }

    @Override
    @Transactional
    public ComprobanteElectronico emitir(
            Integer idVenta,
            TipoComprobanteDoc tipo,
            String documentoReceptor,
            String razonSocialReceptor) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de comprobante (FACTURA o BOLETA) es obligatorio.");
        }

        venta venta = ventaRepository.findById(idVenta)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + idVenta));

        if (venta.getEstadoVenta() == EstadoVenta.ANULADA) {
            throw new IllegalStateException("No se puede emitir comprobante para una venta anulada.");
        }

        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        BigDecimal total = detalles.stream()
                .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        String docFinal = (documentoReceptor != null && !documentoReceptor.trim().isEmpty())
                ? documentoReceptor.trim()
                : (venta.getCliente() != null ? venta.getCliente().getNro_documento() : null);

        String serie;
        if (tipo == TipoComprobanteDoc.FACTURA) {
            if (docFinal == null || !docFinal.matches("^(10|20)[0-9]{9}$")) {
                throw new IllegalArgumentException("Para Factura se requiere un RUC válido de 11 dígitos que inicie en 10 o 20.");
            }
            serie = "F001";
        } else {
            if (total.compareTo(LIMITE_BOLETA_SIN_DNI) > 0) {
                if (docFinal == null || !docFinal.matches("^[0-9]{8}$")) {
                    throw new IllegalArgumentException("Para Boleta mayor a S/ 700.00 se requiere un DNI válido de 8 dígitos.");
                }
            }
            serie = "B001";
        }

        int siguienteCorrelativo = comprobanteRepository.findTopBySerieOrderByCorrelativoDesc(serie)
                .map(c -> c.getCorrelativo() + 1)
                .orElse(1);

        BigDecimal subtotal = total.divide(DIVISOR_IGV, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);

        ComprobanteElectronico comprobante = new ComprobanteElectronico();
        comprobante.setVenta(venta);
        comprobante.setTipo(tipo);
        comprobante.setSerie(serie);
        comprobante.setCorrelativo(siguienteCorrelativo);
        comprobante.setDocumentoReceptor(docFinal);
        comprobante.setRazonSocialReceptor(
                razonSocialReceptor != null && !razonSocialReceptor.trim().isEmpty()
                        ? razonSocialReceptor.trim()
                        : (venta.getCliente() != null ? venta.getCliente().getRazonsocial() : null));
        comprobante.setSubtotal(subtotal);
        comprobante.setIgv(igv);
        comprobante.setTotal(total);
        comprobante.setFechaEmision(LocalDateTime.now());

        return comprobanteRepository.save(comprobante);
    }

    @Override
    public List<ComprobanteElectronico> buscarPorVenta(Integer idVenta) {
        return comprobanteRepository.findByVentaIdventa(idVenta);
    }
}
