document.addEventListener("DOMContentLoaded", async () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));

    const alertContainer = document.getElementById("alertContainer");
    const tablaBody = document.querySelector("#tablaCatalogo tbody");
    const thExtra = document.getElementById("thExtra");
    const searchInput = document.getElementById("searchCatalogo");
    const btnNuevo = document.getElementById("btnNuevoCatalogo");
    const modal = document.getElementById("catalogoModal");
    const form = document.getElementById("catalogoForm");

    const CATALOGOS = {
        categorias: {
            titulo: "Categoría",
            endpoint: "/api/categorias",
            idField: "idcategoria",
            mainField: "nombre",
            mainLabel: "Nombre de Categoría",
            extraField: "descripcion"
        },
        presentaciones: {
            titulo: "Presentación",
            endpoint: "/api/presentacion",
            idField: "idpresentacion",
            mainField: "descripcion",
            mainLabel: "Descripción de Presentación",
            extraField: null
        },
        motivos: {
            titulo: "Motivo de Merma",
            endpoint: "/api/motivomermas",
            idField: "idmotivo",
            mainField: "descripcion",
            mainLabel: "Descripción del Motivo",
            extraField: null
        },
        tiposCliente: {
            titulo: "Tipo de Cliente",
            endpoint: "/api/tipoclientes",
            idField: "idtipocliente",
            mainField: "nombre",
            mainLabel: "Nombre del Tipo de Cliente",
            extraField: null
        },
        metodosPago: {
            titulo: "Método de Pago",
            endpoint: "/api/metodopagos",
            idField: "idmetodo",
            mainField: "nombre",
            mainLabel: "Nombre del Método de Pago",
            extraField: null
        },
        tiposComprobante: {
            titulo: "Tipo de Comprobante",
            endpoint: "/api/tipocomprobantes",
            idField: "idtipo",
            mainField: "nombre",
            mainLabel: "Nombre del Tipo de Comprobante",
            extraField: null
        },
        cajas: {
            titulo: "Caja Física",
            endpoint: "/api/caja",
            idField: "idcaja",
            mainField: "nombre",
            mainLabel: "Nombre de Caja",
            extraField: null
        }
    };

    let tabActual = "categorias";
    let listaActual = [];
    let paginaActual = 1;

    function mostrarAlerta(mensaje, tipo = "success") {
        if (!alertContainer) return;
        alertContainer.innerHTML = `
            <div style="padding:12px 16px; border-radius:6px; font-weight:500;
                background:${tipo === "success" ? "#e8f5e9" : "#ffebee"};
                color:${tipo === "success" ? "#2e7d32" : "#c62828"};
                border:1px solid ${tipo === "success" ? "#c8e6c9" : "#ffcdd2"};">
                ${esc(mensaje)}
            </div>
        `;
        setTimeout(() => { alertContainer.innerHTML = ""; }, 3500);
    }

    async function cargarCatalogo() {
        const cfg = CATALOGOS[tabActual];
        if (!cfg) return;
        thExtra.style.display = cfg.extraField ? "table-cell" : "none";
        tablaBody.innerHTML = `<tr><td colspan="${cfg.extraField ? 5 : 4}" style="text-align:center; padding:20px;">Cargando...</td></tr>`;
        try {
            const data = await api(cfg.endpoint);
            listaActual = Array.isArray(data) ? data : [];
            renderTabla();
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar catálogo.", "danger");
            tablaBody.innerHTML = `<tr><td colspan="${cfg.extraField ? 5 : 4}" style="text-align:center; padding:20px; color:#c62828;">${esc(err.message)}</td></tr>`;
        }
    }

    function renderTabla() {
        const cfg = CATALOGOS[tabActual];
        const term = (searchInput.value || "").toLowerCase().trim();
        const filtrados = listaActual.filter(item => {
            const vMain = String(item[cfg.mainField] || "").toLowerCase();
            const vExtra = cfg.extraField ? String(item[cfg.extraField] || "").toLowerCase() : "";
            return !term || vMain.includes(term) || vExtra.includes(term);
        });

        const colSpan = cfg.extraField ? 5 : 4;
        if (filtrados.length === 0) {
            tablaBody.innerHTML = `<tr><td colspan="${colSpan}" style="text-align:center; padding:20px;">No hay registros encontrados.</td></tr>`;
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("catalogosPagination", 1, 1, 0, () => {});
            }
            return;
        }

        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(filtrados, paginaActual, 8)
            : { items: filtrados, pagina: 1, totalPaginas: 1, total: filtrados.length };
        paginaActual = pag.pagina;

        tablaBody.innerHTML = "";
        pag.items.forEach(item => {
            const id = item[cfg.idField];
            const activo = item.estado !== false;
            const badge = activo
                ? '<span class="badge badge-active">Activo</span>'
                : '<span class="badge badge-inactive">Inactivo</span>';
            const toggleIcon = activo ? "fa-ban" : "fa-circle-check";
            const toggleColor = activo ? "#e65100" : "#2e7d32";
            const toggleTitle = activo ? "Desactivar" : "Activar";

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td><strong>#${esc(id)}</strong></td>
                <td>${esc(item[cfg.mainField] || "-")}</td>
                ${cfg.extraField ? `<td>${esc(item[cfg.extraField] || "-")}</td>` : ""}
                <td>${badge}</td>
                <td style="text-align:center; white-space:nowrap;">
                    <button type="button" class="btn-icon" onclick="editarCatItem(${id})" title="Editar"><i class="fa-solid fa-pen-to-square" style="color:#1565c0;"></i></button>
                    <button type="button" class="btn-icon" onclick="toggleCatItem(${id}, ${activo})" title="${toggleTitle}"><i class="fa-solid ${toggleIcon}" style="color:${toggleColor};"></i></button>
                </td>
            `;
            tablaBody.appendChild(tr);
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("catalogosPagination", pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaActual = np;
                renderTabla();
            });
        }
    }

    function abrirModal(item = null) {
        const cfg = CATALOGOS[tabActual];
        form.reset();
        document.getElementById("catItemId").value = item ? String(item[cfg.idField]) : "";
        document.getElementById("modalCatalogoTitulo").textContent = item ? `Editar ${cfg.titulo}` : `Nuevo ${cfg.titulo}`;
        document.getElementById("lblCampoPrincipal").innerHTML = `${esc(cfg.mainLabel)} <span style="color:#c62828;">*</span>`;
        document.getElementById("catCampoPrincipal").value = item ? (item[cfg.mainField] || "") : "";

        const grpExtra = document.getElementById("grupoCampoExtra");
        if (cfg.extraField) {
            grpExtra.style.display = "block";
            document.getElementById("catCampoExtra").value = item ? (item[cfg.extraField] || "") : "";
        } else {
            grpExtra.style.display = "none";
        }
        modal.style.display = "flex";
        document.getElementById("catCampoPrincipal").focus();
    }

    window.editarCatItem = (id) => {
        const cfg = CATALOGOS[tabActual];
        const item = listaActual.find(x => x[cfg.idField] === id);
        if (item) abrirModal(item);
    };

    window.toggleCatItem = async (id, estadoActual) => {
        const cfg = CATALOGOS[tabActual];
        try {
            await api(`${cfg.endpoint}/${id}/estado?activo=${!estadoActual}`, { method: "PATCH" });
            mostrarAlerta(`${cfg.titulo} ${!estadoActual ? "activado" : "desactivado"} correctamente.`, "success");
            await cargarCatalogo();
        } catch (err) {
            mostrarAlerta(err.message || "No se pudo cambiar el estado.", "danger");
        }
    };

    document.querySelectorAll("#catalogosTabs .tab-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            document.querySelectorAll("#catalogosTabs .tab-btn").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            tabActual = btn.dataset.cat;
            searchInput.value = "";
            paginaActual = 1;
            cargarCatalogo();
        });
    });

    const debouncedSearch = typeof window.debounce === "function"
        ? window.debounce(() => { paginaActual = 1; renderTabla(); }, 250)
        : () => { paginaActual = 1; renderTabla(); };
    searchInput.addEventListener("input", debouncedSearch);

    btnNuevo.addEventListener("click", () => abrirModal(null));
    document.getElementById("btnCerrarCatModal").addEventListener("click", () => { modal.style.display = "none"; });
    document.getElementById("btnCancelarCatModal").addEventListener("click", () => { modal.style.display = "none"; });

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        const cfg = CATALOGOS[tabActual];
        const idRaw = document.getElementById("catItemId").value;
        const id = idRaw ? parseInt(idRaw, 10) : null;
        const mainVal = document.getElementById("catCampoPrincipal").value.trim();
        if (!mainVal) {
            mostrarAlerta("El campo principal es obligatorio.", "danger");
            return;
        }
        const payload = { [cfg.mainField]: mainVal };
        if (cfg.extraField) {
            payload[cfg.extraField] = document.getElementById("catCampoExtra").value.trim();
        }

        const btnSave = document.getElementById("btnGuardarCatModal");
        await window.withLoading(btnSave, async () => {
            try {
                if (id) {
                    await api(`${cfg.endpoint}/${id}`, { method: "PUT", body: payload });
                    mostrarAlerta(`${cfg.titulo} actualizado correctamente.`, "success");
                } else {
                    await api(cfg.endpoint, { method: "POST", body: payload });
                    mostrarAlerta(`${cfg.titulo} registrado correctamente.`, "success");
                }
                modal.style.display = "none";
                await cargarCatalogo();
            } catch (err) {
                mostrarAlerta(err.message || "Error al guardar el registro.", "danger");
            }
        }, "Guardando...");
    });

    await cargarCatalogo();
});
