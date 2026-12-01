document.addEventListener("DOMContentLoaded", async () => {
    const form = document.getElementById("abrirCajaForm");
    const alertContainer = document.getElementById("alertContainer");
    const btnAbrir = document.getElementById("btnAbrir");

    const userAvatar = document.getElementById("userAvatar");
    const userName = document.getElementById("userName");
    const userRole = document.getElementById("userRole");

    let currentUser = null;
    try {
        currentUser = await window.apiFetch("/api/usuarios/me");
    } catch (e) {
        return;
    }

    const rolNombre = (currentUser?.rol?.nombre || "CAJERO").toUpperCase();
    const nombreCompleto = `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();

    userName.textContent = nombreCompleto || currentUser.correo;
    userRole.textContent = rolNombre;
    const partes = (userName.textContent || "US").split(" ");
    userAvatar.textContent = partes.length >= 2
        ? partes[0].charAt(0).toUpperCase() + partes[1].charAt(0).toUpperCase()
        : partes[0].substring(0, 2).toUpperCase();

    await cargarCajas();
    await verificarCajaExistente();

    async function cargarCajas() {
        const select = document.getElementById("idcaja");
        select.innerHTML = '<option value="">Seleccione una caja...</option>';
        try {
            const cajas = await window.apiFetch("/api/caja/disponibilidad");
            (cajas || []).filter(c => c.estado !== false).forEach(c => {
                const ocupada = c.ocupada === true;
                const etiqueta = ocupada
                    ? `${c.nombre} (Abierta por ${c.usuarioOcupante || "otro usuario"})`
                    : c.nombre;
                select.innerHTML += `<option value="${c.idcaja}" ${ocupada ? "disabled" : ""}>${window.escHtml(etiqueta)}</option>`;
            });
        } catch (err) {
            mostrarAlerta(err.message || "Error al cargar las cajas.", "error", false);
        }
    }

    async function verificarCajaExistente() {
        try {
            const res = await fetch(`/api/caja/movimientos/activo/${currentUser.idusuario}`, { credentials: "include" });
            if (res.ok) {
                const turno = await res.json();
                const nombreCaja = turno?.caja?.nombre || "Caja Activa";
                mostrarAlerta(
                    `Ya tienes una caja abierta (${window.escHtml(nombreCaja)}). Debes <a href="cerrar-caja.html" onclick="window.irA('caja/cerrar-caja.html'); return false;" style="color:inherit;font-weight:700;text-decoration:underline;">cerrar la caja actual</a> antes de abrir otra.`,
                    "error",
                    false
                );
                form.querySelectorAll("input, select, textarea, button").forEach(el => { el.disabled = true; });
                return true;
            }
        } catch (e) {}
        return false;
    }

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        const idcaja = parseInt(document.getElementById("idcaja").value, 10);
        const montoInicial = parseFloat(document.getElementById("montoinicial").value);

        if (!idcaja || isNaN(montoInicial) || montoInicial < 0) {
            mostrarAlerta("Complete todos los campos obligatorios con un saldo inicial válido.", "error");
            return;
        }

        try {
            let abierta = false;
            await window.withLoading(btnAbrir, async () => {
                const turno = await window.apiFetch("/api/caja/abrir", {
                    method: "POST",
                    body: { idcaja, idusuario: currentUser.idusuario, montoInicial }
                });
                const nombreCaja = turno?.caja?.nombre || "Caja";
                if (typeof window.refrescarEstadoCajaHeader === "function") {
                    await window.refrescarEstadoCajaHeader(currentUser.idusuario);
                }
                mostrarAlerta(
                    `¡Caja "${window.escHtml(nombreCaja)}" abierta exitosamente! Monto inicial: S/ ${montoInicial.toFixed(2)}. <a href="../ventas/pos.html" onclick="window.irA('ventas/pos.html'); return false;" style="color:inherit;font-weight:700;text-decoration:underline;margin-left:8px;">Ir al Punto de Venta (POS)</a>`,
                    "success",
                    false
                );
                abierta = true;
            }, "Abriendo...");
            if (abierta) {
                form.querySelectorAll("input, select, textarea, button").forEach(el => { el.disabled = true; });
                btnAbrir.innerHTML = '<i class="fa-solid fa-check"></i> Caja Abierta';
            }
        } catch (err) {
            mostrarAlerta(err.message || "Error al abrir la caja.", "error", false);
        }
    });

    function mostrarAlerta(mensaje, tipo, autoOcultar = true) {
        alertContainer.innerHTML = `
            <div class="alert-${tipo}">
                <i class="fa-solid fa-${tipo === "success" ? "circle-check" : "triangle-exclamation"}"></i>
                <span>${mensaje}</span>
            </div>
        `;
        if (autoOcultar) {
            setTimeout(() => { alertContainer.innerHTML = ""; }, 4500);
        }
    }
});
