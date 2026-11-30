document.addEventListener("DOMContentLoaded", () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));
    const currentUser = (window.getUsuarioActual ? window.getUsuarioActual() : null) || {};
    const rolActual = String(currentUser.rol || "").toUpperCase();

    const alertContainer = document.getElementById("alertContainer");
    const mermasTable = document.getElementById("mermasTable")?.querySelector("tbody");
    const searchInput = document.getElementById("searchInput");
    const fechaInicio = document.getElementById("fechaInicio");
    const fechaFin = document.getElementById("fechaFin");
    const filterMotivo = document.getElementById("filterMotivo");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnExportExcel = document.getElementById("btnExportExcel");

    const mermaModal = document.getElementById("mermaModal");
    const motivoMermaModal = document.getElementById("motivoMermaModal");
    const mermaForm = document.getElementById("mermaForm");
    const motivoMermaForm = document.getElementById("motivoMermaForm");

    if (btnExportExcel) {
        btnExportExcel.style.display = ["ADMINISTRADOR", "SUPERVISOR", "CONTADOR"].includes(rolActual)
            ? "inline-flex"
            : "none";
    }

    let productosData = [];
    let inventariosMap = new Map();
    let motivosData = [];
    let usuariosData = [];
    let mermasData = [];
    let paginaActual = 1;

    function mostrarAlerta(mensaje, tipo = "success") {
        if (!alertContainer) return;
        alertContainer.innerHTML = `
            <div style="padding:12px 16px; border-radius:6px; display:flex; align-items:center; gap:10px; font-weight:500;
                background:${tipo === "success" ? "#e8f5e9" : "#ffebee"};
                color:${tipo === "success" ? "#2e7d32" : "#c62828"};
                border:1px solid ${tipo === "success" ? "#c8e6c9" : "#ffcdd2"};">
                <i class="fa-solid ${tipo === "success" ? "fa-circle-check" : "fa-circle-exclamation"}"></i>
                <span>${esc(mensaje)}</span>
            </div>
        `;
        setTimeout(() => { alertContainer.innerHTML = ""; }, 4000);
    }

    async function cargarTodo() {
        if (mermasTable) {
            mermasTable.innerHTML = '<tr><td colspan="7" style="text-align:center; padding:20px;"><i class="fa-solid fa-spinner fa-spin"></i> Cargando mermas...</td></tr>';
        }
        try {
            const [mList, motList, prodList, invList, usrList] = await Promise.all([
                api("/api/mermas"),
                api("/api/motivomermas"),
                api("/api/productos"),
                api("/api/inventarios").catch(() => []),
                api("/api/usuarios").catch(() => (currentUser.idusuario ? [currentUser] : []))
            ]);

            mermasData = Array.isArray(mList) ? mList : [];
            motivosData = Array.isArray(motList) ? motList : [];
            productosData = Array.isArray(prodList) ? prodList : [];
            usuariosData = Array.isArray(usrList) ? usrList : [];

            inventariosMap = new Map();
            (Array.isArray(invList) ? invList : []).forEach(inv => {
                if (inv.producto?.idproducto != null) {
                    inventariosMap.set(inv.producto.idproducto, Number(inv.stockactual || 0));
                }
            });

            poblarSelectores();
            aplicarFiltros(false);
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar mermas.", "danger");
            if (mermasTable) {
                mermasTable.innerHTML = `<tr><td colspan="7" style="text-align:center; padding:20px; color:#c62828;">${esc(err.message || "Error de conexión.")}</td></tr>`;
            }
        }
    }

    function poblarSelectores() {
        const motSel = document.getElementById("idmotivo");
        const prevMot = filterMotivo ? filterMotivo.value : "";

        if (filterMotivo) {
            filterMotivo.innerHTML = '<option value="">Todos los motivos</option>';
            motivosData.forEach(m => {
                filterMotivo.innerHTML += `<option value="${m.idmotivo}">${esc(m.descripcion)}</option>`;
            });
            filterMotivo.value = prevMot;
        }
        if (motSel) {
            motSel.innerHTML = '<option value="">Seleccione motivo...</option>';
            motivosData.forEach(m => {
                motSel.innerHTML += `<option value="${m.idmotivo}">${esc(m.descripcion)}</option>`;
            });
        }

        const prodSel = document.getElementById("idproducto");
        if (prodSel) {
            prodSel.innerHTML = '<option value="">Seleccione producto...</option>';
            productosData.forEach(p => {
                const stock = inventariosMap.get(p.idproducto) ?? 0;
                if (stock > 0) {
                    prodSel.innerHTML += `<option value="${p.idproducto}">${esc(p.nombre)} (Stock: ${stock})</option>`;
                }
            });
        }

        const usrSel = document.getElementById("idusuario");
        if (usrSel) {
            usrSel.innerHTML = '<option value="">Seleccione responsable...</option>';
            usuariosData.forEach(u => {
                const nombre = `${u.nombre || ""} ${u.apellido || ""}`.trim();
                const rolNom = u.rol?.nombre || u.rol || "";
                usrSel.innerHTML += `<option value="${u.idusuario}">${esc(nombre)}${rolNom ? ` (${esc(rolNom)})` : ""}</option>`;
            });
            if (currentUser.idusuario) usrSel.value = String(currentUser.idusuario);
        }
    }

    function renderizarMermas(lista) {
        if (!mermasTable) return;
        mermasTable.innerHTML = "";
        if (!lista || lista.length === 0) {
            mermasTable.innerHTML = '<tr><td colspan="7" style="text-align:center; padding:20px;">No hay mermas registradas.</td></tr>';
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("mermasPagination", 1, 1, 0, () => {});
            }
            return;
        }

        const ordenadas = [...lista].sort((a, b) => new Date(b.fechahora || 0) - new Date(a.fechahora || 0));
        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(ordenadas, paginaActual, 8)
            : { items: ordenadas, pagina: 1, totalPaginas: 1, total: ordenadas.length };
        paginaActual = pag.pagina;

        pag.items.forEach(m => {
            const fechaStr = m.fechahora ? new Date(m.fechahora).toLocaleString("es-PE") : "-";
            const precio = Number(m.producto?.precio || 0);
            const cant = Number(m.cantidad || 0);
            const perdida = precio * cant;

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${esc(fechaStr)}</td>
                <td><strong>${esc(m.producto?.nombre || "-")}</strong></td>
                <td><span style="color:#c62828; font-weight:700;">-${cant}</span></td>
                <td>${esc(m.motivomerma?.descripcion || "-")}</td>
                <td>Almacén / Inventario</td>
                <td>S/ ${perdida.toFixed(2)}</td>
                <td><span style="background:#ffebee; color:#c62828; padding:4px 8px; border-radius:12px; font-size:0.8rem; font-weight:600;">Registrada</span></td>
            `;
            mermasTable.appendChild(tr);
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("mermasPagination", pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaActual = np;
                renderizarMermas(lista);
            });
        }
    }

    function aplicarFiltros(resetPage = true) {
        if (resetPage === true) paginaActual = 1;
        const q = (searchInput?.value || "").toLowerCase().trim();
        const fi = fechaInicio?.value ? new Date(`${fechaInicio.value}T00:00:00`) : null;
        const ff = fechaFin?.value ? new Date(`${fechaFin.value}T23:59:59`) : null;
        const motId = filterMotivo?.value || "";

        const filtradas = mermasData.filter(m => {
            const nombreProd = (m.producto?.nombre || "").toLowerCase();
            const descMot = (m.motivomerma?.descripcion || "").toLowerCase();
            if (q && !nombreProd.includes(q) && !descMot.includes(q)) return false;
            if (motId && String(m.motivomerma?.idmotivo || "") !== motId) return false;
            if ((fi || ff) && m.fechahora) {
                const fm = new Date(m.fechahora);
                if (fi && fm < fi) return false;
                if (ff && fm > ff) return false;
            }
            return true;
        });

        renderizarMermas(filtradas);
    }

    const aplicarDebounced = typeof window.debounce === "function"
        ? window.debounce(() => aplicarFiltros(true), 250)
        : () => aplicarFiltros(true);

    searchInput?.addEventListener("input", aplicarDebounced);
    fechaInicio?.addEventListener("change", () => aplicarFiltros(true));
    fechaFin?.addEventListener("change", () => aplicarFiltros(true));
    filterMotivo?.addEventListener("change", () => aplicarFiltros(true));
    btnLimpiar?.addEventListener("click", () => {
        if (searchInput) searchInput.value = "";
        if (fechaInicio) fechaInicio.value = "";
        if (fechaFin) fechaFin.value = "";
        if (filterMotivo) filterMotivo.value = "";
        aplicarFiltros(true);
    });

    btnExportExcel?.addEventListener("click", () => {
        if (typeof XLSX === "undefined") {
            mostrarAlerta("Librería de exportación Excel no disponible.", "danger");
            return;
        }
        const ws = XLSX.utils.table_to_sheet(document.getElementById("mermasTable"));
        const wb = XLSX.utils.book_new();
        XLSX.utils.book_append_sheet(wb, ws, "Mermas");
        XLSX.writeFile(wb, `Mermas_${new Date().toISOString().slice(0, 10)}.xlsx`);
    });

    document.getElementById("btnNuevaMerma")?.addEventListener("click", () => {
        mermaForm?.reset();
        const usrSel = document.getElementById("idusuario");
        if (usrSel && currentUser.idusuario) usrSel.value = String(currentUser.idusuario);
        if (mermaModal) mermaModal.style.display = "flex";
    });
    document.getElementById("btnCloseModal")?.addEventListener("click", () => { mermaModal.style.display = "none"; });
    document.getElementById("btnCancelModal")?.addEventListener("click", () => { mermaModal.style.display = "none"; });

    document.getElementById("btnNuevoMotivo")?.addEventListener("click", () => {
        motivoMermaForm?.reset();
        if (motivoMermaModal) motivoMermaModal.style.display = "flex";
    });
    document.getElementById("btnCloseMotivoModal")?.addEventListener("click", () => { motivoMermaModal.style.display = "none"; });
    document.getElementById("btnCancelMotivoModal")?.addEventListener("click", () => { motivoMermaModal.style.display = "none"; });

    mermaForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idproducto = parseInt(document.getElementById("idproducto").value, 10);
        const idmotivo = parseInt(document.getElementById("idmotivo").value, 10);
        const cantidad = parseInt(document.getElementById("cantidad").value, 10);
        const stockDisp = inventariosMap.get(idproducto) ?? 0;

        if (!idproducto || !idmotivo || Number.isNaN(cantidad) || cantidad <= 0) {
            mostrarAlerta("Completa todos los campos obligatorios con valores válidos.", "danger");
            return;
        }
        if (cantidad > stockDisp) {
            mostrarAlerta(`Cantidad supera el stock disponible (${stockDisp} u.).`, "danger");
            return;
        }

        const btnSave = document.getElementById("btnSaveMerma");
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/mermas", {
                    method: "POST",
                    body: JSON.stringify({
                        producto: { idproducto },
                        motivomerma: { idmotivo },
                        cantidad
                    })
                });
                mermaModal.style.display = "none";
                mostrarAlerta("Merma registrada y descontada del inventario.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "Error al registrar merma.", "danger");
            }
        }, "Guardando...");
    });

    motivoMermaForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const desc = document.getElementById("motivo_descripcion").value.trim();
        if (!desc) return;
        const btnSave = document.getElementById("btnSaveMotivo");
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/motivomermas", {
                    method: "POST",
                    body: JSON.stringify({ descripcion: desc })
                });
                motivoMermaModal.style.display = "none";
                mostrarAlerta("Motivo de merma creado correctamente.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "Error al crear motivo.", "danger");
            }
        }, "Guardando...");
    });

    cargarTodo();
});
