document.addEventListener("DOMContentLoaded", async () => {
    const ventasTable = document.querySelector("#ventasTable tbody");
    const searchInput = document.getElementById("searchInput");
    const filterEstadoVenta = document.getElementById("filterEstadoVenta");
    const fechaInicio = document.getElementById("fechaInicio");
    const fechaFin = document.getElementById("fechaFin");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnExportExcel = document.getElementById("btnExportExcel");

    let paginaVentas = 0;
    let totalPaginasVentas = 1;

    const tabHoy = document.getElementById("tabHoy");
    const tabTodas = document.getElementById("tabTodas");
    const actionBarTodas = document.getElementById("actionBarTodas");
    const rowTotalizador = document.getElementById("tableFooterHoy");
    const valTotalHoy = document.getElementById("valTotalHoy");
    let isTabHoy = true;

    const detallesModalOverlay = document.getElementById("detallesModalOverlay");
    const btnCerrarDetalles = document.getElementById("btnCerrarDetalles");

    const anularVentaModal = document.getElementById("anularVentaModal");
    const btnCerrarAnularModal = document.getElementById("btnCerrarAnularModal");
    const btnCancelarAnulacion = document.getElementById("btnCancelarAnulacion");
    const btnConfirmarAnulacion = document.getElementById("btnConfirmarAnulacion");
    const motivoAnulacionInput = document.getElementById("motivoAnulacion");
    const errorMotivoAnulacion = document.getElementById("errorMotivoAnulacion");

    let currentUser = {};
    try {
        currentUser = await window.apiFetch("/api/usuarios/me");
    } catch (e) {
        return;
    }
    const rolActual = (currentUser?.rol?.nombre || "").toUpperCase();
    const puedeAnular = ["ADMINISTRADOR", "SUPERVISOR"].includes(rolActual);

    let ventasCargadas = [];

    function obtenerFechaLima() {
        return new Intl.DateTimeFormat("en-CA", {
            timeZone: "America/Lima",
            year: "numeric",
            month: "2-digit",
            day: "2-digit"
        }).format(new Date());
    }

    const hoyInicial = obtenerFechaLima();
    if (fechaInicio) fechaInicio.value = hoyInicial;
    if (fechaFin) fechaFin.value = hoyInicial;

    async function cargarVentas(resetPage = true) {
        if (resetPage === true) paginaVentas = 0;

        const params = new URLSearchParams();
        params.set("page", String(paginaVentas));
        params.set("size", "8");
        params.set("sort", "fecha,desc");

        const q = (searchInput.value || "").trim();
        const est = filterEstadoVenta ? filterEstadoVenta.value : "";
        if (q) params.set("q", q);
        if (est) {
            const mapEst = est === "true" ? "COMPLETADA" : (est === "false" ? "ANULADA" : est);
            params.set("estado", mapEst);
        }
        if (fechaInicio.value) params.set("fechaInicio", fechaInicio.value + " 00:00:00");
        if (fechaFin.value) params.set("fechaFin", fechaFin.value + " 23:59:59");

        try {
            const pageData = await window.apiFetch(`/api/ventas/historial?${params.toString()}`);
            const raw = pageData.content || [];
            totalPaginasVentas = Math.max(1, pageData.totalPages || 1);

            const enriquecidas = raw.map(v => ({
                ...v,
                _total: parseFloat(v.total ?? v.totalNeto ?? 0),
                _comp: v.comprobante || v.nro_pedido || `V-${v.idventa}`,
                _tipo: v.tipoComprobante || v.tipocomprobante?.nombre || "Boleta",
                _metodo: v.metodoPago || v.metodopago?.nombre || "-"
            }));

            ventasCargadas = enriquecidas;
            renderVentas(enriquecidas, pageData.totalElements || enriquecidas.length);
        } catch (err) {
            ventasTable.innerHTML = `<tr><td colspan="8" style="text-align:center; padding:20px; color:#c62828;">${window.escHtml(err.message)}</td></tr>`;
        }
    }

    function renderVentas(lista, totalElements) {
        ventasTable.innerHTML = "";
        let totalHoy = 0;
        lista.forEach(v => {
            if (v.estadoVenta !== "ANULADA" && v.estado !== false) totalHoy += parseFloat(v._total || 0);
        });

        if (lista.length === 0) {
            ventasTable.innerHTML = `<tr><td colspan="8" style="text-align: center; padding: 20px;">No hay ventas registradas en esta vista.</td></tr>`;
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("ventasPagination", 1, 1, 0, () => {});
            }
        } else {
            lista.forEach(v => {
                const activa = v.estadoVenta !== "ANULADA" && v.estado !== false;
                const badgeCls = activa ? "badge-efectivo" : "badge-anulada";
                const estadoTxt = activa ? "Completada" : "Anulada";
                const btnAnularHtml = (puedeAnular && activa)
                    ? `<button class="btn-icon" onclick="anularVenta(${v.idventa})" title="Anular Venta"><i class="fa-solid fa-ban" style="color:#c62828;"></i></button>`
                    : "";
                const cliNombre = v.cliente
                    ? (`${v.cliente.nombre || ""} ${v.cliente.apellido || ""}`.trim() || v.cliente.razonsocial)
                    : "Cliente Ocasional";

                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>${window.escHtml(v.fecha || "-")}</td>
                    <td><strong>${window.escHtml(v._comp)}</strong></td>
                    <td>${window.escHtml(v._tipo)}</td>
                    <td>${window.escHtml(cliNombre)}</td>
                    <td><strong>S/ ${parseFloat(v._total || 0).toFixed(2)}</strong></td>
                    <td>${window.escHtml(v._metodo)}</td>
                    <td><span class="badge ${badgeCls}" title="${window.escHtml(v.motivoAnulacion || "")}">${estadoTxt}</span></td>
                    <td>
                        <button class="btn-icon" onclick="abrirDetalles(${v.idventa})" title="Ver Detalles"><i class="fa-solid fa-eye"></i></button>
                        ${btnAnularHtml}
                    </td>
                `;
                ventasTable.appendChild(tr);
            });

            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("ventasPagination", paginaVentas + 1, totalPaginasVentas, totalElements, (np) => {
                    paginaVentas = np - 1;
                    cargarVentas(false);
                });
            }
        }
        valTotalHoy.textContent = `S/ ${totalHoy.toFixed(2)}`;
    }

    window.abrirDetalles = async (idventa) => {
        try {
            const data = await window.apiFetch(`/api/ventas/${idventa}/detalles`);
            const v = data.venta;
            const detalles = data.detalles || [];
            const pagos = data.pagos || [];
            const comp = (data.comprobantes || [])[0];
            const activa = v.estadoVenta !== "ANULADA" && v.estado !== false;

            const compStr = comp
                ? `${comp.serie}-${String(comp.correlativo).padStart(8, "0")} (${comp.tipo})`
                : `${v.nro_pedido || "V-" + v.idventa}`;
            const cliNombre = v.cliente
                ? (`${v.cliente.nombre || ""} ${v.cliente.apellido || ""}`.trim() || v.cliente.razonsocial)
                : "Cliente Ocasional";
            const cliDoc = v.cliente?.nro_documento || "-";
            const metodoStr = pagos.length > 0
                ? pagos.map(p => `${p.metodopago?.nombre || "Pago"} (S/ ${parseFloat(p.monto || 0).toFixed(2)})${p.codigoOperacion ? ` [Op: ${p.codigoOperacion}]` : ""}`).join(" + ")
                : (v.metodopago?.nombre || "-");

            const motivoHtml = !activa && v.motivoAnulacion
                ? `<br><span style="color:#c62828;"><strong>Motivo Anulación:</strong> ${window.escHtml(v.motivoAnulacion)}</span>`
                : "";

            document.getElementById("detallesInfo").innerHTML = `
                <strong>Comprobante:</strong> ${window.escHtml(compStr)}<br>
                <strong>Cliente:</strong> ${window.escHtml(cliNombre)} (${window.escHtml(cliDoc)})<br>
                <strong>Fecha:</strong> ${window.escHtml(v.fecha || "-")}<br>
                <strong>Método de Pago:</strong> ${window.escHtml(metodoStr)}<br>
                <strong>Estado:</strong> ${activa ? "Completada" : "Anulada"}${motivoHtml}
            `;

            const tb = document.getElementById("detallesTableBody");
            tb.innerHTML = "";
            let bruto = 0;
            detalles.forEach(d => {
                bruto += parseFloat(d.importe || 0);
                tb.innerHTML += `<tr><td>${window.escHtml(d.producto?.nombre || "-")}</td><td>${d.cantidad}</td><td>S/ ${parseFloat(d.precioU || 0).toFixed(2)}</td><td>S/ ${parseFloat(d.importe || 0).toFixed(2)}</td></tr>`;
            });
            const desc = parseFloat(v.montoDescuento || 0);
            const hasNeto = (parseFloat(v.totalNeto || 0) > 0) || desc > 0;
            const totalFinal = comp?.total != null
                ? parseFloat(comp.total)
                : (hasNeto ? parseFloat(v.totalNeto || 0) : Math.max(0, bruto - desc));

            const descHtml = desc > 0
                ? `<div style="font-size:0.88rem; color:#d32f2f; margin-bottom:4px;">Descuento aplicado: - S/ ${desc.toFixed(2)}</div>`
                : "";
            document.getElementById("detallesTotales").innerHTML = `${descHtml}<div>TOTAL: S/ ${totalFinal.toFixed(2)}</div>`;

            const accionesBox = document.getElementById("detallesComprobanteAcciones");
            if (accionesBox) {
                if (comp && comp.idComprobante) {
                    const correoCli = v.cliente?.correo || "";
                    accionesBox.style.display = "block";
                    accionesBox.innerHTML = `
                        <div style="display:flex; flex-wrap:wrap; gap:8px; margin-bottom:10px;">
                            <button type="button" id="btnDetVerPdf" class="btn-view" style="padding:7px 12px; font-weight:600;">
                                <i class="fa-solid fa-eye"></i> Ver / Imprimir PDF (A4)
                            </button>
                            <button type="button" id="btnDetDescPdf" class="btn-pdf" style="padding:7px 12px; font-weight:600;">
                                <i class="fa-solid fa-file-pdf"></i> Descargar PDF (A4)
                            </button>
                            <button type="button" id="btnDetDescXml" style="background:#2e7d32; color:#fff; border:none; padding:7px 12px; border-radius:4px; cursor:pointer; font-weight:600;">
                                <i class="fa-solid fa-file-code"></i> Descargar XML UBL 2.1
                            </button>
                        </div>
                        <div style="display:flex; gap:8px; align-items:center;">
                            <input type="email" id="detCorreoDestino" value="${window.escHtml(correoCli)}" placeholder="correo@cliente.com" style="flex:1; padding:7px 10px; border:1px solid #ccc; border-radius:5px; font-size:0.88rem;">
                            <button type="button" id="btnDetEnviarCorreo" style="background:#4A3B32; color:#fff; border:none; padding:7px 14px; border-radius:5px; cursor:pointer; font-weight:600;">
                                <i class="fa-solid fa-envelope"></i> Enviar
                            </button>
                        </div>
                        <div id="detMsgCorreo" style="display:none; margin-top:6px; font-size:0.84rem; font-weight:600;"></div>
                    `;

                    const descargarBlob = async (url, fallbackName) => {
                        const res = await fetch(url, { credentials: "include" });
                        if (!res.ok) {
                            const errJson = await res.json().catch(() => null);
                            throw new Error((errJson && errJson.message) || `Error HTTP ${res.status}`);
                        }
                        const cd = res.headers.get("Content-Disposition") || "";
                        const match = cd.match(/filename="([^"]+)"/i);
                        const fileName = match ? match[1] : fallbackName;
                        const blob = await res.blob();
                        const link = document.createElement("a");
                        link.href = URL.createObjectURL(blob);
                        link.download = fileName;
                        document.body.appendChild(link);
                        link.click();
                        setTimeout(() => {
                            URL.revokeObjectURL(link.href);
                            link.remove();
                        }, 150);
                    };

                    const baseName = `${comp.serie}-${String(comp.correlativo).padStart(8, "0")}`;
                    document.getElementById("btnDetVerPdf").addEventListener("click", () => {
                        window.open(`/api/comprobantes/${comp.idComprobante}/pdf`, "_blank");
                    });
                    document.getElementById("btnDetDescPdf").addEventListener("click", async () => {
                        try {
                            await descargarBlob(`/api/comprobantes/${comp.idComprobante}/pdf?download=true`, `${baseName}.pdf`);
                        } catch (err) {
                            alert(err.message || "Error al descargar PDF.");
                        }
                    });
                    document.getElementById("btnDetDescXml").addEventListener("click", async () => {
                        try {
                            await descargarBlob(`/api/comprobantes/${comp.idComprobante}/xml`, `${baseName}.xml`);
                        } catch (err) {
                            alert(err.message || "Error al descargar XML.");
                        }
                    });
                    const btnCorreo = document.getElementById("btnDetEnviarCorreo");
                    btnCorreo.addEventListener("click", async () => {
                        const correo = (document.getElementById("detCorreoDestino").value || "").trim();
                        const msgEl = document.getElementById("detMsgCorreo");
                        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) {
                            msgEl.style.color = "#c62828";
                            msgEl.textContent = "Ingrese un correo electrónico válido.";
                            msgEl.style.display = "block";
                            return;
                        }
                        try {
                            await window.withLoading(btnCorreo, async () => {
                                await window.apiFetch(`/api/comprobantes/${comp.idComprobante}/enviar-correo`, {
                                    method: "POST",
                                    body: { correo }
                                });
                                msgEl.style.color = "#2e7d32";
                                msgEl.textContent = `Comprobante enviado correctamente a ${correo}.`;
                                msgEl.style.display = "block";
                            }, "Enviando...");
                        } catch (err) {
                            msgEl.style.color = "#c62828";
                            msgEl.textContent = err.message || "No se pudo enviar el correo.";
                            msgEl.style.display = "block";
                        }
                    });
                } else {
                    accionesBox.style.display = "none";
                    accionesBox.innerHTML = "";
                }
            }
            detallesModalOverlay.style.display = "flex";
        } catch (err) {
            alert(err.message || "Error al cargar los detalles.");
        }
    };

    window.anularVenta = (idventa) => {
        if (!puedeAnular) {
            alert("Acceso denegado: solo Administrador o Supervisor pueden anular ventas.");
            return;
        }
        const v = ventasCargadas.find(x => x.idventa === Number(idventa));
        if (!v || v.estadoVenta === "ANULADA") return;

        document.getElementById("anularIdVenta").value = String(v.idventa);
        document.getElementById("anularComprobanteLbl").textContent = `${v._comp} (S/ ${parseFloat(v._total || 0).toFixed(2)})`;
        motivoAnulacionInput.value = "";
        errorMotivoAnulacion.style.display = "none";
        anularVentaModal.style.display = "flex";
        motivoAnulacionInput.focus();
    };

    function cerrarModalAnulacion() {
        anularVentaModal.style.display = "none";
    }

    btnCerrarAnularModal.addEventListener("click", cerrarModalAnulacion);
    btnCancelarAnulacion.addEventListener("click", cerrarModalAnulacion);
    btnConfirmarAnulacion.addEventListener("click", async () => {
        if (!puedeAnular) {
            alert("Acceso denegado: solo Administrador o Supervisor pueden anular ventas.");
            cerrarModalAnulacion();
            return;
        }
        const id = Number(document.getElementById("anularIdVenta").value);
        const motivo = (motivoAnulacionInput.value || "").trim();
        if (motivo.length < 5) {
            errorMotivoAnulacion.style.display = "block";
            motivoAnulacionInput.focus();
            return;
        }

        try {
            await window.withLoading(btnConfirmarAnulacion, async () => {
                await window.apiFetch(`/api/ventas/${id}/anular`, {
                    method: "POST",
                    body: { motivo, idUsuario: currentUser.idusuario }
                });
                cerrarModalAnulacion();
                await cargarVentas(false);
            }, "Anulando...");
        } catch (err) {
            alert(err.message || "No se pudo anular la venta.");
        }
    });

    tabHoy.addEventListener("click", () => {
        isTabHoy = true;
        tabHoy.classList.add("active");
        tabHoy.style.background = "#4A3B32";
        tabHoy.style.color = "white";
        tabTodas.classList.remove("active");
        tabTodas.style.background = "white";
        tabTodas.style.color = "#4A3B32";
        const hoy = obtenerFechaLima();
        if (fechaInicio) fechaInicio.value = hoy;
        if (fechaFin) fechaFin.value = hoy;
        rowTotalizador.style.display = "table-footer-group";
        cargarVentas(true);
    });

    tabTodas.addEventListener("click", () => {
        isTabHoy = false;
        tabTodas.classList.add("active");
        tabTodas.style.background = "#4A3B32";
        tabTodas.style.color = "white";
        tabHoy.classList.remove("active");
        tabHoy.style.background = "white";
        tabHoy.style.color = "#4A3B32";
        const hoy = obtenerFechaLima();
        if (fechaInicio && fechaInicio.value === hoy) fechaInicio.value = "";
        if (fechaFin && fechaFin.value === hoy) fechaFin.value = "";
        rowTotalizador.style.display = "none";
        cargarVentas(true);
    });

    const debouncedVentas = typeof window.debounce === "function" ? window.debounce(() => cargarVentas(true), 300) : () => cargarVentas(true);

    searchInput.addEventListener("input", debouncedVentas);
    if (filterEstadoVenta) filterEstadoVenta.addEventListener("change", () => cargarVentas(true));
    const onFechaChange = () => {
        const hoy = obtenerFechaLima();
        if (isTabHoy && (fechaInicio.value !== hoy || fechaFin.value !== hoy)) {
            isTabHoy = false;
            tabTodas.classList.add("active");
            tabTodas.style.background = "#4A3B32";
            tabTodas.style.color = "white";
            tabHoy.classList.remove("active");
            tabHoy.style.background = "white";
            tabHoy.style.color = "#4A3B32";
            rowTotalizador.style.display = "none";
        }
        cargarVentas(true);
    };
    fechaInicio.addEventListener("change", onFechaChange);
    fechaFin.addEventListener("change", onFechaChange);
    btnLimpiar.addEventListener("click", () => {
        searchInput.value = "";
        if (filterEstadoVenta) filterEstadoVenta.value = "";
        if (isTabHoy) {
            const hoy = obtenerFechaLima();
            fechaInicio.value = hoy;
            fechaFin.value = hoy;
        } else {
            fechaInicio.value = "";
            fechaFin.value = "";
        }
        cargarVentas(true);
    });

    if (btnExportExcel) {
        btnExportExcel.addEventListener("click", () => {
            const wb = XLSX.utils.table_to_book(document.getElementById("ventasTable"), { sheet: "Ventas" });
            XLSX.writeFile(wb, "Historial_Ventas.xlsx");
        });
    }

    btnCerrarDetalles.addEventListener("click", () => { detallesModalOverlay.style.display = "none"; });

    await cargarVentas(true);

    const params = new URLSearchParams(window.location.search);
    const idv = params.get("idventa");
    if (idv) {
        tabTodas.click();
        setTimeout(() => window.abrirDetalles(idv), 250);
    }
});
