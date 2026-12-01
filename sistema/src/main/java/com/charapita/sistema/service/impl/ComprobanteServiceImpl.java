package com.charapita.sistema.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.charapita.sistema.config.EmpresaProperties;
import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.EstadoVenta;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.ComprobanteElectronicoRepository;
import com.charapita.sistema.repository.VentaPagoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IComprobanteService;
import com.charapita.sistema.util.ComprobantePdfGenerator;
import com.charapita.sistema.util.MontoEnLetras;
import com.charapita.sistema.util.SunatDocumentoValidator;
import com.charapita.sistema.util.UblXmlGenerator;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class ComprobanteServiceImpl implements IComprobanteService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal LIMITE_BOLETA_SIN_DNI = new BigDecimal("700.00");
    private static final BigDecimal DIVISOR_IGV = new BigDecimal("1.18");

    private final ComprobanteElectronicoRepository comprobanteRepository;
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final VentaPagoRepository ventaPagoRepository;
    private final EmpresaProperties empresaProperties;
    private final UblXmlGenerator ublXmlGenerator;
    private final ComprobantePdfGenerator comprobantePdfGenerator;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:no-reply@charapita.pe}")
    private String mailFrom;

    public ComprobanteServiceImpl(
            ComprobanteElectronicoRepository comprobanteRepository,
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            VentaPagoRepository ventaPagoRepository,
            EmpresaProperties empresaProperties,
            UblXmlGenerator ublXmlGenerator,
            ComprobantePdfGenerator comprobantePdfGenerator,
            ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.comprobanteRepository = comprobanteRepository;
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.ventaPagoRepository = ventaPagoRepository;
        this.empresaProperties = empresaProperties;
        this.ublXmlGenerator = ublXmlGenerator;
        this.comprobantePdfGenerator = comprobantePdfGenerator;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Override
    @Transactional
    public ComprobanteElectronico emitir(
            Integer idVenta,
            TipoComprobanteDoc tipo,
            String documentoReceptor,
            String razonSocialReceptor) {
        if (idVenta == null) {
            throw new IllegalArgumentException("El ID de venta es obligatorio.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de comprobante (FACTURA o BOLETA) es obligatorio.");
        }

        // Serializa cualquier intento concurrente sobre la misma venta para evitar doble emisión
        venta venta = ventaRepository.findByIdForUpdate(idVenta)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + idVenta));

        if (venta.getEstadoVenta() == EstadoVenta.ANULADA || !venta.isEstado()) {
            throw new IllegalStateException("No se puede emitir comprobante para una venta anulada.");
        }

        if (comprobanteRepository.existsByVentaIdventa(idVenta)) {
            throw new IllegalStateException("Esta venta ya cuenta con un comprobante electrónico emitido.");
        }

        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        BigDecimal sumaDetalles = detalles.stream()
                .map(d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal total;
        boolean tieneDescuento = venta.getMontoDescuento() != null
                && venta.getMontoDescuento().compareTo(BigDecimal.ZERO) > 0;
        if (venta.getTotalNeto() != null && (venta.getTotalNeto().compareTo(BigDecimal.ZERO) > 0 || tieneDescuento)) {
            total = venta.getTotalNeto().setScale(2, RoundingMode.HALF_UP);
        } else {
            BigDecimal desc = venta.getMontoDescuento() != null ? venta.getMontoDescuento() : BigDecimal.ZERO;
            total = sumaDetalles.subtract(desc).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        }

        String docFinal = (documentoReceptor != null && !documentoReceptor.trim().isEmpty())
                ? documentoReceptor.trim()
                : (venta.getCliente() != null ? venta.getCliente().getNro_documento() : null);

        String razonFinal = (razonSocialReceptor != null && !razonSocialReceptor.trim().isEmpty())
                ? razonSocialReceptor.trim()
                : (venta.getCliente() != null && venta.getCliente().getRazonsocial() != null
                        ? venta.getCliente().getRazonsocial().trim()
                        : null);

        String serie;
        if (tipo == TipoComprobanteDoc.FACTURA) {
            if (!SunatDocumentoValidator.isRucValido(docFinal)) {
                throw new IllegalArgumentException("Para Factura se requiere un RUC válido según dígito verificador SUNAT (11 dígitos).");
            }
            if (razonFinal == null || razonFinal.isBlank()) {
                throw new IllegalArgumentException("Para Factura la razón social del receptor es obligatoria.");
            }
            serie = "F001";
        } else {
            if (total.compareTo(LIMITE_BOLETA_SIN_DNI) > 0) {
                if (!SunatDocumentoValidator.isDniValido(docFinal) && !SunatDocumentoValidator.isRucValido(docFinal)) {
                    throw new IllegalArgumentException("Para Boleta mayor a S/ 700.00 se requiere un DNI válido (8 dígitos) o RUC válido.");
                }
            }
            if (razonFinal == null || razonFinal.isBlank()) {
                razonFinal = "CLIENTE OCASIONAL";
            }
            serie = "B001";
        }

        int siguienteCorrelativo = comprobanteRepository.findFirstBySerieOrderByCorrelativoDesc(serie)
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
        comprobante.setRazonSocialReceptor(razonFinal);
        comprobante.setSubtotal(subtotal);
        comprobante.setIgv(igv);
        comprobante.setTotal(total);
        comprobante.setFechaEmision(LocalDateTime.now(ZONA_LIMA));

        return comprobanteRepository.save(comprobante);
    }

    @Override
    public List<ComprobanteElectronico> buscarPorVenta(Integer idVenta) {
        return comprobanteRepository.findByVentaIdventa(idVenta);
    }

    @Override
    public ComprobanteElectronico buscarPorId(Integer idComprobante) {
        return comprobanteRepository.findById(idComprobante)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarXmlUbl(Integer idComprobante) {
        ComprobanteElectronico comp = buscarPorId(idComprobante);
        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(comp.getVenta().getIdventa());
        return ublXmlGenerator.generarFacturaOBoletaXml(comp, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarPdfA4(Integer idComprobante) {
        ComprobanteElectronico comp = buscarPorId(idComprobante);
        Integer idVenta = comp.getVenta().getIdventa();
        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        List<VentaPago> pagos = ventaPagoRepository.findByVentaIdventa(idVenta);
        return comprobantePdfGenerator.generarPdfA4(comp, detalles, pagos);
    }

    @Override
    @Transactional(readOnly = true)
    public void enviarPorCorreo(Integer idComprobante, String correoDestino) {
        String correo = correoDestino != null ? correoDestino.trim() : "";
        if (correo.isEmpty() || !SunatDocumentoValidator.isCorreoValido(correo)) {
            throw new IllegalArgumentException("Ingrese un correo electrónico válido.");
        }

        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (mailHost == null || mailHost.isBlank() || sender == null) {
            throw new IllegalStateException("El servidor SMTP no está configurado. Defina MAIL_HOST, MAIL_USERNAME y MAIL_PASSWORD.");
        }

        ComprobanteElectronico comp = buscarPorId(idComprobante);
        Integer idVenta = comp.getVenta().getIdventa();
        List<detalleventa> detalles = detalleventaRepository.findByVentaIdventa(idVenta);
        List<VentaPago> pagos = ventaPagoRepository.findByVentaIdventa(idVenta);

        byte[] pdfBytes = comprobantePdfGenerator.generarPdfA4(comp, detalles, pagos);
        byte[] xmlBytes = ublXmlGenerator.generarFacturaOBoletaXml(comp, detalles);

        String correlativo8 = String.format("%08d", comp.getCorrelativo());
        String numeroComp = comp.getSerie() + "-" + correlativo8;
        String tipoCodigo = comp.getTipo() == TipoComprobanteDoc.FACTURA ? "01" : "03";
        String tipoTitulo = comp.getTipo() == TipoComprobanteDoc.FACTURA ? "Factura Electrónica" : "Boleta Electrónica";
        String pdfNombre = numeroComp + ".pdf";
        String xmlNombre = empresaProperties.getRuc() + "-" + tipoCodigo + "-" + numeroComp + ".xml";

        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom != null && !mailFrom.isBlank() ? mailFrom : "no-reply@charapita.pe");
            helper.setTo(correo);
            helper.setSubject(tipoTitulo + " " + numeroComp + " - " + empresaProperties.getRazonSocial());

            String cuerpoHtml = "<div style=\"font-family:Arial,sans-serif;color:#333;line-height:1.5;\">"
                    + "<h3 style=\"color:#4A3B32;margin-bottom:6px;\">" + empresaProperties.getRazonSocial() + "</h3>"
                    + "<p>Estimado(a) <strong>" + (comp.getRazonSocialReceptor() != null ? comp.getRazonSocialReceptor() : "Cliente") + "</strong>,</p>"
                    + "<p>Adjuntamos su <strong>" + tipoTitulo + " " + numeroComp + "</strong> en formato PDF y XML UBL 2.1.</p>"
                    + "<p><strong>Importe Total:</strong> S/ " + comp.getTotal().setScale(2, RoundingMode.HALF_UP)
                    + "<br><strong>Son:</strong> " + MontoEnLetras.convertir(comp.getTotal()) + "</p>"
                    + "<p style=\"font-size:12px;color:#666;\">RUC Emisor: " + empresaProperties.getRuc() + " | " + empresaProperties.getDireccion() + "</p>"
                    + "</div>";
            helper.setText(cuerpoHtml, true);
            helper.addAttachment(pdfNombre, new ByteArrayResource(pdfBytes), "application/pdf");
            helper.addAttachment(xmlNombre, new ByteArrayResource(xmlBytes), "application/xml");

            sender.send(message);
        } catch (MessagingException | MailException e) {
            throw new IllegalStateException("No se pudo enviar el comprobante por correo: " + e.getMessage(), e);
        }
    }
}
