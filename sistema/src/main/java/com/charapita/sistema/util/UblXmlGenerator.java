package com.charapita.sistema.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Component;

import com.charapita.sistema.config.EmpresaProperties;
import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.TipoComprobanteDoc;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.producto;

/**
 * Generador de XML UBL 2.1 conforme al estándar de comprobantes electrónicos SUNAT (Perú).
 */
@Component
public class UblXmlGenerator {

    private static final BigDecimal DIVISOR_IGV = new BigDecimal("1.18");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final EmpresaProperties empresa;

    public UblXmlGenerator(EmpresaProperties empresa) {
        this.empresa = empresa;
    }

    public byte[] generarFacturaOBoletaXml(ComprobanteElectronico comp, List<detalleventa> detalles) {
        String serieCorrelativo = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        String tipoCodigo = comp.getTipo() == TipoComprobanteDoc.FACTURA ? "01" : "03";
        LocalDateTime fecha = comp.getFechaEmision() != null ? comp.getFechaEmision() : LocalDateTime.now();

        String docReceptorRaw = comp.getDocumentoReceptor() != null ? comp.getDocumentoReceptor().trim() : "";
        String docReceptor = docReceptorRaw.isEmpty() ? "00000000" : docReceptorRaw;
        String schemeReceptor = docReceptor.length() == 11 ? "6" : (docReceptor.length() == 8 ? "1" : "0");
        String razonReceptor = (comp.getRazonSocialReceptor() != null && !comp.getRazonSocialReceptor().isBlank())
                ? comp.getRazonSocialReceptor().trim()
                : "CLIENTE OCASIONAL";

        BigDecimal total = comp.getTotal() != null ? comp.getTotal().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal subtotalNeto = comp.getSubtotal() != null ? comp.getSubtotal().setScale(2, RoundingMode.HALF_UP)
                : total.divide(DIVISOR_IGV, 2, RoundingMode.HALF_UP);
        BigDecimal igv = comp.getIgv() != null ? comp.getIgv().setScale(2, RoundingMode.HALF_UP)
                : total.subtract(subtotalNeto).setScale(2, RoundingMode.HALF_UP);

        BigDecimal montoDescuento = (comp.getVenta() != null && comp.getVenta().getMontoDescuento() != null)
                ? comp.getVenta().getMontoDescuento().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        StringBuilder linesXml = new StringBuilder();
        BigDecimal sumaExtensionBruta = BigDecimal.ZERO;
        int lineNum = 1;

        for (detalleventa det : detalles) {
            producto prod = det.getProducto();
            int cantInt = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal cantidad = BigDecimal.valueOf(cantInt);
            BigDecimal precioUnitConIgv = det.getPrecioU() != null
                    ? det.getPrecioU().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal importeConIgv = det.getImporte() != null
                    ? det.getImporte().setScale(2, RoundingMode.HALF_UP)
                    : precioUnitConIgv.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);

            BigDecimal lineExtSinIgv = importeConIgv.divide(DIVISOR_IGV, 2, RoundingMode.HALF_UP);
            BigDecimal lineIgv = importeConIgv.subtract(lineExtSinIgv).setScale(2, RoundingMode.HALF_UP);
            BigDecimal valorUnitSinIgv = precioUnitConIgv.divide(DIVISOR_IGV, 6, RoundingMode.HALF_UP);
            sumaExtensionBruta = sumaExtensionBruta.add(lineExtSinIgv);

            String sku = (prod != null && prod.getSku() != null && !prod.getSku().isBlank())
                    ? prod.getSku().trim()
                    : "PROD-" + (prod != null ? prod.getIdproducto() : lineNum);
            String descProd = (prod != null && prod.getNombre() != null) ? prod.getNombre().trim() : "Producto";

            linesXml.append("  <cac:InvoiceLine>\n")
                    .append("    <cbc:ID>").append(lineNum++).append("</cbc:ID>\n")
                    .append("    <cbc:InvoicedQuantity unitCode=\"NIU\">").append(cantInt).append("</cbc:InvoicedQuantity>\n")
                    .append("    <cbc:LineExtensionAmount currencyID=\"PEN\">").append(fmt2(lineExtSinIgv)).append("</cbc:LineExtensionAmount>\n")
                    .append("    <cac:PricingReference>\n")
                    .append("      <cac:AlternativeConditionPrice>\n")
                    .append("        <cbc:PriceAmount currencyID=\"PEN\">").append(fmt2(precioUnitConIgv)).append("</cbc:PriceAmount>\n")
                    .append("        <cbc:PriceTypeCode>01</cbc:PriceTypeCode>\n")
                    .append("      </cac:AlternativeConditionPrice>\n")
                    .append("    </cac:PricingReference>\n")
                    .append("    <cac:TaxTotal>\n")
                    .append("      <cbc:TaxAmount currencyID=\"PEN\">").append(fmt2(lineIgv)).append("</cbc:TaxAmount>\n")
                    .append("      <cac:TaxSubtotal>\n")
                    .append("        <cbc:TaxableAmount currencyID=\"PEN\">").append(fmt2(lineExtSinIgv)).append("</cbc:TaxableAmount>\n")
                    .append("        <cbc:TaxAmount currencyID=\"PEN\">").append(fmt2(lineIgv)).append("</cbc:TaxAmount>\n")
                    .append("        <cac:TaxCategory>\n")
                    .append("          <cbc:Percent>18.00</cbc:Percent>\n")
                    .append("          <cbc:TaxExemptionReasonCode>10</cbc:TaxExemptionReasonCode>\n")
                    .append("          <cac:TaxScheme>\n")
                    .append("            <cbc:ID>1000</cbc:ID>\n")
                    .append("            <cbc:Name>IGV</cbc:Name>\n")
                    .append("            <cbc:TaxTypeCode>VAT</cbc:TaxTypeCode>\n")
                    .append("          </cac:TaxScheme>\n")
                    .append("        </cac:TaxCategory>\n")
                    .append("      </cac:TaxSubtotal>\n")
                    .append("    </cac:TaxTotal>\n")
                    .append("    <cac:Item>\n")
                    .append("      <cbc:Description>").append(xmlEscape(descProd)).append("</cbc:Description>\n")
                    .append("      <cac:SellersItemIdentification>\n")
                    .append("        <cbc:ID>").append(xmlEscape(sku)).append("</cbc:ID>\n")
                    .append("      </cac:SellersItemIdentification>\n")
                    .append("    </cac:Item>\n")
                    .append("    <cac:Price>\n")
                    .append("      <cbc:PriceAmount currencyID=\"PEN\">").append(valorUnitSinIgv.toPlainString()).append("</cbc:PriceAmount>\n")
                    .append("    </cac:Price>\n")
                    .append("  </cac:InvoiceLine>\n");
        }

