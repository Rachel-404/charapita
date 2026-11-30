/* reportes.js - Reportes y Analíticas conectados a /api/reportes/* */

let currentView = 'productos';
const charts = {};

function esc(s) {
    return typeof window.escHtml === 'function' ? window.escHtml(s) : String(s ?? '');
}

document.addEventListener('DOMContentLoaded', () => {
    const selPeriodo = document.getElementById('filtro-periodo');
    if (selPeriodo) {
        selPeriodo.addEventListener('change', () => window.aplicarPeriodo(selPeriodo.value));
        window.aplicarPeriodo(selPeriodo.value || 'MES');
    } else {
        const hoy = new Date();
        const haceUnMes = new Date();
        haceUnMes.setMonth(hoy.getMonth() - 1);
        const fFin = document.getElementById('filtro-fin');
        const fIni = document.getElementById('filtro-inicio');
        if (fFin) fFin.value = hoy.toISOString().split('T')[0];
        if (fIni) fIni.value = haceUnMes.toISOString().split('T')[0];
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
    if (fIni) fIni.value = inicio.toISOString().split('T')[0];
    if (fFin) fFin.value = hoy.toISOString().split('T')[0];
    window.generarReporteActual();
};

window.switchReporte = function (viewName, element) {
    document.querySelectorAll('.nav-reportes li').forEach(li => li.classList.remove('active'));
    element?.classList.add('active');

    document.querySelectorAll('.reporte-view').forEach(view => view.classList.remove('active'));
    document.getElementById('view-' + viewName)?.classList.add('active');

    const titles = {
        productos: 'Reporte de Productos',
        clientes: 'Reporte de Clientes',
        cajas: 'Reporte de Cajas (Tesorería)',
        descuentos: 'Reporte de Promociones y Descuentos',
        pedidos: 'Reporte de Pedidos'
    };
    const titleEl = document.getElementById('reporte-title');
    if (titleEl) titleEl.textContent = titles[viewName] || 'Reportes';

    const exportableViews = ['clientes', 'cajas', 'descuentos'];
    const btnExp = document.getElementById('btnExportar');
    if (btnExp) btnExp.style.display = exportableViews.includes(viewName) ? 'inline-flex' : 'none';

    currentView = viewName;
    window.generarReporteActual();
};

window.generarReporteActual = async function () {
    const fIni = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    const spinner = document.getElementById('loading-spinner');
    const api = window.apiFetch;

    const params = new URLSearchParams();
    if (fIni) params.set('inicio', fIni);
    if (fFin) params.set('fin', fFin);
    const qs = params.toString() ? `?${params.toString()}` : '';

    const endpoints = {
        productos: `/api/reportes/productos${qs}`,
        clientes: `/api/reportes/clientes${qs}`,
        cajas: `/api/reportes/cajas${qs}`,
        descuentos: '/api/reportes/descuentos',
        pedidos: `/api/reportes/pedidos${qs}`
    };

    const url = endpoints[currentView];
    if (!url) return;

    if (spinner) spinner.style.display = 'inline-flex';
    try {
        const data = await api(url);
        switch (currentView) {
            case 'productos': renderProductos(data || {}); break;
            case 'clientes': renderClientes(data || {}); break;
            case 'cajas': renderCajas(data || {}); break;
            case 'descuentos': renderDescuentos(data || {}); break;
            case 'pedidos': renderPedidos(data || {}); break;
        }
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
    let container = canvas.parentElement;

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

function renderProductos(data) {
    document.getElementById('kpi-ventas-monto').textContent = `S/ ${Number(data.totalVentasSuma || 0).toFixed(2)}`;
    document.getElementById('kpi-ventas-count').textContent = `${data.totalVentasCount || 0} transacciones (Ventas)`;
    document.getElementById('kpi-pedidos-monto').textContent = `S/ ${Number(data.totalPedidosSuma || 0).toFixed(2)}`;
    document.getElementById('kpi-pedidos-count').textContent = `${data.totalPedidosCount || 0} transacciones (Pedidos)`;

    const topVendidos = Array.isArray(data.topVendidos) ? data.topVendidos : [];
    const topMermas = Array.isArray(data.topMermas) ? data.topMermas : [];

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
}

function renderClientes(data) {
    const topFrec = Array.isArray(data.topFrecuentes) ? data.topFrecuentes : [];
    const mayorTicket = Array.isArray(data.mayorTicket) ? data.mayorTicket : [];
    const pendientes = Array.isArray(data.pendientesPago) ? data.pendientesPago : [];

    initChart('chart-clientes-frecuentes', 'bar', {
        labels: topFrec.map(i => i.nombre),
        datasets: [{ label: 'Cant. de Compras', data: topFrec.map(i => i.compras), backgroundColor: '#4caf50' }]
    }, { responsive: true, maintainAspectRatio: false });

    initChart('chart-clientes-ticket', 'bar', {
        labels: mayorTicket.map(i => i.nombre),
        datasets: [{ label: 'Ticket Promedio (S/)', data: mayorTicket.map(i => Number(i.promedio || 0)), backgroundColor: '#9c27b0' }]
    }, { responsive: true, maintainAspectRatio: false });

    const tbody = document.querySelector('#tabla-clientes-pendientes tbody');
    if (tbody) {
        if (pendientes.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" style="text-align:center; padding:16px;">No hay pedidos pendientes de pago.</td></tr>';
        } else {
            tbody.innerHTML = pendientes.map(p => `
                <tr>
                    <td>${esc(p.cliente)}</td>
                    <td>${esc(p.nro_pedido)}</td>
                    <td>${p.fecha ? esc(new Date(p.fecha).toLocaleDateString('es-PE')) : '-'}</td>
                    <td style="color:#c62828; font-weight:bold;">S/ ${Number(p.total || 0).toFixed(2)}</td>
                </tr>
            `).join('');
        }
    }
}

function renderCajas(data) {
    const evolucion = Array.isArray(data.evolucionDiaria) ? data.evolucionDiaria : [];
    const resumen = Array.isArray(data.cajasResumen) ? data.cajasResumen : [];

    initChart('chart-cajas-evolucion', 'line', {
        labels: evolucion.map(i => i.dia),
        datasets: [{
            label: 'Total Almacenado (S/)',
            data: evolucion.map(i => Number(i.total || 0)),
            borderColor: '#ff9800',
            tension: 0.2,
            yAxisID: 'y'
        }, {
            label: 'Aperturas',
            data: evolucion.map(i => Number(i.aperturas || 0)),
            borderColor: '#2196f3',
            type: 'bar',
            yAxisID: 'y1'
        }]
    }, {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
            y: { type: 'linear', position: 'left' },
            y1: { type: 'linear', position: 'right', grid: { drawOnChartArea: false } }
        }
    });

    const tbody = document.querySelector('#tabla-cajas-resumen tbody');
    if (tbody) {
        if (resumen.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3" style="text-align:center; padding:16px;">No hay movimientos de caja en el periodo.</td></tr>';
        } else {
            tbody.innerHTML = resumen.map(c => `
                <tr>
                    <td>${esc(c.caja)}</td>
                    <td>${c.aperturas}</td>
                    <td>S/ ${Number(c.total || 0).toFixed(2)}</td>
                </tr>
            `).join('');
        }
    }
}

function renderDescuentos(data) {
    const topDesc = Array.isArray(data.topDescuentos) ? data.topDescuentos : [];

    initChart('chart-descuentos-top', 'pie', {
        labels: topDesc.length ? topDesc.map(i => i.nombre) : ['Sin descuentos'],
        datasets: [{ data: topDesc.length ? topDesc.map(i => i.usos) : [0], backgroundColor: ['#e91e63', '#9c27b0', '#3f51b5', '#009688'] }]
    }, { responsive: true, maintainAspectRatio: false });

    const tbody = document.querySelector('#tabla-descuentos-detalle tbody');
    if (tbody) {
        if (topDesc.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3" style="text-align:center; padding:16px;">No hay descuentos registrados.</td></tr>';
        } else {
            tbody.innerHTML = topDesc.map(d => `
                <tr>
                    <td>${esc(d.nombre)}</td>
                    <td>${d.usos}</td>
                    <td>S/ ${Number(d.descontado || 0).toFixed(2)}</td>
                </tr>
            `).join('');
        }
    }
}

function renderPedidos(data) {
    const estados = Array.isArray(data.estados) ? data.estados : [];
    const entregas = Array.isArray(data.tiposEntrega) ? data.tiposEntrega : [];
    const topPedidos = Array.isArray(data.topPedidos) ? data.topPedidos : [];

    initChart('chart-pedidos-estados', 'doughnut', {
        labels: estados.map(i => i.estado),
        datasets: [{ data: estados.map(i => i.cantidad), backgroundColor: ['#ff9800', '#2196f3', '#7e57c2', '#4caf50', '#f44336'] }]
    }, { responsive: true, maintainAspectRatio: false });

    initChart('chart-pedidos-entrega', 'pie', {
        labels: entregas.map(i => i.tipo),
        datasets: [{ data: entregas.map(i => i.cantidad), backgroundColor: ['#8bc34a', '#00bcd4'] }]
    }, { responsive: true, maintainAspectRatio: false });

    initChart('chart-pedidos-top', 'bar', {
        labels: topPedidos.map(i => i.nombre),
        datasets: [{ label: 'Cantidad Pedida', data: topPedidos.map(i => i.cantidad), backgroundColor: '#ff5722' }]
    }, { responsive: true, maintainAspectRatio: false });
}

window.exportarExcel = function () {
    let tableId = '';
    let sheetName = '';
    if (currentView === 'clientes') { tableId = 'tabla-clientes-pendientes'; sheetName = 'Deudores'; }
    else if (currentView === 'cajas') { tableId = 'tabla-cajas-resumen'; sheetName = 'Resumen Cajas'; }
    else if (currentView === 'descuentos') { tableId = 'tabla-descuentos-detalle'; sheetName = 'Descuentos'; }
    if (!tableId || typeof XLSX === 'undefined') return;

    const table = document.getElementById(tableId);
    const wb = XLSX.utils.table_to_book(table, { sheet: sheetName });
    const fInicio = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    XLSX.writeFile(wb, `Reporte_${currentView}_${fInicio}_a_${fFin}.xlsx`);
};

window.exportarPdf = function () {
    const viewEl = document.getElementById('view-' + currentView);
    if (!viewEl) return;
    const fInicio = document.getElementById('filtro-inicio')?.value || '';
    const fFin = document.getElementById('filtro-fin')?.value || '';
    if (typeof html2pdf === 'undefined') {
        window.print();
        return;
    }
    const opt = {
        margin: 10,
        filename: `Reporte_${currentView}_${fInicio}_a_${fFin}.pdf`,
        image: { type: 'jpeg', quality: 0.98 },
        html2canvas: { scale: 2 },
        jsPDF: { unit: 'mm', format: 'a4', orientation: 'landscape' }
    };
    html2pdf().set(opt).from(viewEl).save();
};
