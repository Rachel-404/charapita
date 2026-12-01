package com.charapita.sistema.controller;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.charapita.sistema.config.EmpresaProperties;
import com.charapita.sistema.entity.Pedido;
import com.charapita.sistema.entity.detalleventa;
import com.charapita.sistema.entity.historial_acceso;
import com.charapita.sistema.entity.merma;
import com.charapita.sistema.entity.venta;
import com.charapita.sistema.repository.PedidoRepository;
import com.charapita.sistema.repository.detalleventaRepository;
import com.charapita.sistema.repository.inventarioRepository;
import com.charapita.sistema.repository.mermaRepository;
import com.charapita.sistema.repository.movimientocajaRepository;
import com.charapita.sistema.repository.ventaRepository;
import com.charapita.sistema.service.IhistorialService;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

@RestController
@RequestMapping("/api/reportes")
public class reporteController {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DM_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DMY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final IhistorialService historialService;
    private final ventaRepository ventaRepository;
    private final detalleventaRepository detalleventaRepository;
    private final PedidoRepository pedidoRepository;
    private final inventarioRepository inventarioRepository;
    private final mermaRepository mermaRepository;
    private final movimientocajaRepository movimientocajaRepository;
    private final EmpresaProperties empresaProperties;

    public reporteController(
            IhistorialService historialService,
            ventaRepository ventaRepository,
            detalleventaRepository detalleventaRepository,
            PedidoRepository pedidoRepository,
            inventarioRepository inventarioRepository,
            mermaRepository mermaRepository,
            movimientocajaRepository movimientocajaRepository,
            EmpresaProperties empresaProperties) {
        this.historialService = historialService;
        this.ventaRepository = ventaRepository;
        this.detalleventaRepository = detalleventaRepository;
        this.pedidoRepository = pedidoRepository;
        this.inventarioRepository = inventarioRepository;
        this.mermaRepository = mermaRepository;
        this.movimientocajaRepository = movimientocajaRepository;
        this.empresaProperties = empresaProperties;
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @GetMapping("/accesos")
    public ResponseEntity<List<historial_acceso>> obtenerHistorial() {
        return ResponseEntity.ok(historialService.listarTodoOrdenadoPorFecha());
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPERVISOR', 'CONTADOR', 'ALMACENERO')")
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> obtenerDashboard() {
        LocalDate hoy = LocalDate.now(ZONA_LIMA);
        LocalDate ayer = hoy.minusDays(1);
        String desdeStr = hoy.minusDays(6).toString() + " 00:00:00";

        List<venta> ventasRecientes = ventaRepository.buscarVentasActivasDesde(desdeStr);
        Map<Integer, BigDecimal> brutoLegacy = cargarMontosLegacyEnLote(ventasRecientes);

        BigDecimal ventasHoy = BigDecimal.ZERO;
        BigDecimal ventasAyer = BigDecimal.ZERO;
        Map<LocalDate, BigDecimal> porDia = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            porDia.put(hoy.minusDays(i), BigDecimal.ZERO);
        }

        for (venta v : ventasRecientes) {
            LocalDate fechaV = parseFecha(v.getFecha());
            if (fechaV == null) {
                continue;
            }
            BigDecimal monto = resolverMontoNeto(v, brutoLegacy);
            if (fechaV.equals(hoy)) {
                ventasHoy = ventasHoy.add(monto);
            }
            if (fechaV.equals(ayer)) {
                ventasAyer = ventasAyer.add(monto);
            }
            if (porDia.containsKey(fechaV)) {
                porDia.put(fechaV, porDia.get(fechaV).add(monto));
            }
        }

        double variacion = 0.0;
        if (ventasAyer.compareTo(BigDecimal.ZERO) > 0) {
            variacion = ventasHoy.subtract(ventasAyer)
                    .divide(ventasAyer, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
        } else if (ventasHoy.compareTo(BigDecimal.ZERO) > 0) {
            variacion = 100.0;
        }

        BigDecimal saldoCaja = movimientocajaRepository.sumarSaldoCajasActivas();
        if (saldoCaja == null) {
            saldoCaja = BigDecimal.ZERO;
        }

        long alertasStock = inventarioRepository.contarAlertasStock();

        Map<String, BigDecimal> ventasPorCategoria = new LinkedHashMap<>();
        for (Object[] row : detalleventaRepository.sumarVentasPorCategoria()) {
            String cat = row[0] != null ? String.valueOf(row[0]) : "General";
            BigDecimal sum = row[1] instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            ventasPorCategoria.merge(cat, sum, BigDecimal::add);
        }

        List<Map<String, Object>> semanaList = porDia.entrySet().stream()
                .map(e -> Map.<String, Object>of("fecha", e.getKey().toString(), "total", e.getValue()))
                .toList();

        List<Map<String, Object>> categoriaList = ventasPorCategoria.entrySet().stream()
                .map(e -> Map.<String, Object>of("categoria", e.getKey(), "total", e.getValue()))
                .toList();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ventasDia", ventasHoy);
        resp.put("variacionVentas", Math.round(variacion * 10.0) / 10.0);
        resp.put("saldoCaja", saldoCaja);
        resp.put("alertasStock", alertasStock);
        resp.put("ventasSemana", semanaList);
        resp.put("ventasCategoria", categoriaList);
        return ResponseEntity.ok(resp);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO')")
    @GetMapping("/mermas-recientes")
    public ResponseEntity<List<Map<String, Object>>> obtenerMermasRecientes() {
        List<Map<String, Object>> out = mermaRepository.findTop10ByOrderByFechahoraDesc().stream().map(m -> {
            int cant = m.getCantidad() != null ? m.getCantidad() : 0;
            BigDecimal precio = (m.getProducto() != null && m.getProducto().getPrecio() != null)
                    ? m.getProducto().getPrecio()
                    : BigDecimal.ZERO;
            BigDecimal perdida = precio.multiply(BigDecimal.valueOf(cant)).setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idmerma", m.getIdmerma());
            item.put("fecha", m.getFechahora());
            item.put("producto", m.getProducto() != null ? m.getProducto().getNombre() : "Producto");
            item.put("sku", m.getProducto() != null ? m.getProducto().getSku() : null);
            item.put("cantidad", cant);
            item.put("motivo", m.getMotivomerma() != null ? m.getMotivomerma().getDescripcion() : "-");
            item.put("perdidaEstimada", perdida);
            return item;
        }).toList();
        return ResponseEntity.ok(out);
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @GetMapping("/productos")
    public ResponseEntity<Map<String, Object>> reporteProductos(
            @RequestParam(required = false) String inicio,
            @RequestParam(required = false) String fin,
            @RequestParam(required = false, defaultValue = "DIA") String agrupacion) {
        return ResponseEntity.ok(construirReporteIngresos(inicio, fin, agrupacion));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @GetMapping("/ingresos/pdf")
    public ResponseEntity<byte[]> exportarReporteIngresosPdf(
            @RequestParam(required = false) String inicio,
            @RequestParam(required = false) String fin,
            @RequestParam(required = false, defaultValue = "DIA") String agrupacion) {
        Map<String, Object> data = construirReporteIngresos(inicio, fin, agrupacion);
        String normAgrup = normalizarAgrupacion(agrupacion);
        byte[] pdfBytes = generarPdfIngresos(data, inicio, fin, normAgrup);

        String filename = "Reporte_Ingresos_" + normAgrup + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @SuppressWarnings("unchecked")
    private byte[] generarPdfIngresos(Map<String, Object> data, String inicio, String fin, String agrupacion) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Color cafe = new Color(74, 59, 50);
            Color rojo = new Color(166, 58, 43);
            Color gris = new Color(245, 245, 245);
            Color borde = new Color(210, 210, 210);

            Font fEmpresa = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, cafe);
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, rojo);
            Font fSec = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, cafe);
            Font fTh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font fTd = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
            Font fTdBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.BLACK);

            Paragraph pEmp = new Paragraph(empresaProperties.getRazonSocial() + " (RUC: " + empresaProperties.getRuc() + ")", fEmpresa);
            Paragraph pDir = new Paragraph(empresaProperties.getDireccion() + " | Generado: "
                    + LocalDateTime.now(ZONA_LIMA).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), fSub);
            Paragraph pTit = new Paragraph("REPORTE ANALÍTICO DE INGRESOS (" + agrupacion + ")", fTitulo);
            pTit.setSpacingBefore(8f);
            String rango = "Rango: " + (inicio != null && !inicio.isBlank() ? inicio : "Inicio")
                    + " al " + (fin != null && !fin.isBlank() ? fin : LocalDate.now(ZONA_LIMA).toString());
            Paragraph pRango = new Paragraph(rango, fSub);
            pRango.setSpacingAfter(12f);

            doc.add(pEmp);
            doc.add(pDir);
            doc.add(pTit);
            doc.add(pRango);

            PdfPTable kpiTbl = new PdfPTable(3);
            kpiTbl.setWidthPercentage(100);
            kpiTbl.setSpacingAfter(14f);
            addKpiBox(kpiTbl, "TOTAL CONSOLIDADO", "S/ " + fmtBd((BigDecimal) data.get("totalIngresos")), gris, borde, fSub, fTitulo);
            addKpiBox(kpiTbl, "VENTAS POS (" + data.get("totalVentasCount") + " tx)", "S/ " + fmtBd((BigDecimal) data.get("totalVentasSuma")), gris, borde, fSub, fSec);
            addKpiBox(kpiTbl, "PEDIDOS (" + data.get("totalPedidosCount") + " tx)", "S/ " + fmtBd((BigDecimal) data.get("totalPedidosSuma")), gris, borde, fSub, fSec);
            doc.add(kpiTbl);

            Paragraph pDet = new Paragraph("Detalle de Ingresos Agrupado por " + agrupacion, fSec);
            pDet.setSpacingAfter(6f);
            doc.add(pDet);

            PdfPTable tablaIng = new PdfPTable(new float[] {28f, 16f, 18f, 18f, 20f});
            tablaIng.setWidthPercentage(100);
            tablaIng.setSpacingAfter(14f);
            String[] colsIng = {"Período", "Transacciones", "Ventas POS (S/)", "Pedidos (S/)", "Total (S/)"};
            int[] algIng = {Element.ALIGN_LEFT, Element.ALIGN_CENTER, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT};
            for (int i = 0; i < colsIng.length; i++) {
                PdfPCell c = new PdfPCell(new Phrase(colsIng[i], fTh));
                c.setBackgroundColor(cafe);
                c.setBorderColor(cafe);
                c.setHorizontalAlignment(algIng[i]);
                c.setPadding(6f);
                tablaIng.addCell(c);
            }

            List<Map<String, Object>> detalle = (List<Map<String, Object>>) data.get("ingresosDetalle");
            if (detalle == null || detalle.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No hay ingresos registrados en el período.", fTd));
                empty.setColspan(5);
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(8f);
                empty.setBorderColor(borde);
                tablaIng.addCell(empty);
            } else {
                for (Map<String, Object> row : detalle) {
                    addCell(tablaIng, String.valueOf(row.getOrDefault("periodo", row.get("fecha"))), fTd, Element.ALIGN_LEFT, borde);
                    addCell(tablaIng, String.valueOf(row.getOrDefault("transacciones", 0)), fTd, Element.ALIGN_CENTER, borde);
                    addCell(tablaIng, "S/ " + fmtBd((BigDecimal) row.get("ventasTotal")), fTd, Element.ALIGN_RIGHT, borde);
                    addCell(tablaIng, "S/ " + fmtBd((BigDecimal) row.get("pedidosTotal")), fTd, Element.ALIGN_RIGHT, borde);
                    addCell(tablaIng, "S/ " + fmtBd((BigDecimal) row.get("total")), fTdBold, Element.ALIGN_RIGHT, borde);
                }
            }
            doc.add(tablaIng);

            List<Map<String, Object>> topVendidos = (List<Map<String, Object>>) data.get("topVendidos");
            if (topVendidos != null && !topVendidos.isEmpty()) {
                Paragraph pt = new Paragraph("Top 10 Productos Más Vendidos", fSec);
                pt.setSpacingAfter(6f);
                doc.add(pt);
                PdfPTable tTop = new PdfPTable(new float[] {75f, 25f});
                tTop.setWidthPercentage(100);
                tTop.setSpacingAfter(14f);
                addHeaderPair(tTop, "Producto", "Cantidad Vendida", cafe, fTh);
                for (Map<String, Object> row : topVendidos) {
                    addCell(tTop, String.valueOf(row.get("nombre")), fTd, Element.ALIGN_LEFT, borde);
                    addCell(tTop, String.valueOf(row.get("cantidad")), fTdBold, Element.ALIGN_RIGHT, borde);
                }
                doc.add(tTop);
            }

            List<Map<String, Object>> topMermas = (List<Map<String, Object>>) data.get("topMermas");
            if (topMermas != null && !topMermas.isEmpty()) {
                Paragraph pm = new Paragraph("Top Productos con Mermas", fSec);
                pm.setSpacingAfter(6f);
                doc.add(pm);
                PdfPTable tM = new PdfPTable(new float[] {75f, 25f});
                tM.setWidthPercentage(100);
                addHeaderPair(tM, "Producto", "Cantidad Mermada", cafe, fTh);
                for (Map<String, Object> row : topMermas) {
                    addCell(tM, String.valueOf(row.get("nombre")), fTd, Element.ALIGN_LEFT, borde);
                    addCell(tM, String.valueOf(row.get("cantidad")), fTdBold, Element.ALIGN_RIGHT, borde);
                }
                doc.add(tM);
            }

            doc.close();
            return baos.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF del reporte: " + e.getMessage(), e);
        }
    }

    private void addKpiBox(PdfPTable t, String titulo, String valor, Color bg, Color borde, Font ft, Font fv) {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(bg);
        c.setBorderColor(borde);
        c.setPadding(8f);
        Paragraph p1 = new Paragraph(titulo, ft);
        Paragraph p2 = new Paragraph(valor, fv);
        c.addElement(p1);
        c.addElement(p2);
        t.addCell(c);
    }

    private void addHeaderPair(PdfPTable t, String c1, String c2, Color cafe, Font fTh) {
        PdfPCell h1 = new PdfPCell(new Phrase(c1, fTh));
        h1.setBackgroundColor(cafe);
        h1.setBorderColor(cafe);
        h1.setPadding(6f);
        t.addCell(h1);
        PdfPCell h2 = new PdfPCell(new Phrase(c2, fTh));
        h2.setBackgroundColor(cafe);
        h2.setBorderColor(cafe);
        h2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        h2.setPadding(6f);
        t.addCell(h2);
    }

    private void addCell(PdfPTable t, String txt, Font f, int align, Color borde) {
        PdfPCell c = new PdfPCell(new Phrase(txt, f));
        c.setHorizontalAlignment(align);
        c.setBorderColor(borde);
        c.setPadding(5f);
        t.addCell(c);
    }

    private String fmtBd(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private Map<String, Object> construirReporteIngresos(String inicio, String fin, String agrupacion) {
        String normAgrup = normalizarAgrupacion(agrupacion);
        LocalDate dIni = parseDateParam(inicio);
        LocalDate dFin = parseDateParam(fin);
        String dIniStr = dIni != null ? dIni.toString() + " 00:00:00" : null;
        String dFinStr = dFin != null ? dFin.toString() + " 23:59:59" : null;
        LocalDateTime ldtIni = dIni != null ? dIni.atStartOfDay() : null;
        LocalDateTime ldtFin = dFin != null ? dFin.atTime(23, 59, 59) : null;

        List<venta> ventasValidas = ventaRepository.buscarVentasActivasPorRango(dIniStr, dFinStr);
        List<Integer> idsVentas = ventasValidas.stream().map(venta::getIdventa).toList();
        List<detalleventa> detalles = idsVentas.isEmpty()
                ? List.of()
                : detalleventaRepository.findByVentaIdventaIn(idsVentas);

        Map<Integer, BigDecimal> brutoPorVenta = detalles.stream()
                .collect(Collectors.groupingBy(
                        d -> d.getVenta().getIdventa(),
                        Collectors.reducing(BigDecimal.ZERO,
                                d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO,
                                BigDecimal::add)));

        Map<Integer, BigDecimal> montoNetoPorVenta = new LinkedHashMap<>();
        BigDecimal totalVentasSuma = BigDecimal.ZERO;
        for (venta v : ventasValidas) {
            BigDecimal neto = resolverMontoNeto(v, brutoPorVenta);
            montoNetoPorVenta.put(v.getIdventa(), neto);
            totalVentasSuma = totalVentasSuma.add(neto);
        }

        Map<String, Integer> topVendidosMap = new LinkedHashMap<>();
        for (detalleventa d : detalles) {
            String nombre = d.getProducto() != null ? d.getProducto().getNombre() : "Producto";
            topVendidosMap.merge(nombre, d.getCantidad() != null ? d.getCantidad() : 0, Integer::sum);
        }

        List<Pedido> pedidos = pedidoRepository.buscarNoCanceladosPorRango(ldtIni, ldtFin);

        BigDecimal totalPedidosSuma = pedidos.stream()
                .map(p -> p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Segmentación por período: [0]=ventas, [1]=pedidos
        Map<LocalDate, BigDecimal[]> ingresosPorBucket = new TreeMap<>();
        Map<LocalDate, Integer> transaccionesPorBucket = new TreeMap<>();

        for (venta v : ventasValidas) {
            LocalDate fv = parseFecha(v.getFecha());
            if (fv == null) {
                continue;
            }
            LocalDate bucket = calcularBucketPeriodo(fv, normAgrup);
            BigDecimal monto = montoNetoPorVenta.getOrDefault(v.getIdventa(), BigDecimal.ZERO);
            BigDecimal[] acc = ingresosPorBucket.computeIfAbsent(bucket, k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            acc[0] = acc[0].add(monto);
            transaccionesPorBucket.merge(bucket, 1, Integer::sum);
        }
        for (Pedido p : pedidos) {
            LocalDate fp = p.getFecha() != null ? p.getFecha().toLocalDate() : null;
            if (fp == null) {
                continue;
            }
            LocalDate bucket = calcularBucketPeriodo(fp, normAgrup);
            BigDecimal monto = p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO;
            BigDecimal[] acc = ingresosPorBucket.computeIfAbsent(bucket, k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            acc[1] = acc[1].add(monto);
            transaccionesPorBucket.merge(bucket, 1, Integer::sum);
        }

        List<Map<String, Object>> ingresosDetalle = ingresosPorBucket.entrySet().stream().map(e -> {
            String etiqueta = formatearBucketPeriodo(e.getKey(), normAgrup);
            BigDecimal vTot = e.getValue()[0].setScale(2, RoundingMode.HALF_UP);
            BigDecimal pTot = e.getValue()[1].setScale(2, RoundingMode.HALF_UP);
            BigDecimal tot = vTot.add(pTot).setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fecha", etiqueta);
            item.put("periodo", etiqueta);
            item.put("transacciones", transaccionesPorBucket.getOrDefault(e.getKey(), 0));
            item.put("ventasTotal", vTot);
            item.put("pedidosTotal", pTot);
            item.put("total", tot);
            return item;
        }).toList();

        Map<String, Integer> topMermasMap = new LinkedHashMap<>();
        for (merma m : mermaRepository.buscarPorRangoFecha(ldtIni, ldtFin)) {
            String nombre = m.getProducto() != null ? m.getProducto().getNombre() : "Producto";
            topMermasMap.merge(nombre, m.getCantidad() != null ? m.getCantidad() : 0, Integer::sum);
        }

        List<Map<String, Object>> topVendidos = topVendidosMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "cantidad", e.getValue()))
                .toList();

        List<Map<String, Object>> topMermas = topMermasMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> Map.<String, Object>of("nombre", e.getKey(), "cantidad", e.getValue()))
                .toList();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("agrupacion", normAgrup);
        resp.put("totalVentasSuma", totalVentasSuma.setScale(2, RoundingMode.HALF_UP));
        resp.put("totalVentasCount", ventasValidas.size());
        resp.put("totalPedidosSuma", totalPedidosSuma.setScale(2, RoundingMode.HALF_UP));
        resp.put("totalPedidosCount", pedidos.size());
        resp.put("totalIngresos", totalVentasSuma.add(totalPedidosSuma).setScale(2, RoundingMode.HALF_UP));
        resp.put("ingresosDetalle", ingresosDetalle);
        resp.put("topVendidos", topVendidos);
        resp.put("topMermas", topMermas);
        return resp;
    }

    private String normalizarAgrupacion(String agrupacion) {
        String up = agrupacion != null ? agrupacion.trim().toUpperCase() : "DIA";
        if ("SEMANA".equals(up) || "MES".equals(up)) {
            return up;
        }
        return "DIA";
    }

    private LocalDate calcularBucketPeriodo(LocalDate fecha, String normAgrup) {
        return switch (normAgrup) {
            case "SEMANA" -> fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "MES" -> fecha.withDayOfMonth(1);
            default -> fecha;
        };
    }

    private String formatearBucketPeriodo(LocalDate bucket, String normAgrup) {
        return switch (normAgrup) {
            case "SEMANA" -> "Sem " + bucket.format(DM_FMT) + " - " + bucket.plusDays(6).format(DMY_FMT);
            case "MES" -> bucket.format(YM_FMT);
            default -> bucket.toString();
        };
    }

    private Map<Integer, BigDecimal> cargarMontosLegacyEnLote(List<venta> ventas) {
        List<Integer> legacyIds = ventas.stream()
                .filter(v -> !hasStoredNeto(v))
                .map(venta::getIdventa)
                .toList();
        if (legacyIds.isEmpty()) {
            return Map.of();
        }
        return detalleventaRepository.findByVentaIdventaIn(legacyIds)
                .stream()
                .collect(Collectors.groupingBy(
                        d -> d.getVenta().getIdventa(),
                        Collectors.reducing(BigDecimal.ZERO,
                                d -> d.getImporte() != null ? d.getImporte() : BigDecimal.ZERO,
                                BigDecimal::add)));
    }

    private BigDecimal resolverMontoNeto(venta v, Map<Integer, BigDecimal> brutoMap) {
        if (hasStoredNeto(v)) {
            return v.getTotalNeto().setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal desc = v.getMontoDescuento() != null ? v.getMontoDescuento() : BigDecimal.ZERO;
        return brutoMap.getOrDefault(v.getIdventa(), BigDecimal.ZERO)
                .subtract(desc)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private boolean hasStoredNeto(venta v) {
        boolean tieneDescuento = v.getMontoDescuento() != null
                && v.getMontoDescuento().compareTo(BigDecimal.ZERO) > 0;
        return v.getTotalNeto() != null
                && (v.getTotalNeto().compareTo(BigDecimal.ZERO) > 0 || tieneDescuento);
    }

    private LocalDate parseDateParam(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseFecha(String fechaStr) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) {
            return null;
        }
        String clean = fechaStr.trim();
        try {
            if (clean.length() >= 10) {
                return LocalDate.parse(clean.substring(0, 10));
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
