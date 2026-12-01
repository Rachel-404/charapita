document.addEventListener("DOMContentLoaded", async () => {
    const cols = {
        PENDIENTE: document.getElementById("col-pendiente"),
        EN_PREPARACION: document.getElementById("col-preparacion"),
        LISTO: document.getElementById("col-listo"),
        ENTREGADO: document.getElementById("col-entregado"),
        CANCELADO: document.getElementById("col-cancelado")
    };
    const counts = {
        PENDIENTE: document.getElementById("count-pendiente"),
        EN_PREPARACION: document.getElementById("count-preparacion"),
        LISTO: document.getElementById("count-listo"),
        ENTREGADO: document.getElementById("count-entregado"),
        CANCELADO: document.getElementById("count-cancelado")
    };

    let catalogoProductosPedido = [];
    let todosPedidos = [];
    let pedidoEditando = null;
    let detallesOriginales = "";
    const claveDetalles = (lista) => JSON.stringify((lista || []).map(d => [d.producto?.idproducto, d.cantidad]).sort());

    await cargarCatalogoProductos();

    async function cargarCatalogoProductos() {
        try {
            const lista = await window.apiFetch("/api/productos");
            catalogoProductosPedido = (lista || []).filter(p => p.estado !== false);
            const addSelect = document.getElementById("addPedidoProdSelect");
            if (addSelect) {
                addSelect.innerHTML = '<option value="">-- Seleccione producto para agregar --</option>';
                catalogoProductosPedido.forEach(pr => {
                    addSelect.innerHTML += `<option value="${pr.idproducto}">${window.escHtml(pr.nombre)} (S/ ${parseFloat(pr.precio || 0).toFixed(2)})</option>`;
                });
            }
        } catch (e) {}
    }

    const btnAgregarProdPedido = document.getElementById("btnAgregarProdPedido");
    if (btnAgregarProdPedido) {
        btnAgregarProdPedido.addEventListener("click", () => {
            if (!pedidoEditando || pedidoEditando.estado !== "PENDIENTE") return;
            const addSelect = document.getElementById("addPedidoProdSelect");
            const idProd = parseInt(addSelect.value, 10);
            if (!idProd) return;
            const prod = catalogoProductosPedido.find(x => x.idproducto === idProd);
            if (!prod) return;

            const precio = parseFloat(prod.precio || 0);
            const det = pedidoEditando.detalles.find(d => d.producto?.idproducto === idProd);
            if (det) {
                det.cantidad += 1;
                det.importe = +(det.cantidad * parseFloat(det.precioU || precio)).toFixed(2);
            } else {
                pedidoEditando.detalles.push({
                    producto: { idproducto: prod.idproducto, nombre: prod.nombre },
                    cantidad: 1,
                    precioU: precio,
                    importe: precio
                });
            }
            recalcularPedidoEditando();
            renderTablaDetallesPedido();
        });
    }

    window.cargarPedidos = async () => {
        try {
            todosPedidos = await window.apiFetch("/api/pedidos");
            const filter = document.getElementById("filterEstado").value;
            const lista = filter
                ? (todosPedidos || []).filter(p => p.estado === filter)
                : (todosPedidos || []);
            renderKanban(lista);
        } catch (err) {
            alert(err.message || "Error al cargar los pedidos.");
        }
    };

    function renderKanban(pedidos) {
        Object.values(cols).forEach(c => { if (c) c.innerHTML = ""; });
        Object.keys(counts).forEach(k => { if (counts[k]) counts[k].textContent = "0"; });

        pedidos.forEach(p => {
            const card = document.createElement("div");
            const isDelivery = (p.tipoEntrega || "RECOJO") === "DELIVERY";
            card.className = `pedido-card ${isDelivery ? "delivery" : "recojo"}`;
            card.onclick = () => abrirDetalle(p.idpedido);

            const tipoClass = isDelivery ? "tipo-delivery" : "tipo-recojo";
            const total = parseFloat(p.total || 0);
            const cliente = p.cliente
                ? (`${p.cliente.nombre || ""} ${p.cliente.apellido || ""}`.trim() || p.cliente.razonsocial || "Cliente")
                : "Ocasional";

            card.innerHTML = `
                <div class="pedido-header">
                    <span class="pedido-id">#${p.idpedido}</span>
                    <span class="pedido-tipo ${tipoClass}">${window.escHtml(p.tipoEntrega || "RECOJO")}</span>
                </div>
                <div class="pedido-cliente"><i class="fa-solid fa-user"></i> ${window.escHtml(cliente)}</div>
                <div class="pedido-info">
                    <span>S/ ${total.toFixed(2)}</span>
                    <span><i class="fa-regular fa-clock"></i> ${p.fecha ? new Date(p.fecha).toLocaleDateString("es-PE") : "-"}</span>
                </div>
            `;

            const colKey = p.estado;
            if (cols[colKey]) {
                cols[colKey].appendChild(card);
                counts[colKey].textContent = String(parseInt(counts[colKey].textContent, 10) + 1);
            }
        });
    }

    function recalcularPedidoEditando() {
        if (!pedidoEditando) return;
        const bruto = pedidoEditando.detalles.reduce((acc, d) => acc + parseFloat(d.importe || 0), 0);
        const desc = parseFloat(pedidoEditando.descuento || 0);
        pedidoEditando.total = +Math.max(0, bruto - desc).toFixed(2);
        document.getElementById("detTotal").textContent = `S/ ${pedidoEditando.total.toFixed(2)}`;
    }

    function renderTablaDetallesPedido() {
        const tb = document.getElementById("detTablaProductos");
        const editable = pedidoEditando && pedidoEditando.estado === "PENDIENTE";
        document.getElementById("editProductosBar").style.display = editable ? "flex" : "none";
        document.getElementById("thAccionProdPedido").style.display = editable ? "table-cell" : "none";

        tb.innerHTML = "";
        (pedidoEditando?.detalles || []).forEach((d, idx) => {
            const cantCell = editable
                ? `<div style="display:flex;align-items:center;gap:6px;">
                        <button type="button" class="btn" style="padding:2px 8px;background:#eee;" onclick="ajustarCantDetalle(${idx}, -1)">-</button>
                        <strong>${d.cantidad}</strong>
                        <button type="button" class="btn" style="padding:2px 8px;background:#eee;" onclick="ajustarCantDetalle(${idx}, 1)">+</button>
                   </div>`
                : `${d.cantidad}`;
            const delCell = editable
                ? `<td><button type="button" class="btn btn-danger" style="padding:3px 8px;" onclick="eliminarDetallePedido(${idx})"><i class="fa-solid fa-trash"></i></button></td>`
                : "";

            tb.innerHTML += `<tr>
                <td>${cantCell}</td>
                <td>${window.escHtml(d.producto?.nombre || "-")}</td>
                <td>S/ ${parseFloat(d.precioU || 0).toFixed(2)}</td>
                <td>S/ ${parseFloat(d.importe || 0).toFixed(2)}</td>
                ${delCell}
            </tr>`;
        });
    }

    window.ajustarCantDetalle = (idx, delta) => {
        if (!pedidoEditando || pedidoEditando.estado !== "PENDIENTE") return;
        const item = pedidoEditando.detalles[idx];
        if (!item) return;
        const nueva = item.cantidad + delta;
        if (nueva <= 0) {
            if (pedidoEditando.detalles.length <= 1) {
                alert("El pedido debe mantener al menos un producto.");
                return;
            }
            pedidoEditando.detalles.splice(idx, 1);
        } else {
            item.cantidad = nueva;
            item.importe = +(item.cantidad * parseFloat(item.precioU || 0)).toFixed(2);
        }
        recalcularPedidoEditando();
        renderTablaDetallesPedido();
    };

    window.eliminarDetallePedido = (idx) => {
        if (!pedidoEditando || pedidoEditando.estado !== "PENDIENTE") return;
        if (pedidoEditando.detalles.length <= 1) {
            alert("El pedido debe mantener al menos un producto.");
            return;
        }
        pedidoEditando.detalles.splice(idx, 1);
        recalcularPedidoEditando();
        renderTablaDetallesPedido();
    };

    window.abrirDetalle = (id) => {
        const p = todosPedidos.find(x => x.idpedido === id);
        if (!p) return;
        pedidoEditando = JSON.parse(JSON.stringify(p));
        detallesOriginales = claveDetalles(p.detalles);

        document.getElementById("detIdPedido").textContent = p.idpedido;
        document.getElementById("currentPedidoId").value = p.idpedido;
        document.getElementById("currentEstado").value = p.estado;

        const cliNombre = p.cliente
            ? (`${p.cliente.nombre || ""} ${p.cliente.apellido || ""}`.trim() || p.cliente.razonsocial)
            : "Ocasional";
        document.getElementById("detCliente").textContent = cliNombre;
        document.getElementById("detFecha").textContent = p.fecha ? new Date(p.fecha).toLocaleString("es-PE") : "";
        document.getElementById("detTotal").textContent = `S/ ${parseFloat(p.total || 0).toFixed(2)}`;
        document.getElementById("detDescuento").textContent = `S/ ${parseFloat(p.descuento || 0).toFixed(2)}`;
        document.getElementById("detObservacion").textContent = p.observacion || "-";
        const boxMotivo = document.getElementById("detMotivoCancelBox");
        if (p.estado === "CANCELADO" && p.motivoCancelacion) {
            document.getElementById("detMotivoCancel").textContent = p.motivoCancelacion;
            boxMotivo.style.display = "block";
        } else {
            boxMotivo.style.display = "none";
        }

        const badge = document.getElementById("detEstadoBadge");
        badge.textContent = p.estado.replace("_", " ");
        badge.style.background = getBadgeColor(p.estado);

        const badgePago = document.getElementById("detEstadoPagoBadge");
        badgePago.textContent = p.estadoPago || "PENDIENTE";
        badgePago.style.background = p.estadoPago === "PAGADO" ? "#28a745" : "#fbc02d";
        document.getElementById("updEstadoPago").value = p.estadoPago || "PENDIENTE";

        document.getElementById("detTipo").textContent = p.tipoEntrega || "RECOJO";
        if (p.tipoEntrega === "DELIVERY") {
            document.getElementById("detDeliveryInfo").style.display = "block";
            document.getElementById("detParadero").textContent = p.nombreParadero || "No especificado";
            document.getElementById("detDireccion").textContent = p.direccionDetallada || "No especificada";
            document.getElementById("detRegion").textContent = p.nombreRegion || "No especificada";
        } else {
            document.getElementById("detDeliveryInfo").style.display = "none";
        }

        renderTablaDetallesPedido();

        document.getElementById("updTracking").value = p.trackingCode || "";
        document.getElementById("detTrackingView").textContent = p.trackingCode || "-";

        const finalizado = ["ENTREGADO", "CANCELADO"].includes(p.estado);
        document.getElementById("btnGuardarCambiosPedido").style.display = finalizado ? "none" : "inline-block";
        document.getElementById("btnCancelarPedido").style.display = ["PENDIENTE", "EN_PREPARACION", "LISTO"].includes(p.estado) ? "inline-block" : "none";
        document.getElementById("btnMarcarPreparacion").style.display = p.estado === "PENDIENTE" ? "inline-block" : "none";
        document.getElementById("btnMarcarListo").style.display = ["PENDIENTE", "EN_PREPARACION"].includes(p.estado) ? "inline-block" : "none";
        document.getElementById("btnMarcarEntregado").style.display = !finalizado ? "inline-block" : "none";
        document.getElementById("updateControls").style.display = finalizado ? "none" : "block";

        document.getElementById("modalDetalle").style.display = "flex";
    };

    window.cerrarModal = () => {
        document.getElementById("modalDetalle").style.display = "none";
        pedidoEditando = null;
    };

    window.abrirModalCancelacion = () => {
        const id = document.getElementById("currentPedidoId").value;
        document.getElementById("cancelIdPedido").textContent = id;
        document.getElementById("motivoCancelacionPedido").value = "";
        document.getElementById("errorMotivoCancelacion").style.display = "none";
        document.getElementById("modalCancelacion").style.display = "flex";
    };

    window.cerrarModalCancelacion = () => {
        document.getElementById("modalCancelacion").style.display = "none";
    };

    window.confirmarCancelacionPedido = async () => {
        const motivo = document.getElementById("motivoCancelacionPedido").value.trim();
        if (motivo.length < 5) {
            document.getElementById("errorMotivoCancelacion").style.display = "block";
            return;
        }
        window.cerrarModalCancelacion();
        await window.cambiarEstado("CANCELADO", motivo);
    };

    window.cambiarEstado = async (nuevoEstado, motivo) => {
        const id = parseInt(document.getElementById("currentPedidoId").value, 10);
        const estadoActual = document.getElementById("currentEstado").value;
        if (["ENTREGADO", "CANCELADO"].includes(estadoActual)) {
            alert("No se puede editar un pedido Entregado o Cancelado.");
            return;
        }

        try {
            if (estadoActual === "PENDIENTE" && nuevoEstado !== "CANCELADO" && pedidoEditando && pedidoEditando.detalles
                && claveDetalles(pedidoEditando.detalles) !== detallesOriginales) {
                await window.apiFetch(`/api/pedidos/${id}/productos`, {
                    method: "PUT",
                    body: pedidoEditando.detalles.map(d => ({
                        producto: { idproducto: d.producto.idproducto },
                        cantidad: d.cantidad
                    }))
                });
            }

            const estadoPago = document.getElementById("updEstadoPago").value;
            const trackingCode = document.getElementById("updTracking").value.trim();

            const params = new URLSearchParams();
            if (nuevoEstado) params.set("estado", nuevoEstado);
            if (estadoPago) params.set("estadoPago", estadoPago);
            params.set("trackingCode", trackingCode);
            if (nuevoEstado === "CANCELADO" && motivo) params.set("motivo", motivo);

            await window.apiFetch(`/api/pedidos/${id}/estado?${params.toString()}`, {
                method: "PATCH"
            });

            window.cerrarModal();
            await window.cargarPedidos();
            if (nuevoEstado) window.switchTab(nuevoEstado);
        } catch (err) {
            alert(err.message || "Error al actualizar el pedido.");
        }
    };

    function getBadgeColor(estado) {
        switch (estado) {
            case "PENDIENTE": return "#fbc02d";
            case "EN_PREPARACION": return "#fb8c00";
            case "LISTO": return "#7e57c2";
            case "ENTREGADO": return "#28a745";
            case "CANCELADO": return "#dc3545";
            default: return "#666";
        }
    }

    window.switchTab = (estado) => {
        document.querySelectorAll(".tab-button").forEach(btn => btn.classList.remove("active"));
        const activeBtn = document.querySelector(`.tab-button[data-state="${estado}"]`);
        if (activeBtn) activeBtn.classList.add("active");
        document.querySelectorAll(".kanban-column").forEach(col => { col.style.display = "none"; });
        const col = document.getElementById(`col-container-${estado}`);
        if (col) col.style.display = "flex";
    };

    await window.cargarPedidos();
    window.switchTab("PENDIENTE");
});
