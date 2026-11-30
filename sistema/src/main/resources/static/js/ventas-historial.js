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
    let paginaPedidos = 1;

    const tabHoy = document.getElementById("tabHoy");
    const tabTodas = document.getElementById("tabTodas");
    const actionBarTodas = document.getElementById("actionBarTodas");
    const rowTotalizador = document.getElementById("tableFooterHoy");
    const valTotalHoy = document.getElementById("valTotalHoy");
    let isTabHoy = true;

    const pedidosTable = document.querySelector("#pedidosTable tbody");
    const searchPedidoInput = document.getElementById("searchPedidoInput");
    const fechaInicioPedido = document.getElementById("fechaInicioPedido");
    const fechaFinPedido = document.getElementById("fechaFinPedido");
    const filterEstadoPedido = document.getElementById("filterEstadoPedido");
    const btnLimpiarPedidos = document.getElementById("btnLimpiarPedidos");
    const btnExportExcelPedidos = document.getElementById("btnExportExcelPedidos");

    const detallesModalOverlay = document.getElementById("detallesModalOverlay");
    const btnCerrarDetalles = document.getElementById("btnCerrarDetalles");
    const waModalOverlay = document.getElementById("waModalOverlay");
    const btnWaCerrar = document.getElementById("btnWaCerrar");
    const btnWaEnviar = document.getElementById("btnWaEnviar");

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
    let allPedidos = [];

    window.switchMainTab = (tab) => {
        document.querySelectorAll(".main-tab-button").forEach(b => b.classList.remove("active"));
        if (tab === "VENTAS") {
            document.getElementById("mainTabVentas").classList.add("active");
            document.getElementById("sectionVentas").style.display = "block";
            document.getElementById("sectionPedidos").style.display = "none";
        } else {
            document.getElementById("mainTabPedidos").classList.add("active");
            document.getElementById("sectionVentas").style.display = "none";
            document.getElementById("sectionPedidos").style.display = "block";
            cargarPedidos();
        }
    };

    async function cargarVentas(resetPage = true) {
        if (resetPage === true) paginaVentas = 0;

        const params = new URLSearchParams();
        params.set("page", String(paginaVentas));
        params.set("size", "8");
        params.set("sort", "fecha,desc");

        if (isTabHoy) {
            const hoyIso = new Date().toISOString().split("T")[0];
            params.set("fechaInicio", hoyIso + " 00:00:00");
            params.set("fechaFin", hoyIso + " 23:59:59");
        } else {
            const q = (searchInput.value || "").trim();
            const est = filterEstadoVenta ? filterEstadoVenta.value : "";
            if (q) params.set("nroPedido", q);
            if (est) {
                const mapEst = est === "true" ? "COMPLETADA" : (est === "false" ? "ANULADA" : est);
                params.set("estado", mapEst);
            }
            if (fechaInicio.value) params.set("fechaInicio", fechaInicio.value + " 00:00:00");
            if (fechaFin.value) params.set("fechaFin", fechaFin.value + " 23:59:59");
        }

        try {
            const pageData = await window.apiFetch(`/api/ventas/historial?${params.toString()}`);
            ventasCargadas = pageData.content || [];
            totalPaginasVentas = Math.max(1, pageData.totalPages || 1);

            // Enriquecer totales desde detalles si no vienen en la entidad cabecera
            const enriquecidas = await Promise.all(ventasCargadas.map(async v => {
                try {
                    const det = await window.apiFetch(`/api/ventas/${v.idventa}/detalles`);
                    const total = (det.detalles || []).reduce((acc, d) => acc + parseFloat(d.importe || 0), 0);
                    const comp = (det.comprobantes || [])[0];
                    const compStr = comp
                        ? `${comp.serie}-${String(comp.correlativo).padStart(8, "0")}`
                        : (v.nro_pedido || `V-${v.idventa}`);
                    const tipoStr = comp ? comp.tipo : (v.tipocomprobante?.nombre || "Boleta");
                    const pagosStr = (det.pagos || []).length > 1
                        ? "MIXTO"
                        : ((det.pagos || [])[0]?.metodopago?.nombre || v.metodopago?.nombre || "-");
                    return { ...v, _total: total, _comp: compStr, _tipo: tipoStr, _metodo: pagosStr };
                } catch (e) {
                    return { ...v, _total: 0, _comp: v.nro_pedido || `V-${v.idventa}`, _tipo: v.tipocomprobante?.nombre || "-", _metodo: v.metodopago?.nombre || "-" };
                }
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
                ? pagos.map(p => `${p.metodopago?.nombre || "Pago"} (S/ ${parseFloat(p.monto || 0).toFixed(2)})`).join(" + ")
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
            let total = 0;
            detalles.forEach(d => {
                total += parseFloat(d.importe || 0);
                tb.innerHTML += `<tr><td>${window.escHtml(d.producto?.nombre || "-")}</td><td>${d.cantidad}</td><td>S/ ${parseFloat(d.precioU || 0).toFixed(2)}</td><td>S/ ${parseFloat(d.importe || 0).toFixed(2)}</td></tr>`;
            });
            document.getElementById("detallesTotales").innerHTML = `TOTAL: S/ ${total.toFixed(2)}`;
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

    async function cargarPedidos() {
        try {
            allPedidos = await window.apiFetch("/api/pedidos");
            filtrarPedidos(true);
        } catch (err) {
            pedidosTable.innerHTML = `<tr><td colspan="8" style="text-align:center; padding:20px; color:#c62828;">${window.escHtml(err.message)}</td></tr>`;
        }
    }

    function filtrarPedidos(resetPage = true) {
        if (resetPage === true) paginaPedidos = 1;
        const q = (searchPedidoInput.value || "").toLowerCase().trim();
        const est = filterEstadoPedido.value;
        const fi = fechaInicioPedido.value ? new Date(fechaInicioPedido.value + "T00:00:00") : null;
        const ff = fechaFinPedido.value ? new Date(fechaFinPedido.value + "T23:59:59") : null;

        const lista = (allPedidos || []).filter(p => {
            const cliNom = p.cliente ? (`${p.cliente.nombre || ""} ${p.cliente.apellido || ""}`.trim() || p.cliente.razonsocial || "") : "";
            if (q && !cliNom.toLowerCase().includes(q) && !String(p.idpedido).includes(q)) return false;
            if (est && p.estado !== est) return false;
            const d = p.fecha ? new Date(p.fecha) : null;
            if (d) {
                if (fi && d < fi) return false;
                if (ff && d > ff) return false;
            }
            return true;
        });

        lista.sort((a, b) => new Date(b.fecha || 0) - new Date(a.fecha || 0));
        renderPedidos(lista);
    }

    function renderPedidos(lista) {
        pedidosTable.innerHTML = "";
        if (lista.length === 0) {
            pedidosTable.innerHTML = `<tr><td colspan="8" style="text-align: center; padding: 20px;">No hay pedidos registrados.</td></tr>`;
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("pedidosPagination", 1, 1, 0, () => {});
            }
            return;
        }
        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(lista, paginaPedidos, 8)
            : { items: lista, pagina: 1, totalPaginas: 1, total: lista.length };
        paginaPedidos = pag.pagina;

        pag.items.forEach(p => {
            const cliNom = p.cliente ? (`${p.cliente.nombre || ""} ${p.cliente.apellido || ""}`.trim() || p.cliente.razonsocial || "-") : "-";
            pedidosTable.innerHTML += `
                <tr>
                    <td>${p.fecha ? new Date(p.fecha).toLocaleString("es-PE") : "-"}</td>
                    <td><strong>#${p.idpedido}</strong></td>
                    <td>${window.escHtml(p.tipoEntrega || "RECOJO")}</td>
                    <td>${window.escHtml(cliNom)}</td>
                    <td><strong>S/ ${parseFloat(p.total || 0).toFixed(2)}</strong></td>
                    <td><span class="badge ${p.estadoPago === 'PAGADO' ? 'badge-efectivo' : 'badge-anulada'}">${window.escHtml(p.estadoPago || "PENDIENTE")}</span></td>
                    <td>${window.escHtml(p.estado)}</td>
                    <td><a href="../Pedidos/gestion-pedidos.html" class="btn-icon" title="Ir a Gestión"><i class="fa-solid fa-up-right-from-square"></i></a></td>
                </tr>
            `;
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("pedidosPagination", pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaPedidos = np;
                renderPedidos(lista);
            });
        }
    }

    tabHoy.addEventListener("click", () => {
        isTabHoy = true;
        tabHoy.classList.add("active");
        tabHoy.style.background = "#4A3B32";
        tabHoy.style.color = "white";
        tabTodas.classList.remove("active");
        tabTodas.style.background = "white";
        tabTodas.style.color = "#4A3B32";
        actionBarTodas.style.display = "none";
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
        actionBarTodas.style.display = "flex";
        rowTotalizador.style.display = "none";
        if (btnExportExcel) btnExportExcel.style.display = "inline-flex";
        cargarVentas(true);
    });

    const debouncedVentas = typeof window.debounce === "function" ? window.debounce(() => cargarVentas(true), 300) : () => cargarVentas(true);
    const debouncedPedidos = typeof window.debounce === "function" ? window.debounce(() => filtrarPedidos(true), 300) : () => filtrarPedidos(true);

    searchInput.addEventListener("input", debouncedVentas);
    if (filterEstadoVenta) filterEstadoVenta.addEventListener("change", () => cargarVentas(true));
    fechaInicio.addEventListener("change", () => cargarVentas(true));
    fechaFin.addEventListener("change", () => cargarVentas(true));
    btnLimpiar.addEventListener("click", () => {
        searchInput.value = "";
        if (filterEstadoVenta) filterEstadoVenta.value = "";
        fechaInicio.value = "";
        fechaFin.value = "";
        cargarVentas(true);
    });

    searchPedidoInput.addEventListener("input", debouncedPedidos);
    fechaInicioPedido.addEventListener("change", () => filtrarPedidos(true));
    fechaFinPedido.addEventListener("change", () => filtrarPedidos(true));
    filterEstadoPedido.addEventListener("change", () => filtrarPedidos(true));
    btnLimpiarPedidos.addEventListener("click", () => {
        searchPedidoInput.value = "";
        fechaInicioPedido.value = "";
        fechaFinPedido.value = "";
        filterEstadoPedido.value = "";
        filtrarPedidos(true);
    });

    if (btnExportExcel) {
        btnExportExcel.addEventListener("click", () => {
            const wb = XLSX.utils.table_to_book(document.getElementById("ventasTable"), { sheet: "Ventas" });
            XLSX.writeFile(wb, "Historial_Ventas.xlsx");
        });
    }
    if (btnExportExcelPedidos) {
        btnExportExcelPedidos.style.display = "inline-flex";
        btnExportExcelPedidos.addEventListener("click", () => {
            const wb = XLSX.utils.table_to_book(document.getElementById("pedidosTable"), { sheet: "Pedidos" });
            XLSX.writeFile(wb, "Historial_Pedidos.xlsx");
        });
    }

    btnCerrarDetalles.addEventListener("click", () => { detallesModalOverlay.style.display = "none"; });
    btnWaCerrar.addEventListener("click", () => { waModalOverlay.style.display = "none"; });
    btnWaEnviar.addEventListener("click", () => { waModalOverlay.style.display = "none"; });

    await cargarVentas(true);

    const params = new URLSearchParams(window.location.search);
    if (params.get("tab") === "pedidos") switchMainTab("PEDIDOS");
    const idv = params.get("idventa");
    if (idv) {
        tabTodas.click();
        setTimeout(() => window.abrirDetalles(idv), 250);
    }
});
