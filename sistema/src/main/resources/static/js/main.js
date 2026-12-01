document.addEventListener("DOMContentLoaded", () => {
    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ""));
    const alertContainer = document.getElementById("alertContainer");

    function mostrarAlerta(mensaje, tipo = "success") {
        if (!alertContainer) return;
        alertContainer.style.display = "flex";
        alertContainer.className = `alert-container alert-${tipo}`;
        alertContainer.innerHTML = `
            <i class="fa-solid ${tipo === "success" ? "fa-circle-check" : "fa-circle-exclamation"}"></i>
            <span>${esc(mensaje)}</span>
        `;
        setTimeout(() => { alertContainer.style.display = "none"; }, 4000);
    }

    // ==========================================
    // 1. MÓDULO SEGURIDAD: CONFIGURACIÓN DE PERFIL
    // ==========================================
    const userSelector = document.getElementById("userSelector");
    const profileForm = document.getElementById("profileForm");

    if (userSelector && profileForm) {
        let rolesData = [];
        let usuariosData = [];

        async function cargarUsuariosYRoles() {
            try {
                const [roles, usuarios] = await Promise.all([
                    api("/api/rols"),
                    api("/api/usuarios")
                ]);
                rolesData = Array.isArray(roles) ? roles : [];
                usuariosData = Array.isArray(usuarios) ? usuarios : [];

                const selectRol = document.getElementById("rol");
                const newRol = document.getElementById("new_rol");
                if (selectRol) {
                    selectRol.innerHTML = "";
                    rolesData.forEach(r => {
                        selectRol.innerHTML += `<option value="${r.idrol}">${esc(r.nombre)}</option>`;
                    });
                }
                if (newRol && selectRol) {
                    newRol.innerHTML = selectRol.innerHTML;
                }
                poblarUsuarios();
            } catch (err) {
                mostrarAlerta(err.message || "Error al cargar usuarios o roles.", "danger");
            }
        }

        function poblarUsuarios() {
            const prev = userSelector.value;
            userSelector.innerHTML = '<option value="">-- Seleccione un usuario --</option>';
            usuariosData.forEach(u => {
                const rolNom = u.rol?.nombre || "SIN ROL";
                userSelector.innerHTML += `<option value="${u.idusuario}">${esc(u.nombre)} ${esc(u.apellido)} (${esc(rolNom)})</option>`;
            });
            if (prev) userSelector.value = prev;
        }

        userSelector.addEventListener("change", (e) => {
            const id = parseInt(e.target.value, 10);
            const u = usuariosData.find(x => x.idusuario === id);
            if (!u) {
                profileForm.reset();
                document.getElementById("dni").value = "";
                return;
            }
            document.getElementById("dni").value = u.dni || "";
            document.getElementById("nombre").value = u.nombre || "";
            document.getElementById("apellido").value = u.apellido || "";
            document.getElementById("correo").value = u.correo || "";
            document.getElementById("direccion").value = u.direccion || "";
            document.getElementById("rol").value = u.rol?.idrol || "";
            document.getElementById("estado").value = String(u.estado ?? 1);
            const passInput = document.getElementById("contrasena");
            if (passInput) passInput.value = "";
        });

        profileForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            const id = parseInt(userSelector.value, 10);
            if (!id) {
                mostrarAlerta("Debe seleccionar un usuario para modificar.", "danger");
                return;
            }

            const payload = {
                nombre: document.getElementById("nombre").value.trim(),
                apellido: document.getElementById("apellido").value.trim(),
                correo: document.getElementById("correo").value.trim(),
                direccion: document.getElementById("direccion").value.trim(),
                rol: { idrol: parseInt(document.getElementById("rol").value, 10) },
                estado: parseInt(document.getElementById("estado").value, 10)
            };
            const nuevaPass = document.getElementById("contrasena")?.value || "";
            if (nuevaPass.trim()) {
                payload.contrasena = nuevaPass;
            }

            const btnGuardar = document.getElementById("btnGuardar");
            await window.withLoading(btnGuardar, async () => {
                try {
                    await api(`/api/usuarios/${id}`, {
                        method: "PUT",
                        body: JSON.stringify(payload)
                    });
                    mostrarAlerta("Perfil actualizado correctamente en MySQL.", "success");
                    await cargarUsuariosYRoles();
                    userSelector.value = String(id);
                } catch (err) {
                    mostrarAlerta(err.message || "Error al actualizar perfil.", "danger");
                }
            }, "Guardando...");
        });

        const btnNuevoUsuario = document.getElementById("btnNuevoUsuario");
        const createUserForm = document.getElementById("createUserForm");
        const btnCancelarNuevo = document.getElementById("btnCancelarNuevo");

        if (btnNuevoUsuario && createUserForm) {
            btnNuevoUsuario.addEventListener("click", () => {
                const firstGroup = document.querySelector(".user-selector-group:first-of-type");
                const mainGroup = document.getElementById("mainUserSelectorGroup");
                if (firstGroup) firstGroup.style.display = "none";
                if (mainGroup) mainGroup.style.display = "none";
                profileForm.style.display = "none";
                createUserForm.style.display = "block";
                createUserForm.reset();
                const newRol = document.getElementById("new_rol");
                const rolSel = document.getElementById("rol");
                if (newRol && rolSel) newRol.innerHTML = rolSel.innerHTML;
            });

            btnCancelarNuevo?.addEventListener("click", () => {
                createUserForm.style.display = "none";
                const firstGroup = document.querySelector(".user-selector-group:first-of-type");
                const mainGroup = document.getElementById("mainUserSelectorGroup");
                if (firstGroup) firstGroup.style.display = "flex";
                if (mainGroup) mainGroup.style.display = "block";
                profileForm.style.display = "block";
            });

            createUserForm.addEventListener("submit", async (e) => {
                e.preventDefault();
                const idrol = parseInt(document.getElementById("new_rol").value, 10);
                const payload = {
                    dni: document.getElementById("new_dni").value.trim(),
                    nombre: document.getElementById("new_nombre").value.trim(),
                    apellido: document.getElementById("new_apellido").value.trim(),
                    correo: document.getElementById("new_correo").value.trim(),
                    direccion: document.getElementById("new_direccion").value.trim(),
                    contrasena: document.getElementById("new_contrasena").value,
                    rol: { idrol },
                    estado: 1
                };
                const btnGuardarNuevo = document.getElementById("btnGuardarNuevo");
                await window.withLoading(btnGuardarNuevo, async () => {
                    try {
                        await api("/api/usuarios", {
                            method: "POST",
                            body: JSON.stringify(payload)
                        });
                        createUserForm.style.display = "none";
                        const firstGroup = document.querySelector(".user-selector-group:first-of-type");
                        const mainGroup = document.getElementById("mainUserSelectorGroup");
                        if (firstGroup) firstGroup.style.display = "flex";
                        if (mainGroup) mainGroup.style.display = "block";
                        profileForm.style.display = "block";
                        mostrarAlerta("Usuario registrado correctamente con contraseña cifrada.", "success");
                        await cargarUsuariosYRoles();
                    } catch (err) {
                        mostrarAlerta(err.message || "Error al registrar usuario.", "danger");
                    }
                }, "Registrando...");
            });
        }

        cargarUsuariosYRoles();
    }
});