        BigDecimal descuentoSinIgv = BigDecimal.ZERO;
        BigDecimal lineExtensionTotal = subtotalNeto;
        StringBuilder allowanceXml = new StringBuilder();
        if (montoDescuento.compareTo(BigDecimal.ZERO) > 0) {
            descuentoSinIgv = sumaExtensionBruta.subtract(subtotalNeto).max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            lineExtensionTotal = sumaExtensionBruta.compareTo(BigDecimal.ZERO) > 0
                    ? sumaExtensionBruta.setScale(2, RoundingMode.HALF_UP)
                    : subtotalNeto.add(descuentoSinIgv);

            allowanceXml.append("  <cac:AllowanceCharge>\n")
                    .append("    <cbc:ChargeIndicator>false</cbc:ChargeIndicator>\n")
                    .append("    <cbc:AllowanceChargeReasonCode>02</cbc:AllowanceChargeReasonCode>\n")
                    .append("    <cbc:Amount currencyID=\"PEN\">").append(fmt2(descuentoSinIgv)).append("</cbc:Amount>\n")
                    .append("    <cbc:BaseAmount currencyID=\"PEN\">").append(fmt2(lineExtensionTotal)).append("</cbc:BaseAmount>\n")
                    .append("  </cac:AllowanceCharge>\n");
        }

