package com.charapita.sistema.util;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.charapita.sistema.config.EmpresaProperties;
import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.VentaPago;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.producto;
import com.charapita.sistema.entity.venta;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Generador de comprobantes electrónicos en formato PDF A4 utilizando OpenPDF.
 */
@Component
public class ComprobantePdfGenerator {

    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color COLOR_CAFE = new Color(74, 59, 50);
    private static final Color COLOR_ROJO = new Color(166, 58, 43);
    private static final Color COLOR_FONDO_SUAVE = new Color(248, 249, 250);
    private static final Color COLOR_BORDE = new Color(220, 220, 220);

    private final EmpresaProperties empresa;

    public ComprobantePdfGenerator(EmpresaProperties empresa) {
        this.empresa = empresa;
    }

    public byte[] generarPdfA4(ComprobanteElectronico comp, List<detalleventa> detalles, List<VentaPago> pagos) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, COLOR_CAFE);
            Font fontSub = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font fontBoxTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, COLOR_ROJO);
            Font fontBoxNum = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
            Font fontLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, COLOR_CAFE);
            Font fontVal = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
            Font fontTh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font fontTd = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
            Font fontTotalLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, COLOR_ROJO);
            Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY);

            String tipoTitulo = comp.getTipo() == TipoComprobanteDoc.FACTURA
                    ? "FACTURA ELECTRÓNICA"
                    : "BOLETA DE VENTA ELECTRÓNICA";
            String serieNum = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());

            // 1. Cabecera: Datos fiscales emisor + recuadro RUC/Comprobante
            PdfPTable header = new PdfPTable(new float[] {62f, 38f});
            header.setWidthPercentage(100);
            header.setSpacingAfter(14f);

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph(empresa.getRazonSocial(), fontTitulo));
            leftHeader.addElement(new Paragraph(empresa.getDireccion(), fontSub));
            leftHeader.addElement(new Paragraph(
                    empresa.getDistrito() + " - " + empresa.getProvincia() + " - " + empresa.getDepartamento(), fontSub));
            leftHeader.addElement(new Paragraph(
                    "Tel: " + empresa.getTelefono() + " | " + empresa.getCorreo(), fontSub));
            header.addCell(leftHeader);

            PdfPCell rightBox = new PdfPCell();
            rightBox.setBorderColor(COLOR_ROJO);
            rightBox.setBorderWidth(1.5f);
            rightBox.setPadding(10f);
            rightBox.setHorizontalAlignment(Element.ALIGN_CENTER);

            Paragraph pRuc = new Paragraph("R.U.C. " + empresa.getRuc(), fontBoxNum);
            pRuc.setAlignment(Element.ALIGN_CENTER);
            Paragraph pTipo = new Paragraph(tipoTitulo, fontBoxTitle);
            pTipo.setAlignment(Element.ALIGN_CENTER);
            Paragraph pNum = new Paragraph(serieNum, fontBoxNum);
            pNum.setAlignment(Element.ALIGN_CENTER);
            rightBox.addElement(pRuc);
            rightBox.addElement(pTipo);
            rightBox.addElement(pNum);
            header.addCell(rightBox);

            document.add(header);

            // 2. Metadatos de venta y cliente
            venta v = comp.getVenta();
            String cliNombre = (comp.getRazonSocialReceptor() != null && !comp.getRazonSocialReceptor().isBlank())
                    ? comp.getRazonSocialReceptor()
                    : "CLIENTE OCASIONAL";
            String cliDoc = (comp.getDocumentoReceptor() != null && !comp.getDocumentoReceptor().isBlank())
                    ? comp.getDocumentoReceptor()
                    : "-";
            String fechaStr = comp.getFechaEmision() != null ? comp.getFechaEmision().format(FECHA_FMT) : "-";
            String cajero = (v != null && v.getUsuario() != null)
                    ? ((v.getUsuario().getNombre() != null ? v.getUsuario().getNombre() : "")
                            + " " + (v.getUsuario().getApellido() != null ? v.getUsuario().getApellido() : "")).trim()
                    : "-";
            String nroTicket = (v != null && v.getNro_pedido() != null) ? v.getNro_pedido() : "-";
            String mediosPago = construirCadenaPagos(pagos, v);

            PdfPTable meta = new PdfPTable(new float[] {20f, 34f, 18f, 28f});
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(14f);
            addMetaPair(meta, "Señor(es):", cliNombre, "Fecha Emisión:", fechaStr, fontLabel, fontVal);
            addMetaPair(meta, "DNI / RUC:", cliDoc, "Cajero / Vend.:", cajero, fontLabel, fontVal);
            addMetaPair(meta, "Nro. Ticket:", nroTicket, "Moneda:", "SOLES (PEN)", fontLabel, fontVal);

            PdfPCell lblPago = new PdfPCell(new Phrase("Medio(s) Pago:", fontLabel));
            lblPago.setBackgroundColor(COLOR_FONDO_SUAVE);
            lblPago.setBorderColor(COLOR_BORDE);
            lblPago.setPadding(6f);
            meta.addCell(lblPago);

            PdfPCell valPago = new PdfPCell(new Phrase(mediosPago, fontVal));
            valPago.setColspan(3);
            valPago.setBackgroundColor(COLOR_FONDO_SUAVE);
            valPago.setBorderColor(COLOR_BORDE);
            valPago.setPadding(6f);
            meta.addCell(valPago);

            document.add(meta);

            // 3. Tabla de ítems
            PdfPTable items = new PdfPTable(new float[] {16f, 10f, 44f, 15f, 15f});
            items.setWidthPercentage(100);
            items.setSpacingAfter(12f);

            String[] headers = {"SKU", "CANT.", "DESCRIPCIÓN", "P. UNIT.", "IMPORTE"};
            int[] aligns = {Element.ALIGN_LEFT, Element.ALIGN_CENTER, Element.ALIGN_LEFT, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT};
            for (int i = 0; i < headers.length; i++) {
                PdfPCell th = new PdfPCell(new Phrase(headers[i], fontTh));
                th.setBackgroundColor(COLOR_CAFE);
                th.setBorderColor(COLOR_CAFE);
                th.setHorizontalAlignment(aligns[i]);
                th.setPadding(7f);
                items.addCell(th);
            }

            if (detalles != null) {
                for (detalleventa d : detalles) {
                    producto prod = d.getProducto();
                    String sku = (prod != null && prod.getSku() != null && !prod.getSku().isBlank())
                            ? prod.getSku()
                            : (prod != null ? "ID-" + prod.getIdproducto() : "-");
                    String desc = prod != null && prod.getNombre() != null ? prod.getNombre() : "Producto";
                    String cant = d.getCantidad() != null ? String.valueOf(d.getCantidad()) : "0";
                    String pu = "S/ " + fmt2(d.getPrecioU());
                    String imp = "S/ " + fmt2(d.getImporte());

                    addTdCell(items, sku, fontTd, Element.ALIGN_LEFT);
                    addTdCell(items, cant, fontTd, Element.ALIGN_CENTER);
                    addTdCell(items, desc, fontTd, Element.ALIGN_LEFT);
                    addTdCell(items, pu, fontTd, Element.ALIGN_RIGHT);
                    addTdCell(items, imp, fontTd, Element.ALIGN_RIGHT);
                }
            }
            document.add(items);

            // 4. Totales alineados a la derecha
            BigDecimal descVenta = (v != null && v.getMontoDescuento() != null)
                    ? v.getMontoDescuento().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            PdfPTable totals = new PdfPTable(new float[] {65f, 20f, 15f});
            totals.setWidthPercentage(100);
            totals.setSpacingAfter(10f);

            addTotalRow(totals, "OP. GRAVADA:", "S/ " + fmt2(comp.getSubtotal()), fontLabel, fontVal);
            addTotalRow(totals, "DESCUENTO:", "- S/ " + fmt2(descVenta), fontLabel, fontVal);
            addTotalRow(totals, "IGV (18%):", "S/ " + fmt2(comp.getIgv()), fontLabel, fontVal);
            addTotalRow(totals, "TOTAL A PAGAR:", "S/ " + fmt2(comp.getTotal()), fontTotalLabel, fontTotalLabel);

            document.add(totals);

            // 5. Monto en letras
            Paragraph son = new Paragraph("SON: " + MontoEnLetras.convertir(comp.getTotal()), fontLabel);
            son.setSpacingAfter(18f);
            document.add(son);

            // 6. Pie de página
            Paragraph pie = new Paragraph(
                    "Representación impresa de la " + tipoTitulo.toLowerCase() + " emitida por " + empresa.getRazonSocial() + ".",
                    fontFooter);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
            return baos.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF del comprobante: " + e.getMessage(), e);
        }
    }

    private String construirCadenaPagos(List<VentaPago> pagos, venta v) {
        if (pagos != null && !pagos.isEmpty()) {
            return pagos.stream().map(p -> {
                String nom = p.getMetodopago() != null ? p.getMetodopago().getNombre() : "Pago";
                String op = (p.getCodigoOperacion() != null && !p.getCodigoOperacion().isBlank())
                        ? " [Op: " + p.getCodigoOperacion().trim() + "]"
                        : "";
                return nom + " (S/ " + fmt2(p.getMonto()) + ")" + op;
            }).collect(Collectors.joining(" + "));
        }
        return (v != null && v.getMetodopago() != null) ? v.getMetodopago().getNombre() : "-";
    }

    private void addMetaPair(PdfPTable t, String l1, String v1, String l2, String v2, Font fl, Font fv) {
        for (String[] pair : new String[][] {{l1, v1}, {l2, v2}}) {
            PdfPCell cl = new PdfPCell(new Phrase(pair[0], fl));
            cl.setBackgroundColor(COLOR_FONDO_SUAVE);
            cl.setBorderColor(COLOR_BORDE);
            cl.setPadding(6f);
            t.addCell(cl);

            PdfPCell cv = new PdfPCell(new Phrase(pair[1], fv));
            cv.setBackgroundColor(COLOR_FONDO_SUAVE);
            cv.setBorderColor(COLOR_BORDE);
            cv.setPadding(6f);
            t.addCell(cv);
        }
    }

    private void addTdCell(PdfPTable t, String txt, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(txt, f));
        c.setHorizontalAlignment(align);
        c.setBorderColor(COLOR_BORDE);
        c.setPadding(6f);
        t.addCell(c);
    }

    private void addTotalRow(PdfPTable t, String label, String val, Font fl, Font fv) {
        PdfPCell spacer = new PdfPCell(new Phrase(""));
        spacer.setBorder(Rectangle.NO_BORDER);
        t.addCell(spacer);

        PdfPCell cl = new PdfPCell(new Phrase(label, fl));
        cl.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cl.setBorderColor(COLOR_BORDE);
        cl.setPadding(5f);
        t.addCell(cl);

        PdfPCell cv = new PdfPCell(new Phrase(val, fv));
        cv.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cv.setBorderColor(COLOR_BORDE);
        cv.setPadding(5f);
        t.addCell(cv);
    }

    private String fmt2(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
