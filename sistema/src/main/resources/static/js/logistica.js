document.addEventListener("DOMContentLoaded", async () => {
    const alertContainer = document.getElementById("alertContainer");

    let regionesGlobal = [];
    let paraderosGlobal = [];
    let clientesGlobal = [];
    let direccionesClienteGlobal = [];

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
    const puedeGestionarDirecciones = ["ADMINISTRADOR", "SUPERVISOR"].includes(rolActual);

    await cargarTodo();
    if (puedeGestionarDirecciones) {
        const secDir = document.getElementById("seccionDireccionesCliente");
        if (secDir) secDir.style.display = "block";
        await cargarClientesLogistica();
    }

    async function cargarTodo() {
        try {
            const [regs, pars] = await Promise.all([
                window.apiFetch("/api/logistica/regiones"),
                window.apiFetch("/api/logistica/paraderos")
            ]);
            regionesGlobal = regs || [];
            paraderosGlobal = pars || [];
            renderTablaRegiones(regionesGlobal);
            renderCheckboxesRegiones(regionesGlobal);
            renderSelectRegionesDireccion(regionesGlobal);
            renderTablaParaderos(paraderosGlobal);
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar logística.", "danger");
        }
    }

    function renderSelectRegionesDireccion(regiones) {
        const sel = document.getElementById("regionDireccionLog");
        if (!sel) return;
        const prev = sel.value;
        sel.innerHTML = '<option value="">Seleccione una región...</option>';
        (regiones || []).forEach(r => {
            sel.innerHTML += `<option value="${r.idregion}">${window.escHtml(r.nombre)}</option>`;
        });
        if (prev) sel.value = prev;
    }

    async function cargarClientesLogistica() {
        const sel = document.getElementById("selectClienteDir");
        if (!sel) return;
        try {
            const lista = await window.apiFetch("/api/clientes");
            clientesGlobal = Array.isArray(lista) ? lista : [];
            sel.innerHTML = '<option value="">-- Seleccione un cliente --</option>';
            clientesGlobal.forEach(c => {
                const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "Cliente";
                sel.innerHTML += `<option value="${c.idcliente}">${window.escHtml(c.nro_documento || "")} - ${window.escHtml(nom)}</option>`;
            });
            sel.addEventListener("change", () => window.cargarDireccionesCliente(sel.value));
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar clientes.", "danger");
        }
    }

    window.cargarDireccionesCliente = async (idClienteRaw) => {
        const tbody = document.querySelector("#tablaDireccionesCliente tbody");
        if (!tbody) return;
        const idCliente = parseInt(idClienteRaw, 10);
        if (!idCliente) {
            direccionesClienteGlobal = [];
            tbody.innerHTML = '<tr><td colspan="3" style="text-align:center;color:#777;">Seleccione un cliente para ver sus direcciones registradas.</td></tr>';
            return;
        }
        try {
            const lista = await window.apiFetch(`/api/logistica/direcciones/${idCliente}`);
            direccionesClienteGlobal = Array.isArray(lista) ? lista : [];
            tbody.innerHTML = "";
            if (direccionesClienteGlobal.length === 0) {
                tbody.innerHTML = '<tr><td colspan="3" style="text-align:center;color:#777;">Este cliente no tiene direcciones registradas.</td></tr>';
                return;
            }
            direccionesClienteGlobal.forEach(d => {
                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td><strong>${window.escHtml(d.region?.nombre || "-")}</strong></td>
                    <td>${window.escHtml(d.direccionDetallada || "-")}</td>
                    <td>
                        <button class="btn-action" style="color: #f7a928" onclick="editarDireccionLogistica(${d.iddireccion})" title="Editar"><i class="fa-solid fa-pen-to-square"></i></button>
                        <button class="btn-action" style="color: #dc3545" onclick="eliminarDireccionLogistica(${d.iddireccion})" title="Eliminar"><i class="fa-solid fa-trash-can"></i></button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar direcciones del cliente.", "danger");
        }
    };

    window.abrirModalDirLogistica = () => {
        const idCliente = parseInt(document.getElementById("selectClienteDir")?.value || "0", 10);
        if (!idCliente) {
            mostrarAlerta("Seleccione primero un cliente para agregar una dirección.", "danger");
            return;
        }
        document.getElementById("formDireccionLogistica")?.reset();
        document.getElementById("idDireccionLog").value = "";
        document.getElementById("tituloModalDirLog").innerText = "Nueva Dirección de Cliente";
        document.getElementById("modalDireccionLogistica").style.display = "flex";
    };

    window.editarDireccionLogistica = (id) => {
        const d = direccionesClienteGlobal.find(x => x.iddireccion === id);
        if (!d) return;
        document.getElementById("idDireccionLog").value = d.iddireccion;
        document.getElementById("regionDireccionLog").value = d.region?.idregion || "";
        document.getElementById("detalleDireccionLog").value = d.direccionDetallada || "";
        document.getElementById("tituloModalDirLog").innerText = "Editar Dirección de Cliente";
        document.getElementById("modalDireccionLogistica").style.display = "flex";
    };

    window.eliminarDireccionLogistica = async (id) => {
        if (!confirm("¿Seguro que desea eliminar esta dirección del cliente?")) return;
        try {
            await window.apiFetch(`/api/logistica/direcciones/${id}`, { method: "DELETE" });
            mostrarAlerta("Dirección eliminada correctamente.", "success");
            const idCliente = document.getElementById("selectClienteDir")?.value;
            await window.cargarDireccionesCliente(idCliente);
        } catch (err) {
            mostrarAlerta(err.message || "Error al eliminar dirección.", "danger");
        }
    };

    document.getElementById("formDireccionLogistica")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const btn = e.target.querySelector('button[type="submit"]');
        const id = document.getElementById("idDireccionLog").value ? parseInt(document.getElementById("idDireccionLog").value, 10) : null;
        const idcliente = parseInt(document.getElementById("selectClienteDir")?.value || "0", 10);
        const idregion = parseInt(document.getElementById("regionDireccionLog").value, 10);
        const direccionDetallada = document.getElementById("detalleDireccionLog").value.trim();

        if (!idcliente || !idregion || !direccionDetallada) {
            mostrarAlerta("Cliente, región y dirección detallada son obligatorios.", "danger");
            return;
        }
        try {
            await window.withLoading(btn, async () => {
                if (id) {
                    await window.apiFetch(`/api/logistica/direcciones/${id}`, {
                        method: "PUT",
                        body: { idregion, direccionDetallada }
                    });
                } else {
                    await window.apiFetch("/api/logistica/direcciones", {
                        method: "POST",
                        body: { idcliente, idregion, direccionDetallada }
                    });
                }
                mostrarAlerta("Dirección guardada correctamente.", "success");
                window.cerrarModal("modalDireccionLogistica");
                await window.cargarDireccionesCliente(idcliente);
            }, "Guardando...");
        } catch (err) {
            mostrarAlerta(err.message || "Error al guardar dirección.", "danger");
        }
    });

    function renderTablaRegiones(data) {
        const tbody = document.querySelector("#tablaRegiones tbody");
        tbody.innerHTML = "";
        if (data.length === 0) {
            tbody.innerHTML = "<tr><td colspan='2'>No hay regiones registradas.</td></tr>";
            return;
        }
        data.forEach(r => {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${window.escHtml(r.nombre)}</td>
                <td>
                    <button class="btn-action" style="color: #f7a928" onclick="editarRegion(${r.idregion})" title="Editar"><i class="fa-solid fa-pen-to-square"></i></button>
                    <button class="btn-action" style="color: #dc3545" onclick="eliminarRegion(${r.idregion})" title="Eliminar"><i class="fa-solid fa-trash-can"></i></button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    }

    window.abrirModalRegion = () => {
        document.getElementById("formRegion").reset();
        document.getElementById("idregion").value = "";
        document.getElementById("tituloModalRegion").innerText = "Nueva Región";
        document.getElementById("modalRegion").style.display = "flex";
    };

    window.editarRegion = (id) => {
        const r = regionesGlobal.find(x => x.idregion === id);
        if (!r) return;
        document.getElementById("idregion").value = r.idregion;
        document.getElementById("nombreRegion").value = r.nombre;
        document.getElementById("tituloModalRegion").innerText = "Editar Región";
        document.getElementById("modalRegion").style.display = "flex";
    };

    document.getElementById("formRegion").addEventListener("submit", async (e) => {
        e.preventDefault();
        const btn = e.target.querySelector('button[type="submit"]');
        const id = document.getElementById("idregion").value ? parseInt(document.getElementById("idregion").value, 10) : null;
        const nombre = document.getElementById("nombreRegion").value.trim();
        if (!nombre) return;

        try {
            await window.withLoading(btn, async () => {
                if (id) {
                    await window.apiFetch(`/api/logistica/regiones/${id}`, { method: "PUT", body: { nombre } });
                } else {
                    await window.apiFetch("/api/logistica/regiones", { method: "POST", body: { nombre } });
                }
                mostrarAlerta("Región guardada correctamente.", "success");
                window.cerrarModal("modalRegion");
                await cargarTodo();
            }, "Guardando...");
        } catch (err) {
            mostrarAlerta(err.message || "Error al guardar región.", "danger");
        }
    });

    window.eliminarRegion = async (id) => {
        if (!confirm("¿Seguro que desea eliminar esta región?")) return;
        try {
            await window.apiFetch(`/api/logistica/regiones/${id}`, { method: "DELETE" });
            await cargarTodo();
            mostrarAlerta("Región eliminada correctamente.", "success");
        } catch (err) {
            mostrarAlerta(err.message || "Error al eliminar región.", "danger");
        }
    };

    function renderTablaParaderos(data) {
        const tbody = document.querySelector("#tablaParaderos tbody");
        tbody.innerHTML = "";
        if (data.length === 0) {
            tbody.innerHTML = "<tr><td colspan='3'>No hay paraderos registrados.</td></tr>";
            return;
        }
        data.forEach(p => {
            const tr = document.createElement("tr");
            const regionesTxt = p.regionesCobertura ? p.regionesCobertura.map(r => r.nombre).join(", ") : "Ninguna";
            tr.innerHTML = `
                <td>
                    <strong>${window.escHtml(p.nombre)}</strong><br>
                    <small style="color: #666"><i class="fa-solid fa-phone"></i> ${window.escHtml(p.telefono || '-')} | <i class="fa-solid fa-map-pin"></i> ${window.escHtml(p.direccion || '-')}</small>
                </td>
                <td><small>${window.escHtml(regionesTxt)}</small></td>
                <td>
                    <button class="btn-action" style="color: #f7a928" onclick="editarParadero(${p.idparadero})" title="Editar"><i class="fa-solid fa-pen-to-square"></i></button>
                    <button class="btn-action" style="color: #dc3545" onclick="eliminarParadero(${p.idparadero})" title="Eliminar"><i class="fa-solid fa-trash-can"></i></button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    }

    function renderCheckboxesRegiones(regiones) {
        const container = document.getElementById("listaRegionesParadero");
        container.innerHTML = "";
        regiones.forEach(r => {
            const div = document.createElement("div");
            div.className = "region-item";
            div.innerHTML = `<label><input type="checkbox" name="chkRegiones" value="${r.idregion}"> ${window.escHtml(r.nombre)}</label>`;
            container.appendChild(div);
        });
    }

    window.abrirModalParadero = () => {
        document.getElementById("formParadero").reset();
        document.getElementById("idparadero").value = "";
        document.getElementById("tituloModalParadero").innerText = "Nuevo Paradero";
        document.querySelectorAll("input[name='chkRegiones']").forEach(cb => { cb.checked = false; });
        document.getElementById("modalParadero").style.display = "flex";
    };

    window.editarParadero = (id) => {
        const p = paraderosGlobal.find(x => x.idparadero === id);
        if (!p) return;
        document.getElementById("idparadero").value = p.idparadero;
        document.getElementById("nombreParadero").value = p.nombre || "";
        document.getElementById("telefonoParadero").value = p.telefono || "";
        document.getElementById("direccionParadero").value = p.direccion || "";
        const regIds = (p.regionesCobertura || []).map(r => r.idregion);
        document.querySelectorAll("input[name='chkRegiones']").forEach(cb => {
            cb.checked = regIds.includes(Number(cb.value));
        });
        document.getElementById("tituloModalParadero").innerText = "Editar Paradero";
        document.getElementById("modalParadero").style.display = "flex";
    };

    document.getElementById("formParadero").addEventListener("submit", async (e) => {
        e.preventDefault();
        const btn = e.target.querySelector('button[type="submit"]');
        const id = document.getElementById("idparadero").value ? parseInt(document.getElementById("idparadero").value, 10) : null;
        const idregiones = Array.from(document.querySelectorAll("input[name='chkRegiones']:checked")).map(cb => Number(cb.value));

        const datos = {
            nombre: document.getElementById("nombreParadero").value.trim(),
            telefono: document.getElementById("telefonoParadero").value.trim(),
            direccion: document.getElementById("direccionParadero").value.trim(),
            idregiones
        };

        try {
            await window.withLoading(btn, async () => {
                if (id) {
                    await window.apiFetch(`/api/logistica/paraderos/${id}`, { method: "PUT", body: datos });
                } else {
                    await window.apiFetch("/api/logistica/paraderos", { method: "POST", body: datos });
                }
                mostrarAlerta("Paradero guardado correctamente.", "success");
                window.cerrarModal("modalParadero");
                await cargarTodo();
            }, "Guardando...");
        } catch (err) {
            mostrarAlerta(err.message || "Error al guardar paradero.", "danger");
        }
    });

    window.eliminarParadero = async (id) => {
        if (!confirm("¿Seguro que desea eliminar este paradero?")) return;
        try {
            await window.apiFetch(`/api/logistica/paraderos/${id}`, { method: "DELETE" });
            await cargarTodo();
            mostrarAlerta("Paradero eliminado correctamente.", "success");
        } catch (err) {
            mostrarAlerta(err.message || "Error al eliminar paradero.", "danger");
        }
    };

    window.cerrarModal = (id) => { document.getElementById(id).style.display = "none"; };
    function mostrarAlerta(msg, tipo) {
        alertContainer.style.display = "block";
        alertContainer.className = `alert-container alert-${tipo}`;
        alertContainer.innerHTML = `<span>${window.escHtml(msg)}</span>`;
        setTimeout(() => { alertContainer.style.display = "none"; }, 3000);
    }
});
