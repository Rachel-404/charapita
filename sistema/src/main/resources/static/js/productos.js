document.addEventListener("DOMContentLoaded", async () => {
    const alertContainer = document.getElementById("alertContainer");
    const productosTable = document.getElementById("productosTable")?.querySelector("tbody");
    const searchInput = document.getElementById("searchInput");
    const filterCategoria = document.getElementById("filterCategoria");
    const filterStock = document.getElementById("filterStock");
    const btnLimpiar = document.getElementById("btnLimpiar");

    const productoModal = document.getElementById("productoModal");
    const stockModal = document.getElementById("stockModal");
    const categoriaModal = document.getElementById("categoriaModal");
    const presentacionModal = document.getElementById("presentacionModal");
    const historialProdModal = document.getElementById("historialProdModal");
    const ajusteStockModal = document.getElementById("ajusteStockModal");

    const productoForm = document.getElementById("productoForm");
    const stockForm = document.getElementById("stockForm");
    const ajusteForm = document.getElementById("ajusteForm");
    const categoriaForm = document.getElementById("categoriaForm");
    const presentacionForm = document.getElementById("presentacionForm");
    const btnAjusteManual = document.getElementById("btnAjusteManual");

    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));
    let currentUser = (window.getUsuarioActual ? window.getUsuarioActual() : null) || {};
    if (!currentUser.rol) {
        try {
            const me = await api("/api/usuarios/me");
            currentUser = {
                idusuario: me.idusuario,
                dni: me.dni,
                nombre: me.nombre,
                apellido: me.apellido,
                correo: me.correo,
                rol: (me?.rol?.nombre || "").trim().toUpperCase()
            };
        } catch (e) {
            return;
        }
    }
    const rolActual = String(currentUser.rol || "").toUpperCase();
    const esAdmin = rolActual === "ADMINISTRADOR";
    const puedeEditarPrecio = ["ADMINISTRADOR", "SUPERVISOR"].includes(rolActual);
    const puedeEditarProducto = ["ADMINISTRADOR", "SUPERVISOR"].includes(rolActual);
    const puedeCargarStock = ["ADMINISTRADOR", "SUPERVISOR", "ALMACENERO"].includes(rolActual);
    const puedeVerHistorial = ["ADMINISTRADOR", "SUPERVISOR", "ALMACENERO"].includes(rolActual);

    const puedeVerAlertas = ["ADMINISTRADOR", "ALMACENERO", "CONTADOR"].includes(rolActual);
    const filterStockBox = document.getElementById("filterStockBox");
    const alertasStockBanner = document.getElementById("alertasStockBanner");
    if (filterStockBox) filterStockBox.style.display = puedeVerAlertas ? "block" : "none";
    let alertasStock = new Map();

    if (puedeVerAlertas && filterStock) {
        const qsFiltro = new URLSearchParams(window.location.search).get("filtro");
        if (qsFiltro && qsFiltro.toLowerCase() === "alertas") {
            filterStock.value = "ALERTAS";
        }
    }

    if (btnAjusteManual) btnAjusteManual.style.display = esAdmin ? "inline-flex" : "none";
    const btnNuevoProductoEl = document.getElementById("btnNuevoProducto");
    if (btnNuevoProductoEl) btnNuevoProductoEl.style.display = esAdmin ? "inline-flex" : "none";
    const btnCargarStockEl = document.getElementById("btnCargarStock");
    if (btnCargarStockEl) btnCargarStockEl.style.display = puedeCargarStock ? "inline-flex" : "none";
    const btnNuevaCatEl = document.getElementById("btnNuevaCategoria");
    if (btnNuevaCatEl) btnNuevaCatEl.style.display = puedeCargarStock ? "inline-flex" : "none";
    const btnNuevaPresEl = document.getElementById("btnNuevaPresentacion");
    if (btnNuevaPresEl) btnNuevaPresEl.style.display = puedeCargarStock ? "inline-flex" : "none";

    let categoriasData = [];
    let presentacionesData = [];
    let productosData = [];
    let inventariosMap = new Map();
    let historialProductoActual = [];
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

    function renderAlertasBanner() {
        if (!alertasStockBanner || !puedeVerAlertas || alertasStock.size === 0) {
            if (alertasStockBanner) {
                alertasStockBanner.style.display = "none";
                alertasStockBanner.innerHTML = "";
            }
            return;
        }
        const soloAlertas = filterStock?.value === "ALERTAS";
        alertasStockBanner.style.display = "block";
        alertasStockBanner.innerHTML = `
            <div style="padding:12px 16px; border-radius:8px; background:#fff3e0; border:1px solid #ffe0b2; border-left:5px solid #e65100; color:#bf360c; display:flex; align-items:center; justify-content:space-between; gap:12px; flex-wrap:wrap;">
                <div style="display:flex; align-items:center; gap:10px;">
                    <i class="fa-solid fa-triangle-exclamation" style="font-size:1.15rem;"></i>
                    <span><strong>Alertas de Stock:</strong> ${alertasStock.size} producto(s) activo(s) en nivel agotado, crítico o bajo.</span>
                </div>
                <button type="button" id="btnToggleBannerAlertas" style="padding:7px 14px; border:none; border-radius:6px; background:${soloAlertas ? "#4A3B32" : "#e65100"}; color:#fff; font-weight:600; cursor:pointer;">
                    ${soloAlertas ? "Ver todos los productos" : "Ver solo alertas"}
                </button>
            </div>
        `;
        document.getElementById("btnToggleBannerAlertas")?.addEventListener("click", () => {
            if (!filterStock) return;
            filterStock.value = soloAlertas ? "" : "ALERTAS";
            renderAlertasBanner();
            aplicarFiltros(true);
        });
    }

    async function cargarTodo() {
        if (productosTable) {
            productosTable.innerHTML = '<tr><td colspan="10" style="text-align:center; padding:20px;"><i class="fa-solid fa-spinner fa-spin"></i> Cargando catálogo...</td></tr>';
        }
        try {
            const [cats, pres, prods, invs, alertas] = await Promise.all([
                api("/api/categorias"),
                api("/api/presentacion"),
                api("/api/productos"),
                api("/api/inventarios").catch(() => []),
                puedeVerAlertas ? api("/api/inventarios/alertas").catch(() => []) : Promise.resolve([])
            ]);
            categoriasData = Array.isArray(cats) ? cats : [];
            presentacionesData = Array.isArray(pres) ? pres : [];
            alertasStock = new Map((Array.isArray(alertas) ? alertas : []).map(a => [a.idproducto, a.nivel]));

            const invList = Array.isArray(invs) ? invs : [];
            inventariosMap = new Map();
            invList.forEach(inv => {
                const idProd = inv.producto?.idproducto;
                if (idProd != null) inventariosMap.set(idProd, inv);
            });

            productosData = (Array.isArray(prods) ? prods : []).map(p => {
                const inv = inventariosMap.get(p.idproducto);
                return {
                    ...p,
                    idinventario: inv ? inv.idinventario : null,
                    stockActual: inv && inv.stockactual != null ? Number(inv.stockactual) : 0,
                    stockMinimo: inv && inv.stockminimo != null ? Number(inv.stockminimo) : 0
                };
            });

            poblarSelectores();
            renderAlertasBanner();
            aplicarFiltros(false);
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar inventario.", "danger");
            if (productosTable) {
                productosTable.innerHTML = `<tr><td colspan="10" style="text-align:center; padding:20px; color:#c62828;">${esc(err.message || "Error de conexión.")}</td></tr>`;
            }
        }
    }

    function poblarSelectores() {
        const catSel = document.getElementById("idcategoria");
        const prevFilter = filterCategoria ? filterCategoria.value : "";

        if (filterCategoria) {
            filterCategoria.innerHTML = '<option value="">Todas las categorías</option>';
            categoriasData.forEach(c => {
                filterCategoria.innerHTML += `<option value="${c.idcategoria}">${esc(c.nombre)}</option>`;
            });
            filterCategoria.value = prevFilter;
        }
        if (catSel) {
            catSel.innerHTML = '<option value="">Seleccione...</option>';
            categoriasData.filter(c => c.estado !== false).forEach(c => {
                catSel.innerHTML += `<option value="${c.idcategoria}">${esc(c.nombre)}</option>`;
            });
        }

        const presSel = document.getElementById("idpresentacion");
        if (presSel) {
            presSel.innerHTML = '<option value="">Seleccione...</option>';
            presentacionesData.filter(p => p.estado !== false).forEach(p => {
                presSel.innerHTML += `<option value="${p.idpresentacion}">${esc(p.descripcion)}</option>`;
            });
        }

        const stockProdSel = document.getElementById("stock_idproducto");
        if (stockProdSel) {
            stockProdSel.innerHTML = '<option value="">Seleccione producto...</option>';
            productosData.forEach(p => {
                stockProdSel.innerHTML += `<option value="${p.idproducto}">${esc(p.sku || "")} - ${esc(p.nombre)} (Stock: ${p.stockActual})</option>`;
            });
        }

        const ajusteProdSel = document.getElementById("ajuste_idproducto");
        if (ajusteProdSel) {
            ajusteProdSel.innerHTML = '<option value="">Seleccione producto...</option>';
            productosData.forEach(p => {
                ajusteProdSel.innerHTML += `<option value="${p.idproducto}">${esc(p.sku || "")} - ${esc(p.nombre)} (Stock: ${p.stockActual})</option>`;
            });
        }
    }

    function renderizarProductos(lista) {
        if (!productosTable) return;
        productosTable.innerHTML = "";
        if (!lista || lista.length === 0) {
            productosTable.innerHTML = '<tr><td colspan="10" style="text-align:center; padding:20px;">No hay productos encontrados.</td></tr>';
            if (typeof window.renderPaginacion === "function") {
                window.renderPaginacion("productosPagination", 1, 1, 0, () => {});
            }
            return;
        }

        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(lista, paginaActual, 8)
            : { items: lista, pagina: 1, totalPaginas: 1, total: lista.length };
        paginaActual = pag.pagina;

        pag.items.forEach(p => {
            const stockClass = p.stockActual <= p.stockMinimo ? "stock-low" : "stock-ok";
            const estadoClass = p.estado ? "badge-active" : "badge-inactive";
            const estadoTexto = p.estado ? "Activo" : "Inactivo";
            const toggleTitle = p.estado ? "Desactivar" : "Activar";
            const toggleIcon = p.estado ? "fa-ban" : "fa-check";

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td><img src="../img/logo.png" class="prod-img" alt="Producto"></td>
                <td><strong>${esc(p.sku || "-")}</strong></td>
                <td>${esc(p.nombre)}</td>
                <td>${esc(p.categoria?.nombre || "-")}</td>
                <td>S/ ${Number(p.precio || 0).toFixed(2)}</td>
                <td>${esc(p.presentacion?.descripcion || "-")}</td>
                <td><span class="${stockClass}">${p.stockActual}</span>${alertasStock.has(p.idproducto) ? ` <span class="badge badge-inactive" title="Nivel de alerta">${esc(alertasStock.get(p.idproducto))}</span>` : ""}</td>
                <td>${p.stockMinimo}</td>
                <td><span class="badge ${estadoClass}">${estadoTexto}</span></td>
                <td>
                    ${puedeVerHistorial ? `<button class="btn-icon btn-history" onclick="abrirHistorialProducto(${p.idproducto})" title="Historial de Movimientos"><i class="fa-solid fa-clock-rotate-left"></i></button>` : ""}
                    ${puedeEditarProducto ? `<button class="btn-icon btn-edit" onclick="abrirModalProducto(${p.idproducto})" title="Editar"><i class="fa-solid fa-pen-to-square"></i></button>` : ""}
                    ${esAdmin ? `<button class="btn-icon btn-delete" onclick="toggleEstadoProducto(${p.idproducto}, ${Boolean(p.estado)})" title="${toggleTitle}"><i class="fa-solid ${toggleIcon}"></i></button>` : ""}
                    ${(!puedeVerHistorial && !puedeEditarProducto && !esAdmin) ? '<span style="color:#888; font-size:0.8rem;">Solo lectura</span>' : ""}
                </td>
            `;
            productosTable.appendChild(tr);
        });

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("productosPagination", pag.pagina, pag.totalPaginas, pag.total, (nuevaPag) => {
                paginaActual = nuevaPag;
                renderizarProductos(lista);
            });
        }
    }

    function aplicarFiltros(resetPage = true) {
        if (resetPage === true) paginaActual = 1;
        const term = (searchInput?.value || "").toLowerCase().trim();
        const catId = filterCategoria?.value || "";
        const filtrados = productosData.filter(p => {
            const matchText = !term ||
                (p.nombre || "").toLowerCase().includes(term) ||
                (p.sku || "").toLowerCase().includes(term);
            const matchCat = !catId || String(p.categoria?.idcategoria || "") === catId;
            const matchStock = filterStock?.value !== "ALERTAS" || alertasStock.has(p.idproducto);
            return matchText && matchCat && matchStock;
        });
        renderizarProductos(filtrados);
    }

    const aplicarFiltrosDebounced = typeof window.debounce === "function"
        ? window.debounce(() => aplicarFiltros(true), 250)
        : () => aplicarFiltros(true);

    searchInput?.addEventListener("input", aplicarFiltrosDebounced);
    filterCategoria?.addEventListener("change", () => aplicarFiltros(true));
    filterStock?.addEventListener("change", async () => {
        if (filterStock.value === "ALERTAS" && alertasStock.size === 0) {
            try {
                const alertas = await api("/api/inventarios/alertas");
                alertasStock = new Map((alertas || []).map(a => [a.idproducto, a.nivel]));
            } catch (err) {
                mostrarAlerta(err.message || "No se pudieron cargar las alertas de stock.", "danger");
                filterStock.value = "";
                alertasStock = new Map();
            }
        }
        renderAlertasBanner();
        aplicarFiltros(true);
    });
    btnLimpiar?.addEventListener("click", () => {
        if (searchInput) searchInput.value = "";
        if (filterCategoria) filterCategoria.value = "";
        if (filterStock) filterStock.value = "";
        renderAlertasBanner();
        aplicarFiltros(true);
    });

    window.abrirModalProducto = function (id) {
        if (!productoModal) return;
        const grupoStockInicial = document.getElementById("grupoStockInicial");
        const precioInput = document.getElementById("precio");
        if (precioInput) {
            precioInput.readOnly = Boolean(id) && !puedeEditarPrecio;
            precioInput.title = Boolean(id) && !puedeEditarPrecio
                ? "Solo Administrador o Supervisor pueden modificar precios."
                : "";
        }

        if (!id) {
            document.getElementById("modalTitle").innerText = "Nuevo Producto";
            productoForm.reset();
            document.getElementById("idproducto").value = "";
            document.getElementById("estado").value = "true";
            document.getElementById("stockInicial").value = "0";
            document.getElementById("stockMinimo").value = "10";
            if (grupoStockInicial) grupoStockInicial.style.display = "block";
        } else {
            const p = productosData.find(x => x.idproducto === id);
            if (!p) return;
            document.getElementById("modalTitle").innerText = "Editar Producto";
            document.getElementById("idproducto").value = p.idproducto;
            document.getElementById("codigo").value = p.sku || "";
            document.getElementById("nombre").value = p.nombre || "";
            document.getElementById("idcategoria").value = p.categoria?.idcategoria || "";
            document.getElementById("idpresentacion").value = p.presentacion?.idpresentacion || "";
            document.getElementById("precio").value = Number(p.precio || 0).toFixed(2);
            document.getElementById("stockMinimo").value = p.stockMinimo ?? 10;
            document.getElementById("descripcion").value = p.descripcion || "";
            document.getElementById("estado").value = String(Boolean(p.estado));
            if (grupoStockInicial) grupoStockInicial.style.display = "none";
        }
        productoModal.style.display = "flex";
    };

    window.toggleEstadoProducto = async function (id, estadoActual) {
        const accion = estadoActual ? "desactivar" : "activar";
        if (!confirm(`¿Seguro que deseas ${accion} este producto?`)) return;
        try {
            await api(`/api/productos/${id}/estado?activo=${!estadoActual}`, { method: "PATCH" });
            mostrarAlerta(`Producto ${estadoActual ? "desactivado" : "activado"} correctamente.`, "success");
            await cargarTodo();
        } catch (err) {
            mostrarAlerta(err.message || "No se pudo cambiar el estado del producto.", "danger");
        }
    };

    window.abrirHistorialProducto = async function (id) {
        if (!historialProdModal) return;
        const tbody = document.querySelector("#historialProdTable tbody");
        if (tbody) tbody.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px;"><i class="fa-solid fa-spinner fa-spin"></i> Cargando...</td></tr>';
        document.getElementById("histProdFechaInicio").value = "";
        document.getElementById("histProdFechaFin").value = "";
        document.getElementById("histProdTipo").value = "";
        historialProdModal.style.display = "flex";
        try {
            const data = await api(`/api/productos/${id}/historial`);
            historialProductoActual = Array.isArray(data) ? data : [];
            renderizarHistorialProd();
        } catch (err) {
            historialProductoActual = [];
            if (tbody) tbody.innerHTML = `<tr><td colspan="5" style="text-align:center; padding:20px; color:#c62828;">${esc(err.message || "Error al cargar historial.")}</td></tr>`;
        }
    };

    function renderizarHistorialProd() {
        const tbody = document.querySelector("#historialProdTable tbody");
        if (!tbody) return;
        const fiVal = document.getElementById("histProdFechaInicio")?.value || "";
        const ffVal = document.getElementById("histProdFechaFin")?.value || "";
        const tipoVal = (document.getElementById("histProdTipo")?.value || "").toUpperCase();
        const fi = fiVal ? new Date(`${fiVal}T00:00:00`) : null;
        const ff = ffVal ? new Date(`${ffVal}T23:59:59`) : null;

        const filtrados = historialProductoActual.filter(h => {
            const tipo = String(h.tipo || "").toUpperCase();
            if (tipoVal && !(tipo === tipoVal || tipo.startsWith(tipoVal + " ("))) return false;
            if ((fi || ff) && h.fecha) {
                const f = new Date(h.fecha);
                if (!Number.isNaN(f.getTime())) {
                    if (fi && f < fi) return false;
                    if (ff && f > ff) return false;
                }
            }
            return true;
        });

        tbody.innerHTML = "";
        const btnExp = document.getElementById("btnHistProdExport");
        if (filtrados.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px;">No hay movimientos registrados para este producto.</td></tr>';
            if (btnExp) btnExp.style.display = "none";
            return;
        }
        if (btnExp) btnExp.style.display = "inline-flex";
        filtrados.forEach(h => {
            const fStr = h.fecha ? new Date(h.fecha).toLocaleString("es-PE") : "-";
            const t = String(h.tipo || "MOVIMIENTO").toUpperCase();
            const color = t === "INGRESO" ? "#2e7d32" : (t === "MERMA" ? "#c62828" : (t.startsWith("AJUSTE") ? "#e65100" : "#1565c0"));
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${esc(fStr)}</td>
                <td><strong style="color:${color};">${esc(t)}</strong></td>
                <td>${esc(h.cantidad ?? "-")}</td>
                <td>${esc(h.responsable || "-")}</td>
                <td>${esc(h.detalle || "-")}</td>
            `;
            tbody.appendChild(tr);
        });
    }

    document.getElementById("histProdFechaInicio")?.addEventListener("change", renderizarHistorialProd);
    document.getElementById("histProdFechaFin")?.addEventListener("change", renderizarHistorialProd);
    document.getElementById("histProdTipo")?.addEventListener("change", renderizarHistorialProd);
    document.getElementById("btnHistProdLimpiar")?.addEventListener("click", () => {
        document.getElementById("histProdFechaInicio").value = "";
        document.getElementById("histProdFechaFin").value = "";
        document.getElementById("histProdTipo").value = "";
        renderizarHistorialProd();
    });
    document.getElementById("btnHistProdExport")?.addEventListener("click", () => {
        if (typeof XLSX === "undefined") return;
        const ws = XLSX.utils.table_to_sheet(document.getElementById("historialProdTable"));
        const wb = XLSX.utils.book_new();
        XLSX.utils.book_append_sheet(wb, ws, "Movimientos_Producto");
        XLSX.writeFile(wb, "Historial_Producto.xlsx");
    });

    document.getElementById("btnNuevoProducto")?.addEventListener("click", () => window.abrirModalProducto());
    document.getElementById("btnCloseProdModal")?.addEventListener("click", () => { productoModal.style.display = "none"; });
    document.getElementById("btnCancelProdModal")?.addEventListener("click", () => { productoModal.style.display = "none"; });

    document.getElementById("btnCargarStock")?.addEventListener("click", () => {
        if (!stockModal) return;
        stockForm.reset();
        const nomInput = document.getElementById("stock_nombre");
        const dniInput = document.getElementById("stock_dni");
        if (nomInput) {
            nomInput.value = `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();
            nomInput.readOnly = Boolean(nomInput.value);
        }
        if (dniInput && currentUser.dni) dniInput.value = currentUser.dni;
        stockModal.style.display = "flex";
    });
    document.getElementById("btnCloseStockModal")?.addEventListener("click", () => { stockModal.style.display = "none"; });
    document.getElementById("btnCancelStockModal")?.addEventListener("click", () => { stockModal.style.display = "none"; });

    btnAjusteManual?.addEventListener("click", () => {
        if (!esAdmin) {
            mostrarAlerta("Solo el Administrador puede realizar ajustes manuales de stock.", "danger");
            return;
        }
        if (ajusteStockModal) {
            ajusteForm.reset();
            ajusteStockModal.style.display = "flex";
        }
    });
    document.getElementById("btnCloseAjusteModal")?.addEventListener("click", () => { ajusteStockModal.style.display = "none"; });
    document.getElementById("btnCancelAjusteModal")?.addEventListener("click", () => { ajusteStockModal.style.display = "none"; });

    document.getElementById("btnNuevaCategoria")?.addEventListener("click", () => {
        categoriaForm?.reset();
        categoriaModal.style.display = "flex";
    });
    document.getElementById("btnCloseCatModal")?.addEventListener("click", () => { categoriaModal.style.display = "none"; });
    document.getElementById("btnCancelCatModal")?.addEventListener("click", () => { categoriaModal.style.display = "none"; });

    document.getElementById("btnNuevaPresentacion")?.addEventListener("click", () => {
        presentacionForm?.reset();
        presentacionModal.style.display = "flex";
    });
    document.getElementById("btnClosePresModal")?.addEventListener("click", () => { presentacionModal.style.display = "none"; });
    document.getElementById("btnCancelPresModal")?.addEventListener("click", () => { presentacionModal.style.display = "none"; });
    document.getElementById("btnCloseHistorialProdModal")?.addEventListener("click", () => { historialProdModal.style.display = "none"; });

    productoForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idRaw = document.getElementById("idproducto").value;
        const id = idRaw ? parseInt(idRaw, 10) : 0;
        const sku = document.getElementById("codigo").value.trim().toUpperCase();
        if (!sku) {
            mostrarAlerta("El SKU del producto es obligatorio.", "danger");
            return;
        }
        const nombre = document.getElementById("nombre").value.trim();
        const idcategoria = parseInt(document.getElementById("idcategoria").value, 10);
        const idpresentacion = parseInt(document.getElementById("idpresentacion").value, 10);
        const precio = parseFloat(document.getElementById("precio").value);
        const stockInicial = parseInt(document.getElementById("stockInicial").value || "0", 10);
        const stockMinimo = parseInt(document.getElementById("stockMinimo").value || "10", 10);
        const estado = document.getElementById("estado").value === "true";
        const descripcion = document.getElementById("descripcion").value.trim();

        const btnSave = document.getElementById("btnSaveProducto");
        await window.withLoading(btnSave, async () => {
            try {
                const payload = {
                    idproducto: id,
                    sku,
                    nombre,
                    precio,
                    descripcion,
                    estado,
                    categoria: { idcategoria },
                    presentacion: { idpresentacion }
                };
                const url = id > 0
                    ? `/api/productos/${id}?stockMinimo=${Math.max(0, stockMinimo)}`
                    : `/api/productos?stockInicial=${Math.max(0, stockInicial)}&stockMinimo=${Math.max(0, stockMinimo)}`;
                const method = id > 0 ? "PUT" : "POST";
                await api(url, { method, body: JSON.stringify(payload) });
                productoModal.style.display = "none";
                mostrarAlerta(id > 0 ? "Producto actualizado correctamente." : "Producto registrado correctamente.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "Error al guardar producto.", "danger");
            }
        }, "Guardando...");
    });

    stockForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idproducto = parseInt(document.getElementById("stock_idproducto").value, 10);
        const cantidad = parseInt(document.getElementById("stock_cantidad").value, 10);
        const nroLote = document.getElementById("stock_nrolote").value.trim();
        const rawVenc = document.getElementById("stock_vencimiento").value;
        const fechaVencimiento = rawVenc ? rawVenc.replace(/-/g, "").slice(0, 8) : "99991231";
        const dni = document.getElementById("stock_dni").value.trim();
        const nombreResp = document.getElementById("stock_nombre").value.trim() || `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();
        const detalle = document.getElementById("stock_detalle").value.trim();

        const btnSave = document.getElementById("btnSaveStock");
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/ingresos", {
                    method: "POST",
                    body: JSON.stringify({
                        cabecera: {
                            dni_responsable: dni,
                            nombre_responsable: nombreResp,
                            detalle: detalle || `Ingreso lote ${nroLote}`
                        },
                        lotes: [{
                            producto: { idproducto },
                            nroLote,
                            cantidad,
                            fechaVencimiento
                        }]
                    })
                });
                stockModal.style.display = "none";
                mostrarAlerta(`Stock cargado (+${cantidad} u.) correctamente.`, "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "Error al registrar ingreso de stock.", "danger");
            }
        }, "Registrando...");
    });

    ajusteForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idProd = parseInt(document.getElementById("ajuste_idproducto").value, 10);
        const prod = productosData.find(x => x.idproducto === idProd);
        if (!prod || !prod.idinventario) {
            mostrarAlerta("Este producto no tiene un inventario inicial asociado.", "danger");
            return;
        }
        const tipoRaw = document.getElementById("ajuste_tipo").value;
        const tipoAjuste = tipoRaw === "SUMAR" ? "INCREMENTO" : "DECREMENTO";
        const cantidad = parseInt(document.getElementById("ajuste_cantidad").value, 10);
        const motivo = document.getElementById("ajuste_motivo").value.trim();
        if (!motivo) {
            mostrarAlerta("El motivo del ajuste es obligatorio.", "danger");
            return;
        }

        const btnSave = ajusteForm.querySelector('button[type="submit"]');
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/inventarios/ajuste", {
                    method: "POST",
                    body: JSON.stringify({
                        idInventario: prod.idinventario,
                        idUsuario: currentUser.idusuario || null,
                        tipoAjuste,
                        cantidad,
                        motivo
                    })
                });
                ajusteStockModal.style.display = "none";
                mostrarAlerta("Ajuste manual registrado en auditoría.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "No se pudo aplicar el ajuste.", "danger");
            }
        }, "Aplicando...");
    });

    categoriaForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const nombre = document.getElementById("cat_nombre").value.trim();
        const descripcion = document.getElementById("cat_descripcion").value.trim();
        const btnSave = document.getElementById("btnSaveCategoria");
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/categorias", {
                    method: "POST",
                    body: JSON.stringify({ nombre, descripcion, estado: true })
                });
                categoriaModal.style.display = "none";
                mostrarAlerta("Categoría creada correctamente.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "No se pudo crear la categoría.", "danger");
            }
        }, "Guardando...");
    });

    presentacionForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const descripcion = document.getElementById("pres_descripcion").value.trim();
        const btnSave = document.getElementById("btnSavePresentacion");
        await window.withLoading(btnSave, async () => {
            try {
                await api("/api/presentacion", {
                    method: "POST",
                    body: JSON.stringify({ descripcion, estado: true })
                });
                presentacionModal.style.display = "none";
                mostrarAlerta("Presentación creada correctamente.", "success");
                await cargarTodo();
            } catch (err) {
                mostrarAlerta(err.message || "No se pudo crear la presentación.", "danger");
            }
        }, "Guardando...");
    });

    cargarTodo();
});
