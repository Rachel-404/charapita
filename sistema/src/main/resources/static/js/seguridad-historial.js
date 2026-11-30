document.addEventListener("DOMContentLoaded", () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));

    const alertContainer = document.getElementById("alertContainer");
    const seguridadTable = document.getElementById("seguridadTable")?.querySelector("tbody");
    const fechaInicio = document.getElementById("fechaInicio");
    const fechaFin = document.getElementById("fechaFin");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnRefrescar = document.getElementById("btnRefrescar");
    const btnExportarExcel = document.getElementById("btnExportarExcel");

    let historialData = [];
    let ultimosFiltrados = [];
    let paginaActual = 1;

    function mostrarAlerta(mensaje, tipo = "success") {
        if (!alertContainer) return;
        alertContainer.style.display = "flex";
        alertContainer.className = `alert-container alert-${tipo}`;
        alertContainer.innerHTML = `
            <i class="fa-solid ${tipo === "success" ? "fa-circle-check" : "fa-circle-exclamation"}"></i>
            <span>${esc(mensaje)}</span>
        `;
        setTimeout(() => { alertContainer.style.display = "none"; }, 3500);
    }

    async function cargarHistorial(mostrarToast = false) {
        if (seguridadTable) {
            seguridadTable.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px;"><i class="fa-solid fa-spinner fa-spin"></i> Cargando accesos...</td></tr>';
        }
        try {
            const data = await api("/api/reportes/accesos");
            historialData = Array.isArray(data) ? data : [];
            aplicarFiltros();
            if (mostrarToast) mostrarAlerta("Historial de accesos actualizado.", "success");
        } catch (err) {
            mostrarAlerta(err.message || "Error al consultar el historial de accesos.", "danger");
            if (seguridadTable) {
                seguridadTable.innerHTML = `<tr><td colspan="5" style="text-align:center; padding:20px; color:#c62828;">${esc(err.message || "Error de conexión.")}</td></tr>`;
            }
        }
    }

    function renderizarHistorial(data) {
        ultimosFiltrados = data;
        if (!seguridadTable) return;
        seguridadTable.innerHTML = "";
        if (!data || data.length === 0) {
            seguridadTable.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px;">No hay registros de acceso.</td></tr>';
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("seguridadPagination", 1, 1, 0, () => {});
            }
            return;
        }

        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(data, paginaActual, 8)
            : { items: data, pagina: 1, totalPaginas: 1, total: data.length };
        paginaActual = pag.pagina;

        pag.items.forEach(hs => {
            const fa = hs.fechaIngreso ? new Date(hs.fechaIngreso).toLocaleString("es-PE") : "-";
            const nombreUsu = hs.usuario
                ? `${hs.usuario.nombre || ""} ${hs.usuario.apellido || ""}`.trim() || hs.usuario.correo
                : "Usuario";
            const rolNom = hs.usuario?.rol?.nombre || "SESIÓN";
            const detalle = [hs.usuario?.correo, hs.navegador].filter(Boolean).join(" | ");

            const row = document.createElement("tr");
            row.innerHTML = `
                <td>${esc(fa)}</td>
                <td>${esc(rolNom)}</td>
                <td><strong>${esc(nombreUsu)}</strong></td>
                <td><span class="badge badge-active">INGRESO AL SISTEMA</span></td>
                <td>${esc(detalle || "-")}</td>
            `;
            seguridadTable.appendChild(row);
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("seguridadPagination", pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaActual = np;
                renderizarHistorial(ultimosFiltrados);
            });
        }
    }

    function aplicarFiltros() {
        paginaActual = 1;
        const fi = fechaInicio?.value ? new Date(`${fechaInicio.value}T00:00:00`) : null;
        const ff = fechaFin?.value ? new Date(`${fechaFin.value}T23:59:59`) : null;

        const filtrados = historialData.filter(m => {
            const fh = m.fechaIngreso ? new Date(m.fechaIngreso) : null;
            if (fh) {
                if (fi && fh < fi) return false;
                if (ff && fh > ff) return false;
            }
            return true;
        });
        renderizarHistorial(filtrados);
    }

    fechaInicio?.addEventListener("change", aplicarFiltros);
    fechaFin?.addEventListener("change", aplicarFiltros);
    btnLimpiar?.addEventListener("click", () => {
        if (fechaInicio) fechaInicio.value = "";
        if (fechaFin) fechaFin.value = "";
        paginaActual = 1;
        renderizarHistorial(historialData);
    });

    btnRefrescar?.addEventListener("click", () => {
        window.withLoading(btnRefrescar, () => cargarHistorial(true), "Actualizando...");
    });

    btnExportarExcel?.addEventListener("click", () => {
        if (typeof XLSX === "undefined") {
            mostrarAlerta("Librería de exportación Excel no disponible.", "danger");
            return;
        }
        if (ultimosFiltrados.length === 0) {
            mostrarAlerta("No hay datos para exportar.", "danger");
            return;
        }
        const rows = [["Fecha y Hora", "Rol", "Usuario", "Acción", "Detalles"]];
        ultimosFiltrados.forEach(hs => {
            const fa = hs.fechaIngreso ? new Date(hs.fechaIngreso).toLocaleString("es-PE") : "-";
            const nombreUsu = hs.usuario ? `${hs.usuario.nombre || ""} ${hs.usuario.apellido || ""}`.trim() : "Usuario";
            const rolNom = hs.usuario?.rol?.nombre || "SESIÓN";
            const detalle = [hs.usuario?.correo, hs.navegador].filter(Boolean).join(" | ");
            rows.push([fa, rolNom, nombreUsu, "INGRESO AL SISTEMA", detalle]);
        });
        const ws = XLSX.utils.aoa_to_sheet(rows);
        const wb = XLSX.utils.book_new();
        XLSX.utils.book_append_sheet(wb, ws, "Historial_Seguridad");
        XLSX.writeFile(wb, `Historial_Seguridad_${new Date().toISOString().slice(0, 10)}.xlsx`);
    });

    cargarHistorial(false);
});
