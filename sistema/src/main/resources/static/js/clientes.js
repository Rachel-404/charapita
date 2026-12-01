document.addEventListener("DOMContentLoaded", async () => {
    const clientesTable = document.querySelector("#clientesTable tbody");
    const searchInput = document.getElementById("searchInput");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const alertContainer = document.getElementById("alertContainer");

    const clienteModal = document.getElementById("clienteModal");
    const btnNuevoCliente = document.getElementById("btnNuevoCliente");
    const btnCloseModal = document.getElementById("btnCloseModal");
    const btnCancelModal = document.getElementById("btnCancelModal");
    const clienteForm = document.getElementById("clienteForm");
    const selectTipoCliente = document.getElementById("idtipocliente");
    const inputNroDocumento = document.getElementById("nroDocumento");

    const tipoClienteModal = document.getElementById("tipoClienteModal");
    const tipoClienteForm = document.getElementById("tipoClienteForm");
    const btnCloseTipoCatModal = document.getElementById("btnCloseTipoCatModal");
    const btnCancelTipoCatModal = document.getElementById("btnCancelTipoCatModal");

    const historyModal = document.getElementById("historyModal");
    const btnCloseHistoryModal = document.getElementById("btnCloseHistoryModal");
    const historyTable = document.querySelector("#historyTable tbody");
    const btnExportarExcel = document.getElementById("btnExportarExcel");
    const historyClientName = document.getElementById("historyClientName");
    const historyClientDoc = document.getElementById("historyClientDoc");

    let tiposCliente = [];
    let clientesData = [];
    let paginaActual = 1;

    let currentUser = (window.getUsuarioActual ? window.getUsuarioActual() : null) || {};
    if (!currentUser.rol) {
        try {
            const me = await window.apiFetch("/api/usuarios/me");
            currentUser = {
                idusuario: me.idusuario,
                rol: (me?.rol?.nombre || "").trim().toUpperCase()
            };
        } catch (e) {}
    }
    const rolActual = String(currentUser.rol || "").toUpperCase();
    const puedeVerHistorialCliente = rolActual === "ADMINISTRADOR";

    const isModalMode = window.location.search.includes("modal=true");
    if (isModalMode) {
        document.querySelector(".crud-container").style.display = "none";
        clienteModal.style.display = "flex";
        clienteModal.style.background = "transparent";
        btnCloseModal.style.display = "none";
        btnCancelModal.style.display = "none";
    }

    await cargarTiposCliente();
    if (!isModalMode) {
        await buscarClientes();
    }

    async function cargarTiposCliente() {
        selectTipoCliente.innerHTML = '<option value="">Seleccione tipo...</option>';
        try {
            tiposCliente = await window.apiFetch("/api/tipoclientes");
            (tiposCliente || []).filter(t => t.estado !== false).forEach(t => {
                const opt = document.createElement("option");
                opt.value = t.idtipocliente;
                opt.textContent = t.nombre;
                selectTipoCliente.appendChild(opt);
            });
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar tipos de cliente.", "danger");
        }
    }

    async function buscarClientes() {
        const q = (searchInput.value || "").trim();
        try {
            const url = q ? `/api/clientes/buscar?q=${encodeURIComponent(q)}` : "/api/clientes";
            clientesData = await window.apiFetch(url);
            renderizarClientes(clientesData || []);
        } catch (err) {
            clientesTable.innerHTML = `<tr><td colspan="8" style="text-align:center; padding:20px; color:#c62828;">${window.escHtml(err.message)}</td></tr>`;
        }
    }

    function nombreCompletoCliente(c) {
        const full = `${c.nombre || ""} ${c.apellido || ""}`.trim();
        return full || c.razonsocial || "-";
    }

    function renderizarClientes(lista) {
        const pag = typeof window.paginarLista === "function"
            ? window.paginarLista(lista, paginaActual, 8)
            : { items: lista, pagina: 1, totalPaginas: 1, total: lista.length };
        paginaActual = pag.pagina;

        clientesTable.innerHTML = "";
        if (pag.items.length === 0) {
            clientesTable.innerHTML = `<tr><td colspan="8" style="text-align: center; padding: 20px;">No hay clientes registrados.</td></tr>`;
        } else {
            pag.items.forEach(c => {
                const activo = c.estado !== false;
                const badgeHtml = activo
                    ? `<span style="padding:4px 8px;border-radius:12px;font-size:0.8rem;font-weight:600;background:#e8f5e9;color:#2e7d32;">Activo</span>`
                    : `<span style="padding:4px 8px;border-radius:12px;font-size:0.8rem;font-weight:600;background:#ffebee;color:#c62828;">Inactivo</span>`;
                const toggleIcon = activo ? "fa-ban" : "fa-circle-check";
                const toggleColor = activo ? "#e65100" : "#2e7d32";
                const toggleTitle = activo ? "Desactivar cliente" : "Activar cliente";
                const ultimaCompraTxt = c.ultimaCompra
                    ? new Date(String(c.ultimaCompra).replace(" ", "T")).toLocaleDateString("es-PE", { day: "2-digit", month: "2-digit", year: "numeric" })
                    : "Sin compras";
                const totalConsumidoTxt = `S/ ${parseFloat(c.totalConsumido || 0).toFixed(2)}`;

                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td><strong>${window.escHtml(c.nro_documento)}</strong></td>
                    <td>${window.escHtml(nombreCompletoCliente(c))}</td>
                    <td>${window.escHtml(c.telefono || "-")}</td>
                    <td>${window.escHtml(c.correo || "-")}</td>
                    <td>${window.escHtml(ultimaCompraTxt)}</td>
                    <td class="total-consumido"><strong>${totalConsumidoTxt}</strong></td>
                    <td>${badgeHtml}</td>
                    <td style="text-align: center; white-space: nowrap;">
                        ${puedeVerHistorialCliente ? `<button class="btn-icon btn-history" onclick="verHistorialCliente(${c.idcliente})" title="Ver Historial"><i class="fa-solid fa-clock-rotate-left"></i></button>` : ""}
                        <button class="btn-icon" onclick="editarCliente(${c.idcliente})" title="Editar datos básicos"><i class="fa-solid fa-pen-to-square"></i></button>
                        <button class="btn-icon" onclick="toggleEstadoCliente(${c.idcliente})" title="${toggleTitle}" style="color:${toggleColor};"><i class="fa-solid ${toggleIcon}"></i></button>
                    </td>
                `;
                clientesTable.appendChild(tr);
            });
        }

        if (typeof window.renderPaginacion === "function") {
            window.renderPaginacion("clientesPagination", pag.pagina, pag.totalPaginas, pag.total, (nuevaPag) => {
                paginaActual = nuevaPag;
                renderizarClientes(lista);
            });
        }
    }

    function validarRucSunat(ruc) {
        if (!/^(10|15|17|20)\d{9}$/.test(ruc)) return false;
        const factores = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];
        let suma = 0;
        for (let i = 0; i < 10; i++) suma += Number(ruc[i]) * factores[i];
        const comp = 11 - (suma % 11);
        const dig = comp === 10 ? 0 : (comp === 11 ? 1 : comp);
        return dig === Number(ruc[10]);
    }

    function abrirModalCliente(cliente = null) {
        clienteForm.reset();
        document.getElementById("idcliente").value = "";

        if (cliente) {
            document.getElementById("modalTitle").innerHTML = '<i class="fa-solid fa-user-pen" style="color: #c62828;"></i> Editar Cliente (Datos Básicos)';
            document.getElementById("idcliente").value = cliente.idcliente;
            selectTipoCliente.value = cliente.tipocliente?.idtipocliente || "";
            inputNroDocumento.value = cliente.nro_documento || "";
            document.getElementById("nombre").value = cliente.nombre || cliente.razonsocial || "";
            document.getElementById("apellido").value = cliente.apellido || "";
            document.getElementById("telefono").value = cliente.telefono || "";
            document.getElementById("correo").value = cliente.correo || "";

            selectTipoCliente.disabled = true;
            inputNroDocumento.readOnly = true;
            inputNroDocumento.classList.add("disabled-input");
        } else {
            document.getElementById("modalTitle").innerHTML = '<i class="fa-solid fa-user-plus" style="color: #c62828;"></i> Registrar Cliente';
            selectTipoCliente.disabled = false;
            inputNroDocumento.readOnly = false;
            inputNroDocumento.classList.remove("disabled-input");
        }
        clienteModal.style.display = "flex";
    }

    function cerrarModalCliente() {
        clienteModal.style.display = "none";
    }

    async function guardarCliente() {
        const submitBtn = clienteForm.querySelector('button[type="submit"]');
        const id = document.getElementById("idcliente").value ? parseInt(document.getElementById("idcliente").value, 10) : null;
        const nombre = document.getElementById("nombre").value.trim();
        const apellido = document.getElementById("apellido").value.trim();
        const telefono = document.getElementById("telefono").value.trim();
        const correo = document.getElementById("correo").value.trim();

        if (!nombre) {
            throw new Error("El nombre o razón social es obligatorio.");
        }
        if (telefono && !/^\+?\d{7,15}$/.test(telefono.replace(/[\s-]+/g, ""))) {
            throw new Error("El teléfono debe contener entre 7 y 15 dígitos.");
        }
        if (correo && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) {
            throw new Error("Ingrese un correo electrónico válido.");
        }
        const razonsocial = `${nombre} ${apellido}`.trim();

        await window.withLoading(submitBtn, async () => {
            if (id) {
                await window.apiFetch(`/api/clientes/${id}`, {
                    method: "PUT",
                    body: { nombre, apellido, razonsocial, telefono, correo }
                });
                mostrarAlerta("Datos básicos del cliente actualizados.", "success");
            } else {
                const doc = inputNroDocumento.value.trim();
                const idTipo = parseInt(selectTipoCliente.value, 10);
                if (!idTipo) throw new Error("Seleccione un tipo de cliente.");
                const tipoTxt = (selectTipoCliente.options[selectTipoCliente.selectedIndex]?.text || "").toUpperCase();
                if (tipoTxt.includes("JURID") || tipoTxt.includes("EMPRESA") || tipoTxt.includes("RUC")) {
                    if (!validarRucSunat(doc)) throw new Error("Para persona jurídica/empresa ingrese un RUC SUNAT válido (11 dígitos).");
                } else if (doc.length === 11) {
                    if (!validarRucSunat(doc)) throw new Error("El RUC ingresado no supera la validación SUNAT.");
                } else if (!/^\d{8}$/.test(doc) || doc === "00000000") {
                    throw new Error("Ingrese un DNI válido (8 dígitos) o un RUC válido (11 dígitos).");
                }

                const nuevo = await window.apiFetch("/api/clientes", {
                    method: "POST",
                    body: {
                        nro_documento: doc,
                        nombre,
                        apellido,
                        razonsocial,
                        telefono,
                        correo,
                        estado: true,
                        tipocliente: { idtipocliente: idTipo }
                    }
                });
                if (isModalMode && window.parent) {
                    window.parent.postMessage({ type: "clienteCreado", cliente: nuevo }, "*");
                }
                mostrarAlerta("Cliente registrado correctamente.", "success");
            }

            if (!isModalMode) {
                cerrarModalCliente();
                paginaActual = 1;
                await buscarClientes();
            }
        }, "Guardando...");
    }

    window.editarCliente = (id) => {
        const c = clientesData.find(x => x.idcliente === id);
        if (c) abrirModalCliente(c);
    };

    window.toggleEstadoCliente = async (id) => {
        const c = clientesData.find(x => x.idcliente === id);
        if (!c) return;
        const nuevoEstado = !(c.estado !== false);
        try {
            await window.apiFetch(`/api/clientes/${id}/estado?activo=${nuevoEstado}`, { method: "PATCH" });
            await buscarClientes();
            mostrarAlerta(`Cliente "${nombreCompletoCliente(c)}" marcado como ${nuevoEstado ? "Activo" : "Inactivo"}.`, "success");
        } catch (err) {
            mostrarAlerta(err.message || "Error al cambiar estado.", "danger");
        }
    };

    window.verHistorialCliente = async (id) => {
        const c = clientesData.find(x => x.idcliente === id);
        if (!c) return;
        historyClientName.textContent = nombreCompletoCliente(c);
        historyClientDoc.textContent = `DNI/RUC: ${c.nro_documento}`;
        historyTable.innerHTML = `<tr><td colspan="7" style="text-align: center; padding: 20px;">Cargando historial...</td></tr>`;
        historyModal.style.display = "flex";
        try {
            const hist = await window.apiFetch(`/api/clientes/${id}/historial`);
            historyTable.innerHTML = "";
            if (!hist || hist.length === 0) {
                historyTable.innerHTML = `<tr><td colspan="7" style="text-align: center; padding: 20px;">Sin compras registradas.</td></tr>`;
            } else {
                hist.forEach(h => {
                    const esCompletada = (h.estado || "Completada") === "Completada";
                    const estadoBadge = esCompletada
                        ? `<span style="padding:3px 8px;border-radius:10px;font-size:0.78rem;font-weight:600;background:#e8f5e9;color:#2e7d32;">Completada</span>`
                        : `<span style="padding:3px 8px;border-radius:10px;font-size:0.78rem;font-weight:600;background:#ffebee;color:#c62828;">${window.escHtml(h.estado)}</span>`;
                    const tr = document.createElement("tr");
                    tr.innerHTML = `
                        <td>${window.escHtml(h.fecha || "-")}</td>
                        <td>${window.escHtml(h.comprobante)}</td>
                        <td>${window.escHtml(h.tipoDoc)}</td>
                        <td>S/ ${parseFloat(h.total || 0).toFixed(2)}</td>
                        <td>${window.escHtml(h.metodoPago)}</td>
                        <td>${window.escHtml(h.vendedor)}</td>
                        <td>${estadoBadge}</td>
                    `;
                    historyTable.appendChild(tr);
                });
            }
        } catch (err) {
            historyTable.innerHTML = `<tr><td colspan="7" style="text-align: center; padding: 20px; color:#c62828;">${window.escHtml(err.message)}</td></tr>`;
        }
    };

    btnNuevoCliente.addEventListener("click", () => abrirModalCliente());
    btnCloseModal.addEventListener("click", cerrarModalCliente);
    btnCancelModal.addEventListener("click", cerrarModalCliente);

    const btnNuevoTipoCliente = document.getElementById("btnNuevoTipoCliente");
    if (btnNuevoTipoCliente) {
        btnNuevoTipoCliente.addEventListener("click", () => {
            tipoClienteForm.reset();
            tipoClienteModal.style.display = "flex";
        });
    }
    if (btnCloseTipoCatModal) btnCloseTipoCatModal.addEventListener("click", () => { tipoClienteModal.style.display = "none"; });
    if (btnCancelTipoCatModal) btnCancelTipoCatModal.addEventListener("click", () => { tipoClienteModal.style.display = "none"; });

    if (tipoClienteForm) {
        tipoClienteForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            const nombre = document.getElementById("tipo_cat_nombre").value.trim();
            if (!nombre) return;
            const btnSave = tipoClienteForm.querySelector('button[type="submit"]');
            try {
                await window.withLoading(btnSave, async () => {
                    const nuevo = await window.apiFetch("/api/tipoclientes", {
                        method: "POST",
                        body: { nombre }
                    });
                    await cargarTiposCliente();
                    selectTipoCliente.value = String(nuevo.idtipocliente);
                    tipoClienteModal.style.display = "none";
                    mostrarAlerta("Tipo de cliente agregado.", "success");
                }, "Guardando...");
            } catch (err) {
                mostrarAlerta(err.message || "Error al crear tipo de cliente.", "danger");
            }
        });
    }

    btnCloseHistoryModal.addEventListener("click", () => { historyModal.style.display = "none"; });
    if (btnExportarExcel) {
        btnExportarExcel.addEventListener("click", () => {
            const wb = XLSX.utils.table_to_book(document.getElementById("historyTable"), { sheet: "Historial" });
            XLSX.writeFile(wb, "Historial_Cliente.xlsx");
        });
    }

    window.addEventListener("click", (e) => {
        if (e.target === clienteModal && !isModalMode) cerrarModalCliente();
        if (e.target === historyModal) historyModal.style.display = "none";
        if (e.target === tipoClienteModal) tipoClienteModal.style.display = "none";
    });

    clienteForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            await guardarCliente();
        } catch (err) {
            mostrarAlerta(err.message || "Error al guardar cliente.", "danger");
        }
    });

    const filtrarDebounced = typeof window.debounce === "function"
        ? window.debounce(() => { paginaActual = 1; buscarClientes(); }, 300)
        : () => { paginaActual = 1; buscarClientes(); };

    searchInput.addEventListener("input", filtrarDebounced);
    btnLimpiar.addEventListener("click", () => {
        searchInput.value = "";
        paginaActual = 1;
        buscarClientes();
    });

    function mostrarAlerta(mensaje, tipo) {
        const target = (isModalMode && document.getElementById("modalAlertContainer"))
            ? document.getElementById("modalAlertContainer")
            : alertContainer;
        if (!target) return;
        target.innerHTML = `
            <div class="alert-${tipo === "success" ? "success" : "danger"}" style="padding:12px 16px; border-radius:6px; background:${tipo === "success" ? "#e8f5e9" : "#ffebee"}; color:${tipo === "success" ? "#2e7d32" : "#c62828"};">
                ${window.escHtml(mensaje)}
            </div>
        `;
        setTimeout(() => { target.innerHTML = ""; }, 3500);
    }
});
