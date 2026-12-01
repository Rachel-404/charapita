document.addEventListener("DOMContentLoaded", async () => {
    const form = document.getElementById("cerrarCajaForm");
    const alertContainer = document.getElementById("alertContainer");
    const btnCerrar = document.getElementById("btnCerrar");

    const userAvatar = document.getElementById("userAvatar");
    const userName = document.getElementById("userName");
    const userRole = document.getElementById("userRole");

    const noCajaMsg = document.getElementById("noCajaMsg");
    const cajaInfo = document.getElementById("cajaInfo");
    const resumenCierre = document.getElementById("resumenCierre");

    let currentUser = null;
    try {
        currentUser = await window.apiFetch("/api/usuarios/me");
    } catch (e) {
        return;
    }

    const nombreCompleto = `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();
    userName.textContent = nombreCompleto || currentUser.correo;
    userRole.textContent = (currentUser?.rol?.nombre || "CAJERO").toUpperCase();
    const partes = (userName.textContent || "US").split(" ");
    userAvatar.textContent = partes.length >= 2
        ? partes[0].charAt(0).toUpperCase() + partes[1].charAt(0).toUpperCase()
        : partes[0].substring(0, 2).toUpperCase();

    let resumenActivo = null;
    try {
        resumenActivo = await window.apiFetch(`/api/caja/resumen-activo/${currentUser.idusuario}`);
        mostrarInfoCaja(resumenActivo);
    } catch (e) {
        noCajaMsg.style.display = "block";
        cajaInfo.style.display = "none";
        form.style.display = "none";
        return;
    }

    function mostrarInfoCaja(res) {
        cajaInfo.style.display = "block";
        noCajaMsg.style.display = "none";
        form.style.display = "block";

        document.getElementById("infoCajaNombre").textContent = res.nombreCaja || "Caja";
        document.getElementById("infoCajero").textContent = res.nombreCajero || userName.textContent;
        document.getElementById("infoMontoInicial").textContent = `S/ ${parseFloat(res.saldoInicial || 0).toFixed(2)}`;
        document.getElementById("infoVentasEfectivo").textContent = `S/ ${parseFloat(res.ventasEfectivo || 0).toFixed(2)}`;
        document.getElementById("infoAnulaciones").textContent = `S/ ${parseFloat(res.anulacionesEgresos || 0).toFixed(2)}`;
        document.getElementById("infoApertura").textContent = res.fhApertura
            ? new Date(res.fhApertura).toLocaleString("es-PE", { day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit" })
            : "-";
        document.getElementById("infoMontoEsperado").textContent = `S/ ${parseFloat(res.montoTeorico || 0).toFixed(2)}`;

        const btnDesglose = document.getElementById("btnDesgloseDigital");
        if (btnDesglose && Array.isArray(res.digitales) && res.digitales.length > 0) {
            btnDesglose.style.display = "inline-flex";
        }
    }

    const btnDesglose = document.getElementById("btnDesgloseDigital");
    const modalDesglose = document.getElementById("modalDesglose");
    const btnCerrarModal = document.getElementById("btnCerrarModalDesglose");
    const btnAceptarDesglose = document.getElementById("btnAceptarDesglose");
    const contenidoDesglose = document.getElementById("contenidoDesglose");

    if (btnDesglose) {
        btnDesglose.addEventListener("click", () => {
            const digitales = resumenActivo?.digitales || [];
            let html = "";
            let totalDigital = 0;
            if (digitales.length === 0) {
                html = "<div style='text-align:center;color:#666;'>No hay ingresos digitales en este turno.</div>";
            } else {
                digitales.forEach(tx => {
                    const monto = parseFloat(tx.monto || 0);
                    const hora = tx.fecha ? new Date(tx.fecha).toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit" }) : "-";
                    const opBadge = tx.codigoOperacion
                        ? `<span style="font-size:0.78rem;font-weight:600;color:#1565c0;margin-left:6px;">(Op: ${window.escHtml(tx.codigoOperacion)})</span>`
                        : "";
                    html += `
                        <div style="display: flex; flex-direction: column; border-bottom: 1px dashed #ccc; padding: 8px 0; font-size: 0.9rem;">
                            <div style="display: flex; justify-content: space-between; font-weight: bold; margin-bottom: 4px;">
                                <span>${window.escHtml(tx.metodo)}${opBadge}</span>
                                <span>S/ ${monto.toFixed(2)}</span>
                            </div>
                            <div style="display: flex; justify-content: space-between; color: #666; font-size: 0.85rem;">
                                <span><i class="fa-regular fa-clock"></i> ${hora}</span>
                                <span><i class="fa-regular fa-user"></i> ${window.escHtml(tx.cliente || "Ocasional")}</span>
                            </div>
                        </div>
                    `;
                    totalDigital += monto;
                });
                html += `
                    <div style="display: flex; justify-content: space-between; padding: 12px 0; margin-top: 10px; border-top: 2px solid #4A3B32; font-size: 1.1rem; font-weight: 900;">
                        <span>TOTAL DIGITAL:</span>
                        <span>S/ ${totalDigital.toFixed(2)}</span>
                    </div>
                `;
            }
            contenidoDesglose.innerHTML = html;
            modalDesglose.style.display = "flex";
        });
    }

    const cerrarModal = () => { if (modalDesglose) modalDesglose.style.display = "none"; };
    if (btnCerrarModal) btnCerrarModal.addEventListener("click", cerrarModal);
    if (btnAceptarDesglose) btnAceptarDesglose.addEventListener("click", cerrarModal);

    const btnImprimirDesglose = document.getElementById("btnImprimirDesglose");
    if (btnImprimirDesglose) {
        btnImprimirDesglose.addEventListener("click", () => {
            const fechaImpresion = document.getElementById("fechaImpresion");
            if (fechaImpresion) fechaImpresion.textContent = "Fecha/Hora: " + new Date().toLocaleString("es-PE");
            window.print();
        });
    }

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        const montoFinal = parseFloat(document.getElementById("montofinal").value);

        if (isNaN(montoFinal) || montoFinal < 0) {
            mostrarAlerta("Ingrese un monto real contado válido.", "error");
            return;
        }

        try {
            await window.withLoading(btnCerrar, async () => {
                const cierre = await window.apiFetch("/api/caja/cerrar", {
                    method: "POST",
                    body: { idMovimiento: resumenActivo.idMovimiento, montoFinal }
                });

                if (typeof window.refrescarEstadoCajaHeader === "function") {
                    await window.refrescarEstadoCajaHeader(currentUser.idusuario);
                }

                mostrarAlerta("¡Caja cerrada exitosamente!", "success");
                form.style.display = "none";
                cajaInfo.style.display = "none";
                resumenCierre.style.display = "block";

                const diferencia = parseFloat(cierre.diferencia || 0);
                let estadoCuadre = "Cuadre exacto (S/ 0.00)";
                if (diferencia > 0.009) estadoCuadre = `Sobrante: +S/ ${diferencia.toFixed(2)}`;
                else if (diferencia < -0.009) estadoCuadre = `Faltante: -S/ ${Math.abs(diferencia).toFixed(2)}`;

                document.getElementById("resCajaNombre").textContent = cierre.nombreCaja || resumenActivo.nombreCaja;
                document.getElementById("resMontoInicial").textContent = `S/ ${parseFloat(cierre.saldoInicial || 0).toFixed(2)}`;
                document.getElementById("resMontoTeorico").textContent = `S/ ${parseFloat(cierre.montoTeorico || 0).toFixed(2)}`;
                document.getElementById("resMontoFinal").textContent = `S/ ${parseFloat(cierre.montoFinal || 0).toFixed(2)}`;

                const diffEl = document.getElementById("resDiferencia");
                diffEl.textContent = estadoCuadre;
                diffEl.classList.remove("diferencia-positiva", "diferencia-negativa");
                diffEl.classList.add(diferencia >= -0.009 ? "diferencia-positiva" : "diferencia-negativa");

                btnCerrar.innerHTML = '<i class="fa-solid fa-check"></i> Caja Cerrada';
            }, "Cerrando...");
        } catch (err) {
            mostrarAlerta(err.message || "Error al cerrar la caja.", "error");
        }
    });

    function mostrarAlerta(mensaje, tipo) {
        alertContainer.innerHTML = `
            <div class="alert-${tipo}">
                <i class="fa-solid fa-${tipo === "success" ? "circle-check" : "triangle-exclamation"}"></i>
                ${mensaje}
            </div>
        `;
        setTimeout(() => { alertContainer.innerHTML = ""; }, 4500);
    }
});
