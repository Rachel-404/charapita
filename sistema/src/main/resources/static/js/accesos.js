document.addEventListener("DOMContentLoaded", () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));

    const rolSelector = document.getElementById("rolSelector");
    const accesosForm = document.getElementById("accesosForm");
    const modulesContainer = document.getElementById("modulesContainer");
    const alertContainer = document.getElementById("alertContainer");

    let rolesData = [];

    function mostrarAlerta(mensaje, tipo = "info") {
        if (!alertContainer) return;
        alertContainer.style.display = "flex";
        alertContainer.className = `alert-container alert-${tipo}`;
        const icon = tipo === "success" ? "fa-circle-check" : (tipo === "danger" ? "fa-circle-exclamation" : "fa-circle-info");
        alertContainer.innerHTML = `<i class="fa-solid ${icon}"></i> <span>${esc(mensaje)}</span>`;
        setTimeout(() => { alertContainer.style.display = "none"; }, 4000);
    }

    async function cargarRoles() {
        try {
            const roles = await api("/api/rols");
            rolesData = Array.isArray(roles) ? roles : [];
            rolSelector.innerHTML = '<option value="">-- Seleccione un rol --</option>';
            rolesData.forEach(rol => {
                const opt = document.createElement("option");
                opt.value = rol.idrol;
                opt.textContent = `${rol.nombre} (${rol.estado ? "Activo" : "Inactivo"})`;
                rolSelector.appendChild(opt);
            });
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar los roles desde la base de datos.", "danger");
        }
    }

    rolSelector?.addEventListener("change", (e) => {
        const idRol = parseInt(e.target.value, 10);
        const rolObj = rolesData.find(r => r.idrol === idRol);
        if (!rolObj) {
            accesosForm.style.display = "none";
            return;
        }

        modulesContainer.innerHTML = `
            <div class="module-card" style="grid-column: 1 / -1;">
                <div class="module-card-header">
                    <span>Rol: ${esc(rolObj.nombre)}</span>
                </div>
                <div class="module-card-body">
                    <div class="pantalla-item">
                        <input type="checkbox" id="rolActivoChk" ${rolObj.estado ? "checked" : ""} />
                        <label for="rolActivoChk">Rol activo en el sistema</label>
                    </div>
                    <p style="margin-top:10px; color:#666; font-size:0.9rem;">
                        Los permisos por endpoint están protegidos en el servidor mediante Spring Security (<code>@PreAuthorize</code>) según el rol asignado al usuario.
                    </p>
                </div>
            </div>
        `;
        accesosForm.style.display = "block";
    });

    accesosForm?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idRol = parseInt(rolSelector.value, 10);
        const rolObj = rolesData.find(r => r.idrol === idRol);
        if (!rolObj) return;

        const estado = Boolean(document.getElementById("rolActivoChk")?.checked);
        const btnGuardar = document.getElementById("btnGuardar");
        await window.withLoading(btnGuardar, async () => {
            try {
                await api("/api/rols", {
                    method: "POST",
                    body: JSON.stringify({
                        idrol: rolObj.idrol,
                        nombre: rolObj.nombre,
                        estado
                    })
                });
                mostrarAlerta(`Estado del rol ${rolObj.nombre} actualizado correctamente.`, "success");
                await cargarRoles();
                rolSelector.value = String(idRol);
                rolSelector.dispatchEvent(new Event("change"));
            } catch (err) {
                mostrarAlerta(err.message || "Error al actualizar el rol.", "danger");
            }
        }, "Guardando...");
    });

    cargarRoles();
});
