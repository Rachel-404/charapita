/* reportes.js - Reporte Analítico de Ingresos (RF-23) por día, semana o mes */

const charts = {};
let ultimoReporteData = {};

function esc(s) {
    return typeof window.escHtml === 'function' ? window.escHtml(s) : String(s ?? '');
}

function formatearFechaLima(dateObj = new Date()) {
    return new Intl.DateTimeFormat('en-CA', {
        timeZone: 'America/Lima',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
    }).format(dateObj);
}

document.addEventListener('DOMContentLoaded', () => {
    const selPeriodo = document.getElementById('filtro-periodo');
    const selAgrupacion = document.getElementById('filtro-agrupacion');

    if (selAgrupacion) {
        selAgrupacion.addEventListener('change', () => window.generarReporteActual());
    }
    if (selPeriodo) {
        selPeriodo.addEventListener('change', () => window.aplicarPeriodo(selPeriodo.value));
        window.aplicarPeriodo(selPeriodo.value || 'MES');
    } else {
        const hoy = new Date();
        const haceUnMes = new Date(hoy);
        haceUnMes.setMonth(hoy.getMonth() - 1);
        const fFin = document.getElementById('filtro-fin');
        const fIni = document.getElementById('filtro-inicio');
        if (fFin) fFin.value = formatearFechaLima(hoy);
        if (fIni) fIni.value = formatearFechaLima(haceUnMes);
        window.generarReporteActual();
    }
});

window.aplicarPeriodo = function (periodo) {
    const hoy = new Date();
    const inicio = new Date(hoy);
    if (periodo === 'SEMANA') {
        inicio.setDate(hoy.getDate() - 7);
    } else if (periodo === 'MES') {
        inicio.setMonth(hoy.getMonth() - 1);
    }
    const fIni = document.getElementById('filtro-inicio');
    const fFin = document.getElementById('filtro-fin');
    if (fIni) fIni.value = formatearFechaLima(inicio);
    if (fFin) fFin.value = formatearFechaLima(hoy);
    window.generarReporteActual();
};

window.generarReporteActual = async function () {
    const fIni = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    const agrup = document.getElementById('filtro-agrupacion')?.value || 'DIA';
    const spinner = document.getElementById('loading-spinner');
    const api = window.apiFetch;

    const params = new URLSearchParams();
    if (fIni) params.set('inicio', fIni);
    if (fFin) params.set('fin', fFin);
    if (agrup) params.set('agrupacion', agrup);
    const qs = params.toString() ? `?${params.toString()}` : '';

    if (spinner) spinner.style.display = 'inline-flex';
    try {
        const data = await api(`/api/reportes/productos${qs}`);
        ultimoReporteData = data || {};
        renderReporteIngresos(ultimoReporteData);
    } catch (err) {
        console.error('Error al cargar reporte:', err);
    } finally {
        if (spinner) spinner.style.display = 'none';
    }
};

function initChart(canvasId, type, data, options = {}) {
    if (typeof Chart === 'undefined') return;
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    const container = canvas.parentElement;

    if (!container.classList.contains('canvas-wrapper')) {
        const wrapper = document.createElement('div');
        wrapper.className = 'canvas-wrapper';
        wrapper.style.position = 'relative';
        wrapper.style.height = '300px';
        wrapper.style.width = '100%';
        container.insertBefore(wrapper, canvas);
        wrapper.appendChild(canvas);
    }

    const ctx = canvas.getContext('2d');
    canvas.style.display = 'block';
    if (charts[canvasId]) charts[canvasId].destroy();
    charts[canvasId] = new Chart(ctx, { type, data, options });
}