        StringBuilder xml = new StringBuilder(2048);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<Invoice xmlns=\"urn:oasis:names:specification:ubl:schema:xsd:Invoice-2\"\n")
                .append("         xmlns:cac=\"urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2\"\n")
                .append("         xmlns:cbc=\"urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2\">\n")
                .append("  <cbc:UBLVersionID>2.1</cbc:UBLVersionID>\n")
                .append("  <cbc:CustomizationID>2.0</cbc:CustomizationID>\n")
                .append("  <cbc:ID>").append(xmlEscape(serieCorrelativo)).append("</cbc:ID>\n")
                .append("  <cbc:IssueDate>").append(fecha.format(DATE_FMT)).append("</cbc:IssueDate>\n")
                .append("  <cbc:IssueTime>").append(fecha.format(TIME_FMT)).append("</cbc:IssueTime>\n")
                .append("  <cbc:InvoiceTypeCode listID=\"0101\">").append(tipoCodigo).append("</cbc:InvoiceTypeCode>\n")
                .append("  <cbc:Note languageLocaleID=\"1000\">").append(xmlEscape(MontoEnLetras.convertir(total))).append("</cbc:Note>\n")
                .append("  <cbc:DocumentCurrencyCode>PEN</cbc:DocumentCurrencyCode>\n")
                .append("  <cac:Signature>\n")
                .append("    <cbc:ID>").append(xmlEscape(serieCorrelativo)).append("</cbc:ID>\n")
                .append("    <cac:SignatoryParty>\n")
                .append("      <cac:PartyIdentification>\n")
                .append("        <cbc:ID>").append(xmlEscape(empresa.getRuc())).append("</cbc:ID>\n")
                .append("      </cac:PartyIdentification>\n")
                .append("      <cac:PartyName>\n")
                .append("        <cbc:Name>").append(xmlEscape(empresa.getRazonSocial())).append("</cbc:Name>\n")
                .append("      </cac:PartyName>\n")
                .append("    </cac:SignatoryParty>\n")
                .append("    <cac:DigitalSignatureAttachment>\n")
                .append("      <cac:ExternalReference>\n")
                .append("        <cbc:URI>#CharapitaSign</cbc:URI>\n")
                .append("      </cac:ExternalReference>\n")
                .append("    </cac:DigitalSignatureAttachment>\n")
                .append("  </cac:Signature>\n")
                .append("  <cac:AccountingSupplierParty>\n")
                .append("    <cac:Party>\n")
                .append("      <cac:PartyIdentification>\n")
                .append("        <cbc:ID schemeID=\"6\">").append(xmlEscape(empresa.getRuc())).append("</cbc:ID>\n")
                .append("      </cac:PartyIdentification>\n")
                .append("      <cac:PartyName>\n")
                .append("        <cbc:Name>").append(xmlEscape(empresa.getNombreComercial())).append("</cbc:Name>\n")
                .append("      </cac:PartyName>\n")
                .append("      <cac:PartyLegalEntity>\n")
                .append("        <cbc:RegistrationName>").append(xmlEscape(empresa.getRazonSocial())).append("</cbc:RegistrationName>\n")
                .append("        <cac:RegistrationAddress>\n")
                .append("          <cbc:ID>").append(xmlEscape(empresa.getUbigeo())).append("</cbc:ID>\n")
                .append("          <cbc:AddressTypeCode>0000</cbc:AddressTypeCode>\n")
                .append("          <cbc:CityName>").append(xmlEscape(empresa.getProvincia())).append("</cbc:CityName>\n")
                .append("          <cbc:CountrySubentity>").append(xmlEscape(empresa.getDepartamento())).append("</cbc:CountrySubentity>\n")
                .append("          <cbc:District>").append(xmlEscape(empresa.getDistrito())).append("</cbc:District>\n")
                .append("          <cac:AddressLine>\n")
                .append("            <cbc:Line>").append(xmlEscape(empresa.getDireccion())).append("</cbc:Line>\n")
                .append("          </cac:AddressLine>\n")
                .append("          <cac:Country>\n")
                .append("            <cbc:IdentificationCode>").append(xmlEscape(empresa.getPais())).append("</cbc:IdentificationCode>\n")
                .append("          </cac:Country>\n")
                .append("        </cac:RegistrationAddress>\n")
                .append("      </cac:PartyLegalEntity>\n")
                .append("    </cac:Party>\n")
                .append("  </cac:AccountingSupplierParty>\n")
                .append("  <cac:AccountingCustomerParty>\n")
                .append("    <cac:Party>\n")
                .append("      <cac:PartyIdentification>\n")
                .append("        <cbc:ID schemeID=\"").append(schemeReceptor).append("\">").append(xmlEscape(docReceptor)).append("</cbc:ID>\n")
                .append("      </cac:PartyIdentification>\n")
                .append("      <cac:PartyLegalEntity>\n")
                .append("        <cbc:RegistrationName>").append(xmlEscape(razonReceptor)).append("</cbc:RegistrationName>\n")
                .append("      </cac:PartyLegalEntity>\n")
                .append("    </cac:Party>\n")
                .append("  </cac:AccountingCustomerParty>\n")
                .append(allowanceXml)
                .append("  <cac:TaxTotal>\n")
                .append("    <cbc:TaxAmount currencyID=\"PEN\">").append(fmt2(igv)).append("</cbc:TaxAmount>\n")
                .append("    <cac:TaxSubtotal>\n")
                .append("      <cbc:TaxableAmount currencyID=\"PEN\">").append(fmt2(subtotalNeto)).append("</cbc:TaxableAmount>\n")
                .append("      <cbc:TaxAmount currencyID=\"PEN\">").append(fmt2(igv)).append("</cbc:TaxAmount>\n")
                .append("      <cac:TaxCategory>\n")
                .append("        <cac:TaxScheme>\n")
                .append("          <cbc:ID>1000</cbc:ID>\n")
                .append("          <cbc:Name>IGV</cbc:Name>\n")
                .append("          <cbc:TaxTypeCode>VAT</cbc:TaxTypeCode>\n")
                .append("        </cac:TaxScheme>\n")
                .append("      </cac:TaxCategory>\n")
                .append("    </cac:TaxSubtotal>\n")
                .append("  </cac:TaxTotal>\n")
                .append("  <cac:LegalMonetaryTotal>\n")
                .append("    <cbc:LineExtensionAmount currencyID=\"PEN\">").append(fmt2(lineExtensionTotal)).append("</cbc:LineExtensionAmount>\n")
                .append("    <cbc:TaxInclusiveAmount currencyID=\"PEN\">").append(fmt2(total)).append("</cbc:TaxInclusiveAmount>\n")
                .append("    <cbc:AllowanceTotalAmount currencyID=\"PEN\">").append(fmt2(descuentoSinIgv)).append("</cbc:AllowanceTotalAmount>\n")
                .append("    <cbc:PayableAmount currencyID=\"PEN\">").append(fmt2(total)).append("</cbc:PayableAmount>\n")
                .append("  </cac:LegalMonetaryTotal>\n")
                .append(linesXml)
                .append("</Invoice>\n");

        return xml.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String fmt2(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String xmlEscape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
