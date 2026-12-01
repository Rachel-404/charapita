document.addEventListener("DOMContentLoaded", async () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));
    let chartSemanaInstance = null;
    let chartCatInstance = null;

    let currentUser = (window.getUsuarioActual ? window.getUsuarioActual() : null) || {};
    if (!currentUser.rol) {
        try {
            const me = await api("/api/usuarios/me");
            currentUser = {
                idusuario: me.idusuario,
                rol: (me?.rol?.nombre || "").trim().toUpperCase()
            };
        } catch (e) {}
    }
    const rolActual = String(currentUser.rol || "").toUpperCase();
    const puedeVerMermas = ["ADMINISTRADOR", "ALMACENERO"].includes(rolActual);

    if (rolActual === "ALMACENERO") {
        document.querySelectorAll(".kpi-sales, .kpi-cash").forEach(card => {
            card.onclick = null;
            card.style.cursor = "default";
            card.removeAttribute("title");
        });
    }

    function fmtMoneda(val) {
        return `S/ ${Number(val || 0).toFixed(2)}`;
    }

    async function cargarMermasRecientes() {
        const card = document.getElementById("cardMermasRecientes");
        const tbody = document.querySelector("#tablaMermasRecientes tbody");
        if (!card || !tbody || !puedeVerMermas) {
            if (card) card.style.display = "none";
            return;
        }
        card.style.display = "block";
        try {
            const mermas = await api("/api/reportes/mermas-recientes");
            const lista = Array.isArray(mermas) ? mermas : [];
            if (lista.length === 0) {
                tbody.innerHTML = '<tr><td colspan="5" style="padding:14px; text-align:center; color:var(--text-muted);">No hay mermas recientes registradas.</td></tr>';
                return;
            }
            tbody.innerHTML = lista.map(m => {
                const fStr = m.fecha ? new Date(m.fecha).toLocaleString("es-PE") : "-";
                const skuTxt = m.sku ? ` <small style="color:var(--text-muted);">(${esc(m.sku)})</small>` : "";
                return `
                    <tr style="border-bottom:1px solid rgba(255,255,255,0.06);">
                        <td style="padding:10px 8px;">${esc(fStr)}</td>
                        <td style="padding:10px 8px;"><strong>${esc(m.producto || "-")}</strong>${skuTxt}</td>
                        <td style="padding:10px 8px; color:#F87171; font-weight:700;">-${Number(m.cantidad || 0)}</td>
                        <td style="padding:10px 8px;">${esc(m.motivo || "-")}</td>
                        <td style="padding:10px 8px; text-align:right;">${fmtMoneda(m.perdidaEstimada)}</td>
                    </tr>
                `;
            }).join("");
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="5" style="padding:14px; text-align:center; color:#F87171;">${esc(err.message || "Error al cargar mermas recientes.")}</td></tr>`;
        }
    }

    async function cargarDashboard() {
        try {
            const [data] = await Promise.all([
                api("/api/reportes/dashboard"),
                cargarMermasRecientes()
            ]);

            const elVentas = document.getElementById("kpi-ventas");
            if (elVentas) elVentas.textContent = fmtMoneda(data.ventasDia);

            const elVariacion = document.getElementById("kpi-variacion");
            if (elVariacion) {
                const varVal = Number(data.variacionVentas || 0);
                const signo = varVal >= 0 ? "+" : "";
                elVariacion.textContent = `${signo}${varVal.toFixed(1)}% vs Ayer`;
                elVariacion.className = "kpi-trend " + (varVal > 0 ? "trend-up" : (varVal < 0 ? "trend-down" : "trend-neutral"));
            }

            const elCaja = document.getElementById("kpi-caja");
            if (elCaja) elCaja.textContent = fmtMoneda(data.saldoCaja);

            const elAlertas = document.getElementById("kpi-alertas");
            if (elAlertas) {
                const cnt = Number(data.alertasStock || 0);
                elAlertas.textContent = `${cnt} producto${cnt === 1 ? "" : "s"}`;
            }

            const semana = Array.isArray(data.ventasSemana) ? data.ventasSemana : [];
            const ctxSemana = document.getElementById("chartSemana")?.getContext("2d");
            if (ctxSemana && typeof Chart !== "undefined") {
                if (chartSemanaInstance) chartSemanaInstance.destroy();
                chartSemanaInstance = new Chart(ctxSemana, {
                    type: "bar",
                    data: {
                        labels: semana.map(s => s.fecha || ""),
                        datasets: [{
                            label: "Ventas (S/)",
                            data: semana.map(s => Number(s.total || 0)),
                            backgroundColor: "rgba(166, 58, 43, 0.8)",
                            borderColor: "#A63A2B",
                            borderWidth: 1,
                            borderRadius: 6
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: { legend: { display: false } },
                        scales: {
                            y: {
                                beginAtZero: true,
                                ticks: { callback: (val) => `S/ ${val}` }
                            }
                        }
                    }
                });
            }

            const categorias = Array.isArray(data.ventasCategoria) ? data.ventasCategoria : [];
            const ctxCat = document.getElementById("chartCategoria")?.getContext("2d");
            if (ctxCat && typeof Chart !== "undefined") {
                if (chartCatInstance) chartCatInstance.destroy();
                chartCatInstance = new Chart(ctxCat, {
                    type: "doughnut",
                    data: {
                        labels: categorias.length > 0 ? categorias.map(c => c.categoria || "Sin categoría") : ["Sin datos"],
                        datasets: [{
                            data: categorias.length > 0 ? categorias.map(c => Number(c.total || 0)) : [1],
                            backgroundColor: ["#A63A2B", "#4A3B32", "#E67E22", "#2E7D32", "#1565C0", "#7E57C2"],
                            borderWidth: 2,
                            borderColor: "#ffffff"
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: {
                            legend: { position: "bottom", labels: { usePointStyle: true, padding: 15 } }
                        },
                        cutout: "65%"
                    }
                });
            }
        } catch (err) {
            console.error("Error cargando dashboard:", err);
        }
    }

    window.initDashboard = cargarDashboard;
    await cargarDashboard();
});
