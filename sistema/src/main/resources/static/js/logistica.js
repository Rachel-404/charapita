document.addEventListener("DOMContentLoaded", async () => {
    const alertContainer = document.getElementById("alertContainer");

    let regionesGlobal = [];
    let paraderosGlobal = [];

    await cargarTodo();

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
            renderTablaParaderos(paraderosGlobal);
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar logística.", "danger");
        }
    }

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
