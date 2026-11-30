document.addEventListener("DOMContentLoaded", async () => {
    const alertContainer = document.getElementById("alertContainer");
    const cajaTable = document.getElementById("cajaTable").querySelector("tbody");

    const fechaInicio = document.getElementById("fechaInicio");
    const fechaFin = document.getElementById("fechaFin");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnExportarExcel = document.getElementById("btnExportarExcel");

    let historialData = [];
    let paginaActual = 1;
    let ultimosFiltrados = [];

    await cargarHistorial();

    async function cargarHistorial() {
        try {
            const lista = await window.apiFetch("/api/movimientocajas");
            historialData = (lista || []).sort((a, b) => (b.idmovimiento || 0) - (a.idmovimiento || 0));
            aplicarFiltros();
        } catch (err) {
            cajaTable.innerHTML = `<tr><td colspan="9" style="text-align: center; padding: 20px; color: #c62828;">${window.escHtml(err.message)}</td></tr>`;
        }
    }

    function renderizarHistorial(data) {
        ultimosFiltrados = data;
        cajaTable.innerHTML = "";
        if (data.length === 0) {
            cajaTable.innerHTML = `<tr><td colspan="9" style="text-align: center; padding: 20px;">No hay movimientos registrados.</td></tr>`;
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("cajaPagination", 1, 1, 0, () => {});
            }
            return;
        }
        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(data, paginaActual, 8)
            : { items: data, pagina: 1, totalPaginas: 1, total: data.length };
        paginaActual = pag.pagina;

        pag.items.forEach(mov => {
            const row = document.createElement("tr");
            const abierta = mov.fh_cierre == null;
            const badgeClass = abierta ? "badge-active" : "badge-inactive";
            const estadoText = abierta ? "ABIERTA" : "CERRADA";
            const fa = mov.fh_apertura ? new Date(mov.fh_apertura).toLocaleString("es-PE") : "-";
            const fc = mov.fh_cierre ? new Date(mov.fh_cierre).toLocaleString("es-PE") : "-";
            const ma = mov.montoinicial != null ? "S/ " + parseFloat(mov.montoinicial).toFixed(2) : "-";
            const mf = mov.montofinal != null ? "S/ " + parseFloat(mov.montofinal).toFixed(2) : "-";
            const nomCaja = mov.caja?.nombre || "-";
            const nomUsuario = mov.usuario ? `${mov.usuario.nombre || ""} ${mov.usuario.apellido || ""}`.trim() : "-";
            const obsDif = mov.diferencia != null ? `Dif: S/ ${parseFloat(mov.diferencia).toFixed(2)}` : "-";

            row.innerHTML = `
                <td>MOV-${String(mov.idmovimiento).padStart(4, "0")}</td>
                <td>${window.escHtml(nomCaja)}</td>
                <td>${window.escHtml(nomUsuario)}</td>
                <td>${fa}</td>
                <td>${fc}</td>
                <td>${ma}</td>
                <td>${mf}</td>
                <td><span class="badge ${badgeClass}">${estadoText}</span></td>
                <td>${obsDif}</td>
            `;
            cajaTable.appendChild(row);
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("cajaPagination", pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaActual = np;
                renderizarHistorial(ultimosFiltrados);
            });
        }
    }

    function aplicarFiltros() {
        paginaActual = 1;
        const fi = fechaInicio.value ? new Date(fechaInicio.value + "T00:00:00") : null;
        const ff = fechaFin.value ? new Date(fechaFin.value + "T23:59:59") : null;

        const filtrados = historialData.filter(m => {
            const fh = m.fh_apertura ? new Date(m.fh_apertura) : null;
            if (fh) {
                if (fi && fh < fi) return false;
                if (ff && fh > ff) return false;
            }
            return true;
        });

        renderizarHistorial(filtrados);
    }

    fechaInicio.addEventListener("change", aplicarFiltros);
    fechaFin.addEventListener("change", aplicarFiltros);

    btnLimpiar.addEventListener("click", () => {
        fechaInicio.value = "";
        fechaFin.value = "";
        aplicarFiltros();
    });

    btnExportarExcel.addEventListener("click", () => {
        const trs = Array.from(cajaTable.querySelectorAll("tr"));
        if (trs.length === 0 || (trs.length === 1 && trs[0].innerText.includes("No hay movimientos"))) {
            mostrarAlerta("No hay datos para exportar.", "danger");
            return;
        }

        const data = [["ID Movimiento", "Caja", "Usuario", "Fecha Apertura", "Fecha Cierre", "Monto Apertura", "Monto Final", "Estado", "Observación"]];
        trs.forEach(tr => {
            const tds = tr.querySelectorAll("td");
            if (tds.length === 9) {
                data.push(Array.from(tds).map(td => td.innerText));
            }
        });

        const ws = XLSX.utils.aoa_to_sheet(data);
        const wb = XLSX.utils.book_new();
        XLSX.utils.book_append_sheet(wb, ws, "Historial_Caja");
        XLSX.writeFile(wb, "Historial_Caja.xlsx");
    });

    function mostrarAlerta(mensaje, tipo) {
        alertContainer.style.display = "flex";
        alertContainer.className = `alert-container alert-${tipo}`;
        alertContainer.innerHTML = `
            <i class="fa-solid ${tipo === "success" ? "fa-circle-check" : "fa-circle-exclamation"}"></i>
            <span>${mensaje}</span>
        `;
        setTimeout(() => { alertContainer.style.display = "none"; }, 4000);
    }
});
