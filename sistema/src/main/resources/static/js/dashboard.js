document.addEventListener("DOMContentLoaded", async () => {
    const api = window.apiFetch;
    let chartSemanaInstance = null;
    let chartCatInstance = null;

    function fmtMoneda(val) {
        return `S/ ${Number(val || 0).toFixed(2)}`;
    }

    async function cargarDashboard() {
        try {
            const data = await api("/api/reportes/dashboard");

            const elVentas = document.getElementById("kpi-ventas");
            if (elVentas) elVentas.textContent = fmtMoneda(data.ventasDia);

            const elVariacion = document.getElementById("kpi-variacion");
            if (elVariacion) {
                const varVal = Number(data.variacionVentas || 0);
                const signo = varVal >= 0 ? "+" : "";
                elVariacion.textContent = `${signo}${varVal.toFixed(1)}% vs ayer`;
                elVariacion.className = "kpi-sub " + (varVal >= 0 ? "text-success" : "text-danger");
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

    await cargarDashboard();
});