function renderReporteIngresos(data) {
    const ventasMonto = Number(data.totalVentasSuma || 0);
    const pedidosMonto = Number(data.totalPedidosSuma || 0);
    const totalConsolidado = Number(data.totalIngresos ?? (ventasMonto + pedidosMonto));
    const totalTx = Number(data.totalVentasCount || 0) + Number(data.totalPedidosCount || 0);

    const kpiTotal = document.getElementById('kpi-total-ingresos');
    const kpiTotalDesc = document.getElementById('kpi-total-desc');
    if (kpiTotal) kpiTotal.textContent = `S/ ${totalConsolidado.toFixed(2)}`;
    if (kpiTotalDesc) kpiTotalDesc.textContent = `${totalTx} operaciones en el período`;

    document.getElementById('kpi-ventas-monto').textContent = `S/ ${ventasMonto.toFixed(2)}`;
    document.getElementById('kpi-ventas-count').textContent = `${data.totalVentasCount || 0} transacciones (Ventas)`;
    document.getElementById('kpi-pedidos-monto').textContent = `S/ ${pedidosMonto.toFixed(2)}`;
    document.getElementById('kpi-pedidos-count').textContent = `${data.totalPedidosCount || 0} transacciones (Pedidos)`;

    const topVendidos = Array.isArray(data.topVendidos) ? data.topVendidos : [];
    const topMermas = Array.isArray(data.topMermas) ? data.topMermas : [];
    const ingresosDetalle = Array.isArray(data.ingresosDetalle) ? data.ingresosDetalle : [];

    initChart('chart-productos-top', 'bar', {
        labels: topVendidos.map(i => i.nombre),
        datasets: [{
            label: 'Cantidad Vendida',
            data: topVendidos.map(i => i.cantidad),
            backgroundColor: 'rgba(54, 162, 235, 0.7)'
        }]
    }, { responsive: true, maintainAspectRatio: false });

    initChart('chart-productos-mermas', 'doughnut', {
        labels: topMermas.length ? topMermas.map(i => i.nombre) : ['Sin mermas'],
        datasets: [{
            data: topMermas.length ? topMermas.map(i => i.cantidad) : [0],
            backgroundColor: ['#f44336', '#ff9800', '#4caf50', '#9c27b0', '#2196f3']
        }]
    }, { responsive: true, maintainAspectRatio: false });

    const tbody = document.querySelector('#tabla-ingresos-resumen tbody');
    if (tbody) {
        if (ingresosDetalle.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:16px;">No hay ingresos registrados en el período seleccionado.</td></tr>';
        } else {
            tbody.innerHTML = ingresosDetalle.map(row => `
                <tr>
                    <td>${esc(row.periodo || row.fecha)}</td>
                    <td>${Number(row.transacciones || 0)}</td>
                    <td>S/ ${Number(row.ventasTotal || 0).toFixed(2)}</td>
                    <td>S/ ${Number(row.pedidosTotal || 0).toFixed(2)}</td>
                    <td><strong>S/ ${Number(row.total || 0).toFixed(2)}</strong></td>
                </tr>
            `).join('');
        }
    }
}

window.exportarExcel = function () {
    if (typeof XLSX === 'undefined') return;
    const table = document.getElementById('tabla-ingresos-resumen');
    if (!table) return;

    const wb = XLSX.utils.table_to_book(table, { sheet: 'Ingresos' });
    const topVendidos = Array.isArray(ultimoReporteData.topVendidos) ? ultimoReporteData.topVendidos : [];
    if (topVendidos.length > 0) {
        const wsTop = XLSX.utils.json_to_sheet(topVendidos.map(item => ({
            Producto: item.nombre,
            Cantidad_Vendida: item.cantidad
        })));
        XLSX.utils.book_append_sheet(wb, wsTop, 'Top Vendidos');
    }
    const topMermas = Array.isArray(ultimoReporteData.topMermas) ? ultimoReporteData.topMermas : [];
    if (topMermas.length > 0) {
        const wsMermas = XLSX.utils.json_to_sheet(topMermas.map(item => ({
            Producto: item.nombre,
            Cantidad_Mermada: item.cantidad
        })));
        XLSX.utils.book_append_sheet(wb, wsMermas, 'Top Mermas');
    }

    const fInicio = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    const agrup = document.getElementById('filtro-agrupacion')?.value || 'DIA';
    XLSX.writeFile(wb, `Reporte_Ingresos_${agrup}_${fInicio}_a_${fFin}.xlsx`);
};

window.exportarPdf = async function () {
    const fInicio = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    const agrup = document.getElementById('filtro-agrupacion')?.value || 'DIA';
    const btn = document.getElementById('btnExportarPdf');

    const params = new URLSearchParams();
    if (fInicio) params.set('inicio', fInicio);
    if (fFin) params.set('fin', fFin);
    if (agrup) params.set('agrupacion', agrup);

    try {
        await window.withLoading(btn, async () => {
            const res = await fetch(`/api/reportes/ingresos/pdf?${params.toString()}`, { credentials: 'include' });
            if (!res.ok) {
                const payload = await res.json().catch(() => null);
                throw new Error((payload && payload.message) || `Error HTTP ${res.status}`);
            }
            const blob = await res.blob();
            const link = document.createElement('a');
            link.href = URL.createObjectURL(blob);
            link.download = `Reporte_Ingresos_${agrup}_${fInicio || 'inicio'}_a_${fFin || 'fin'}.pdf`;
            document.body.appendChild(link);
            link.click();
            setTimeout(() => {
                URL.revokeObjectURL(link.href);
                link.remove();
            }, 150);
        }, 'Generando PDF...');
    } catch (err) {
        alert(err.message || 'No se pudo generar el PDF.');
    }
};
