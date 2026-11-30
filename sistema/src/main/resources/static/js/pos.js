document.addEventListener("DOMContentLoaded", async () => {
    let productos = [];
    let descuentos = [];
    let clientes = [];
    let metodosPago = [];
    let tiposComprobante = [];
    let currentUser = null;
    let cajaActiva = null;

    let carrito = [];
    let categoriaActiva = "all";
    let clienteSeleccionado = null;
    let pagosCheckout = [];
    let correlativos = { BOLETA: 1, FACTURA: 1 };
    let ultimoComprobante = null;

    const productsGrid = document.getElementById("productsGrid");
    const categoriesContainer = document.getElementById("categoriesContainer");
    const searchInput = document.getElementById("searchInput");

    const cartItemsContainer = document.getElementById("cartItemsContainer");
    const cartItemCount = document.getElementById("cartItemCount");
    const emptyCartMsg = document.getElementById("emptyCartMsg");
    const lblSubtotal = document.getElementById("lblSubtotal");
    const lblIgv = document.getElementById("lblIgv");
    const lblTotal = document.getElementById("lblTotal");
    const igvToggle = document.getElementById("igvToggle");
    const selectMedioPago = document.getElementById("selectMedioPago");
    const btnCobroRapido = document.getElementById("btnCobroRapido");
    const btnConfirmarVenta = document.getElementById("btnConfirmarVenta");
    const selectDescuento = document.getElementById("selectDescuento");
    const valDescuentoCalculado = document.getElementById("valDescuentoCalculado");

    const checkoutOverlay = document.getElementById("checkoutOverlay");
    const btnCerrarCheckout = document.getElementById("btnCerrarCheckout");
    const btnCancelarCheckout = document.getElementById("btnCancelarCheckout");
    const btnGenerarComprobante = document.getElementById("btnGenerarComprobante");
    const radiosClientType = document.getElementsByName("clientType");
    const clienteBuscadorSection = document.getElementById("clienteBuscadorSection");
    const tipoComprobante = document.getElementById("tipoComprobante");
    const serieComprobante = document.getElementById("serieComprobante");
    const correlativoComprobante = document.getElementById("correlativoComprobante");
    const chkNombreVendedor = document.getElementById("chkNombreVendedor");

    const pagosList = document.getElementById("pagosList");
    const btnAgregarPago = document.getElementById("btnAgregarPago");
    const pagoTotalVenta = document.getElementById("pagoTotalVenta");
    const pagoSumaActual = document.getElementById("pagoSumaActual");
    const pagoDiferencia = document.getElementById("pagoDiferencia");
    const msgPagoConfirmado = document.getElementById("msgPagoConfirmado");
    const msgPagoError = document.getElementById("msgPagoError");
    const msgPagoErrorText = document.getElementById("msgPagoErrorText");
    const checkoutValidationError = document.getElementById("checkoutValidationError");
    const checkoutValidationErrorText = document.getElementById("checkoutValidationErrorText");
    const comprobanteAccionesModal = document.getElementById("comprobanteAccionesModal");

    await init();

    function cajaEstaAbierta() {
        return cajaActiva != null;
    }

    async function init() {
        try {
            currentUser = await window.apiFetch("/api/usuarios/me");
            chkNombreVendedor.value = `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();
        } catch (e) {
            return;
        }

        await verificarCajaActiva();
        await Promise.all([
            cargarCatalogo(),
            cargarDescuentos(),
            cargarClientesPOS(),
            cargarMetodosPago(),
            cargarTiposComprobante(),
            cargarCorrelativos()
        ]);

        renderProductos();
        renderCarrito();
        configurarEventos();
    }

    async function verificarCajaActiva() {
        try {
            const res = await fetch(`/api/caja/movimientos/activo/${currentUser.idusuario}`, { credentials: "include" });
            cajaActiva = res.ok ? await res.json() : null;
        } catch (e) {
            cajaActiva = null;
        }
        window.cajaAbiertaGlobal = cajaEstaAbierta();
    }

    async function cargarCatalogo() {
        try {
            const data = await window.apiFetch("/api/productos/catalogo");
            productos = (data || []).map(p => ({
                idproducto: p.idproducto,
                codigo: `PRD-${String(p.idproducto).padStart(3, "0")}`,
                nombre: p.producto,
                precio: parseFloat(p.precio || 0),
                stockActual: parseInt(p.stockactual ?? 0, 10) || 0,
                stockMinimo: parseInt(p.stockminimo ?? 5, 10) || 5,
                categoria: { nombre: p.categoria || "General" },
                presentacion: { descripcion: p.presentacion || "Und" },
                imagen: "../img/logo.png",
                estado: p.estado === true
            }));
            cargarCategorias();
        } catch (err) {
            productsGrid.innerHTML = `<div class="cart-empty" style="grid-column:1/-1;color:#c62828;"><p>${window.escHtml(err.message)}</p></div>`;
        }
    }

    function cargarCategorias() {
        categoriesContainer.innerHTML = '<button class="btn-category active" data-cat="all">Todas</button>';
        const activos = productos.filter(p => p.estado === true);
        const cats = [...new Set(activos.map(p => p.categoria.nombre))];
        cats.forEach(cat => {
            const btn = document.createElement("button");
            btn.className = "btn-category";
            btn.textContent = cat;
            btn.dataset.cat = cat;
            btn.addEventListener("click", () => {
                categoriaActiva = cat;
                categoriesContainer.querySelectorAll(".btn-category").forEach(b => b.classList.remove("active"));
                btn.classList.add("active");
                renderProductos();
            });
            categoriesContainer.appendChild(btn);
        });
        const btnAll = categoriesContainer.querySelector('[data-cat="all"]');
        if (btnAll) {
            btnAll.addEventListener("click", () => {
                categoriaActiva = "all";
                categoriesContainer.querySelectorAll(".btn-category").forEach(b => b.classList.remove("active"));
                btnAll.classList.add("active");
                renderProductos();
            });
        }
    }

    async function cargarDescuentos() {
        selectDescuento.innerHTML = '<option value="0" data-id="">Ninguno</option>';
        try {
            descuentos = await window.apiFetch("/api/descuentos/activos");
            (descuentos || []).forEach(d => {
                const opt = document.createElement("option");
                opt.value = d.porcentaje;
                opt.dataset.id = d.iddescuento;
                opt.textContent = `${d.nombre} (${d.porcentaje}%)`;
                selectDescuento.appendChild(opt);
            });
        } catch (e) {}
    }

    async function cargarClientesPOS() {
        try {
            const lista = await window.apiFetch("/api/clientes");
            clientes = (lista || []).filter(c => c.estado !== false);
            const dl = document.getElementById("clientesDataList");
            if (dl) {
                dl.innerHTML = "";
                clientes.forEach(c => {
                    const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                    const opt = document.createElement("option");
                    opt.value = `${c.nro_documento} - ${nom}`;
                    dl.appendChild(opt);
                });
            }
        } catch (e) {}
    }

    async function cargarMetodosPago() {
        try {
            const lista = await window.apiFetch("/api/metodopagos");
            metodosPago = (lista || []).filter(m => m.estado !== false);
            selectMedioPago.innerHTML = "";
            metodosPago.forEach((m, idx) => {
                const opt = document.createElement("option");
                opt.value = m.idmetodo;
                opt.textContent = m.nombre;
                if (idx === 0) opt.selected = true;
                selectMedioPago.appendChild(opt);
            });
        } catch (e) {}
    }

    async function cargarTiposComprobante() {
        try {
            tiposComprobante = await window.apiFetch("/api/tipocomprobantes");
        } catch (e) {}
    }

    async function cargarCorrelativos() {
        try {
            const data = await window.apiFetch("/api/comprobantes/siguiente-correlativo");
            if (data) correlativos = data;
        } catch (e) {}
    }

    function getStockBadgeInfo(prod) {
        if (prod.stockActual <= 0) return { cls: "stock-out", text: "Agotado" };
        if (prod.stockActual <= (prod.stockMinimo || 5)) return { cls: "stock-critical", text: `Crítico: ${prod.stockActual}` };
        if (prod.stockActual <= (prod.stockMinimo || 5) + 5) return { cls: "stock-low", text: `Bajo: ${prod.stockActual}` };
        return { cls: "stock-ok", text: `Stock: ${prod.stockActual}` };
    }

    function renderProductos() {
        if (!cajaEstaAbierta()) {
            productsGrid.innerHTML = `
                <div class="cart-empty" style="grid-column:1/-1; color:#c62828; padding:50px 20px;">
                    <i class="fa-solid fa-lock" style="color:#c62828; opacity:1;"></i>
                    <h3 style="margin:8px 0;">Caja Cerrada</h3>
                    <p>No se pueden registrar ventas sin una sesión de caja abierta.</p>
                    <a href="../caja/abrir-caja.html" onclick="window.irA('caja/abrir-caja.html'); return false;" style="display:inline-block;margin-top:10px;padding:10px 18px;background:#2e7d32;color:#fff;border-radius:6px;text-decoration:none;font-weight:600;">
                        <i class="fa-solid fa-cash-register"></i> Ir a Abrir Caja
                    </a>
                </div>
            `;
            return;
        }

        const q = (searchInput.value || "").toLowerCase().trim();
        const lista = productos.filter(p => {
            if (p.estado !== true) return false;
            const matchCat = categoriaActiva === "all" || p.categoria.nombre === categoriaActiva;
            const matchTxt = !q || p.nombre.toLowerCase().includes(q) || p.codigo.toLowerCase().includes(q);
            return matchCat && matchTxt;
        });

        productsGrid.innerHTML = "";
        if (lista.length === 0) {
            productsGrid.innerHTML = `<div class="cart-empty" style="grid-column:1/-1;"><p>No se encontraron productos disponibles.</p></div>`;
            return;
        }

        lista.forEach(p => {
            const stockInfo = getStockBadgeInfo(p);
            const sinStock = p.stockActual <= 0;
            const card = document.createElement("div");
            card.className = `product-card ${sinStock ? "disabled" : ""}`;
            card.innerHTML = `
                <span class="stock-badge ${stockInfo.cls}">${stockInfo.text}</span>
                <img src="${p.imagen}" class="product-img" alt="${window.escHtml(p.nombre)}">
                <div class="product-name">${window.escHtml(p.nombre)}</div>
                <div class="product-code">${window.escHtml(p.codigo)}</div>
                <div class="product-price-row">
                    <span class="product-price">S/ ${p.precio.toFixed(2)}</span>
                    <span class="product-unit">${window.escHtml(p.presentacion?.descripcion || "Und")}</span>
                </div>
            `;
            if (!sinStock) {
                card.addEventListener("click", () => agregarAlCarrito(p));
            }
            productsGrid.appendChild(card);
        });
    }

    function agregarAlCarrito(prod) {
        if (!cajaEstaAbierta()) {
            alert("Debe abrir una caja antes de registrar ventas.");
            return;
        }
        if (prod.estado !== true || prod.stockActual <= 0) {
            alert("Este producto no tiene stock disponible.");
            return;
        }
        const item = carrito.find(c => c.idproducto === prod.idproducto);
        const nuevaCantidad = item ? item.cantidad + 1 : 1;
        if (nuevaCantidad > prod.stockActual) {
            alert(`Stock insuficiente para "${prod.nombre}". Stock disponible: ${prod.stockActual}.`);
            return;
        }
        if (item) {
            item.cantidad = nuevaCantidad;
        } else {
            carrito.push({
                idproducto: prod.idproducto,
                nombre: prod.nombre,
                precio: prod.precio,
                cantidad: 1
            });
        }
        renderCarrito();
    }

    function renderCarrito() {
        cartItemsContainer.querySelectorAll(".cart-item").forEach(el => el.remove());
        const cajaOk = cajaEstaAbierta();

        if (carrito.length === 0 || !cajaOk) {
            emptyCartMsg.style.display = "block";
            btnConfirmarVenta.disabled = true;
            btnCobroRapido.disabled = true;
        } else {
            emptyCartMsg.style.display = "none";
            btnConfirmarVenta.disabled = false;
            btnCobroRapido.disabled = false;

            carrito.forEach(item => {
                const prodRef = productos.find(p => p.idproducto === item.idproducto);
                const maxStock = prodRef ? prodRef.stockActual : item.cantidad;
                const div = document.createElement("div");
                div.className = "cart-item";
                div.innerHTML = `
                    <div class="item-info">
                        <div class="item-name">${window.escHtml(item.nombre)}</div>
                        <div class="item-price">S/ ${item.precio.toFixed(2)} c/u (Máx: ${maxStock})</div>
                    </div>
                    <div class="item-qty">
                        <button type="button" data-op="-1">-</button>
                        <span>${item.cantidad}</span>
                        <button type="button" data-op="1">+</button>
                    </div>
                    <div class="item-subtotal">S/ ${(item.precio * item.cantidad).toFixed(2)}</div>
                    <button type="button" class="item-remove" title="Quitar"><i class="fa-solid fa-trash"></i></button>
                `;
                div.querySelector('[data-op="-1"]').addEventListener("click", () => {
                    item.cantidad -= 1;
                    if (item.cantidad <= 0) carrito = carrito.filter(x => x.idproducto !== item.idproducto);
                    renderCarrito();
                });
                div.querySelector('[data-op="1"]').addEventListener("click", () => {
                    if (item.cantidad + 1 > maxStock) {
                        alert(`No puedes superar el stock disponible (${maxStock}).`);
                        return;
                    }
                    item.cantidad += 1;
                    renderCarrito();
                });
                div.querySelector(".item-remove").addEventListener("click", () => {
                    carrito = carrito.filter(x => x.idproducto !== item.idproducto);
                    renderCarrito();
                });
                cartItemsContainer.appendChild(div);
            });
        }

        cartItemCount.textContent = carrito.reduce((acc, i) => acc + i.cantidad, 0);
        recalcularTotales();
    }

    function recalcularTotales() {
        const bruto = carrito.reduce((acc, i) => acc + i.precio * i.cantidad, 0);
        const pctDesc = parseFloat(selectDescuento.value || "0");
        const desc = +(bruto * (pctDesc / 100)).toFixed(2);
        const total = +Math.max(0, bruto - desc).toFixed(2);
        const conIgv = igvToggle.checked;
        const subtotal = +(conIgv ? total / 1.18 : total).toFixed(2);
        const igv = +(total - subtotal).toFixed(2);

        lblSubtotal.textContent = `S/ ${subtotal.toFixed(2)}`;
        lblIgv.textContent = `S/ ${igv.toFixed(2)}`;
        valDescuentoCalculado.textContent = desc.toFixed(2);
        lblTotal.textContent = `S/ ${total.toFixed(2)}`;
        return { subtotal, igv, desc, total };
    }

    function renderPagos() {
        const totalVenta = recalcularTotales().total;
        pagosList.innerHTML = "";

        pagosCheckout.forEach((pago, idx) => {
            const row = document.createElement("div");
            row.className = "pago-row";
            const optionsHtml = metodosPago.map(m =>
                `<option value="${m.idmetodo}" ${Number(pago.idmetodo) === Number(m.idmetodo) ? "selected" : ""}>${window.escHtml(m.nombre)}</option>`
            ).join("");
            const nombreMetodo = (metodosPago.find(m => Number(m.idmetodo) === Number(pago.idmetodo))?.nombre || "").toUpperCase();
            const esEfectivo = nombreMetodo.includes("EFECTIVO");

            row.innerHTML = `
                <select class="pago-metodo">${optionsHtml}</select>
                <input type="number" step="0.01" min="0" class="pago-monto" value="${pago.monto}" placeholder="0.00">
                <input type="text" class="pago-codigo" value="${window.escHtml(pago.codigo || "")}" placeholder="${esEfectivo ? "N/A" : "Nro. Op."}" ${esEfectivo ? "disabled" : ""}>
                <button type="button" class="btn-remove-pago" title="Eliminar" ${pagosCheckout.length === 1 ? "disabled style='opacity:0.4;cursor:not-allowed;'" : ""}>
                    <i class="fa-solid fa-xmark"></i>
                </button>
            `;
            row.querySelector(".pago-metodo").addEventListener("change", (e) => {
                pago.idmetodo = parseInt(e.target.value, 10);
                pago.metodoNombre = metodosPago.find(m => m.idmetodo === pago.idmetodo)?.nombre || "Efectivo";
                if (pago.metodoNombre.toUpperCase().includes("EFECTIVO")) pago.codigo = "";
                renderPagos();
            });
            row.querySelector(".pago-monto").addEventListener("input", (e) => {
                pago.monto = parseFloat(e.target.value) || 0;
                actualizarResumenPagos(totalVenta);
            });
            row.querySelector(".pago-codigo").addEventListener("input", (e) => {
                pago.codigo = e.target.value.trim();
            });
            row.querySelector(".btn-remove-pago").addEventListener("click", () => {
                if (pagosCheckout.length <= 1) return;
                pagosCheckout.splice(idx, 1);
                renderPagos();
            });
            pagosList.appendChild(row);
        });

        actualizarResumenPagos(totalVenta);
    }

    function actualizarResumenPagos(totalVenta) {
        const suma = pagosCheckout.reduce((acc, p) => acc + (parseFloat(p.monto) || 0), 0);
        const diff = +(totalVenta - suma).toFixed(2);
        const cuadra = Math.abs(diff) < 0.01 && totalVenta > 0;

        pagoTotalVenta.textContent = `S/ ${totalVenta.toFixed(2)}`;
        pagoSumaActual.textContent = `S/ ${suma.toFixed(2)}`;
        pagoDiferencia.textContent = `S/ ${diff.toFixed(2)}`;
        pagoDiferencia.style.color = cuadra ? "#2e7d32" : "#c62828";

        if (cuadra) {
            msgPagoConfirmado.style.display = "block";
            msgPagoError.style.display = "none";
            btnGenerarComprobante.disabled = false;
        } else {
            msgPagoConfirmado.style.display = "none";
            msgPagoError.style.display = "block";
            msgPagoErrorText.textContent = diff > 0
                ? `Faltan S/ ${diff.toFixed(2)} para cubrir el total.`
                : `Excede el total por S/ ${Math.abs(diff).toFixed(2)}.`;
            btnGenerarComprobante.disabled = true;
        }
    }

    function validarComprobante(tipo, cliente, total) {
        if (tipo === "FACTURA") {
            const ruc = (cliente?.nro_documento || "").trim();
            if (!/^(10|20)\d{9}$/.test(ruc)) {
                return "Para emitir FACTURA debe seleccionar un cliente con RUC válido de 11 dígitos (inicia en 10 o 20).";
            }
        }
        if (tipo === "BOLETA" && total > 700) {
            const dni = (cliente?.nro_documento || "").trim();
            if (!/^\d{8}$/.test(dni)) {
                return "Las Boletas mayores a S/ 700.00 requieren un cliente con DNI válido (8 dígitos).";
            }
        }
        return null;
    }

    async function completarVenta({ tipoDoc, cliente, pagos }) {
        const t = recalcularTotales();
        const optDesc = selectDescuento.options[selectDescuento.selectedIndex];
        const idDescuento = optDesc && optDesc.dataset.id ? parseInt(optDesc.dataset.id, 10) : null;

        const tipoCompObj = tiposComprobante.find(tc => (tc.nombre || "").toUpperCase().includes(tipoDoc))
            || { idtipo: tipoDoc === "FACTURA" ? 2 : 1 };

        const ventaPayload = {
            cabecera: {
                direccion: "Local Principal",
                cliente: cliente ? { idcliente: cliente.idcliente } : null,
                usuario: { idusuario: currentUser.idusuario },
                tipocomprobante: { idtipo: tipoCompObj.idtipo },
                metodopago: { idmetodo: pagos[0].idmetodo }
            },
            carrito: carrito.map(i => ({
                producto: { idproducto: i.idproducto },
                cantidad: i.cantidad
            })),
            pagos: pagos.map(p => ({
                metodopago: { idmetodo: p.idmetodo },
                monto: parseFloat(parseFloat(p.monto).toFixed(2))
            })),
            idDescuento
        };

        const resVenta = await window.apiFetch("/api/ventas", {
            method: "POST",
            body: ventaPayload
        });

        const cliNombre = cliente
            ? (`${cliente.nombre || ""} ${cliente.apellido || ""}`.trim() || cliente.razonsocial)
            : "CLIENTE OCASIONAL";

        const comp = await window.apiFetch("/api/comprobantes/emitir", {
            method: "POST",
            body: {
                idVenta: resVenta.idventa,
                tipo: tipoDoc,
                documentoReceptor: cliente?.nro_documento || null,
                razonSocialReceptor: cliNombre
            }
        });

        const metodosStr = pagos.map(p => `${p.metodoNombre || "Pago"} (S/ ${parseFloat(p.monto).toFixed(2)})`).join(" + ");
        const correlativoFmt = String(comp.correlativo).padStart(8, "0");

        const ventaResumen = {
            idventa: resVenta.idventa,
            idComprobante: comp.idComprobante,
            fecha: comp.fechaEmision || new Date().toISOString(),
            serie: comp.serie,
            correlativo: correlativoFmt,
            tipoComprobante: comp.tipo,
            clienteNombre: cliNombre,
            clienteDoc: comp.documentoReceptor || "00000000",
            clienteCorreo: cliente?.correo || "",
            subtotal: parseFloat(comp.subtotal || t.subtotal),
            descuento: t.desc,
            igv: parseFloat(comp.igv || t.igv),
            total: parseFloat(comp.total || t.total),
            cajero: chkNombreVendedor.value,
            detalles: carrito.map(item => ({
                producto: item.nombre,
                cantidad: item.cantidad,
                precio: item.precio,
                subtotal: +(item.precio * item.cantidad).toFixed(2)
            }))
        };

        ultimoComprobante = { venta: ventaResumen, metodosStr };
        poblarPlantillasComprobante(ventaResumen, metodosStr);

        carrito = [];
        clienteSeleccionado = null;
        if (document.getElementById("buscarClienteInput")) document.getElementById("buscarClienteInput").value = "";
        if (document.getElementById("clienteSeleccionadoInfo")) document.getElementById("clienteSeleccionadoInfo").style.display = "none";

        await Promise.all([cargarCatalogo(), cargarCorrelativos()]);
        renderCarrito();
        renderProductos();
        checkoutOverlay.classList.remove("active");
        abrirModalAccionesComprobante(ventaResumen);
    }

    function poblarPlantillasComprobante(venta, metodosStr) {
        const tipoTitulo = venta.tipoComprobante === "FACTURA" ? "FACTURA ELECTRÓNICA" : "BOLETA ELECTRÓNICA";
        const fechaFmt = new Date(venta.fecha).toLocaleString("es-PE");
        const numero = `${venta.serie} - ${venta.correlativo}`;

        document.getElementById("tkTipoComprobante").textContent = tipoTitulo;
        document.getElementById("tkCorrelativo").textContent = numero;
        document.getElementById("tkFecha").textContent = fechaFmt;
        document.getElementById("tkClienteNombre").textContent = venta.clienteNombre;
        document.getElementById("tkClienteDoc").textContent = venta.clienteDoc;
        document.getElementById("tkCajero").textContent = venta.cajero;
        document.getElementById("tkMedioPago").textContent = metodosStr;
        document.getElementById("tkSubtotal").textContent = venta.subtotal.toFixed(2);
        document.getElementById("tkDescuento").textContent = venta.descuento.toFixed(2);
        document.getElementById("tkIgv").textContent = venta.igv.toFixed(2);
        document.getElementById("tkTotal").textContent = venta.total.toFixed(2);

        const tkProd = document.getElementById("tkProductos");
        tkProd.innerHTML = "";
        venta.detalles.forEach(d => {
            tkProd.innerHTML += `<tr><td>${d.cantidad}</td><td>${window.escHtml(d.producto)}</td><td style="text-align:right;">S/ ${d.subtotal.toFixed(2)}</td></tr>`;
        });

        document.getElementById("a4TipoComprobante").textContent = tipoTitulo;
        document.getElementById("a4Correlativo").textContent = numero;
        document.getElementById("a4ClienteNombre").textContent = venta.clienteNombre;
        document.getElementById("a4ClienteDoc").textContent = venta.clienteDoc;
        document.getElementById("a4Fecha").textContent = fechaFmt;
        document.getElementById("a4Cajero").textContent = venta.cajero;
        document.getElementById("a4MedioPago").textContent = metodosStr;
        document.getElementById("a4Subtotal").textContent = venta.subtotal.toFixed(2);
        document.getElementById("a4Descuento").textContent = venta.descuento.toFixed(2);
        document.getElementById("a4Igv").textContent = venta.igv.toFixed(2);
        document.getElementById("a4Total").textContent = venta.total.toFixed(2);

        const a4Prod = document.getElementById("a4Productos");
        a4Prod.innerHTML = "";
        venta.detalles.forEach(d => {
            a4Prod.innerHTML += `
                <tr>
                    <td style="padding:7px; border-bottom:1px solid #eee;">${d.cantidad}</td>
                    <td style="padding:7px; border-bottom:1px solid #eee;">${window.escHtml(d.producto)}</td>
                    <td style="padding:7px; border-bottom:1px solid #eee; text-align:right;">S/ ${d.precio.toFixed(2)}</td>
                    <td style="padding:7px; border-bottom:1px solid #eee; text-align:right;">S/ ${d.subtotal.toFixed(2)}</td>
                </tr>
            `;
        });
    }

    function abrirModalAccionesComprobante(venta) {
        document.getElementById("compModalNumero").textContent = `${venta.serie}-${venta.correlativo}`;
        document.getElementById("compModalEstado").textContent = "Completada";
        document.getElementById("compModalCliente").textContent = venta.clienteNombre;
        document.getElementById("compModalTotal").textContent = `S/ ${venta.total.toFixed(2)}`;
        document.getElementById("correoDestinoComprobante").value = venta.clienteCorreo || "";
        document.getElementById("msgCorreoEnviado").style.display = "none";
        comprobanteAccionesModal.style.display = "flex";
    }

    function configurarEventos() {
        const renderDebounced = typeof window.debounce === "function" ? window.debounce(renderProductos, 300) : renderProductos;
        searchInput.addEventListener("input", renderDebounced);
        igvToggle.addEventListener("change", recalcularTotales);
        selectDescuento.addEventListener("change", recalcularTotales);

        btnCobroRapido.addEventListener("click", async () => {
            if (!cajaEstaAbierta() || carrito.length === 0) return;
            const total = recalcularTotales().total;
            if (total > 700) {
                alert("El monto supera S/ 700.00. Por normativa, use Checkout para identificar al cliente con DNI.");
                btnConfirmarVenta.click();
                return;
            }
            const idmetodo = parseInt(selectMedioPago.value, 10) || (metodosPago[0]?.idmetodo || 1);
            const metodoNombre = metodosPago.find(m => m.idmetodo === idmetodo)?.nombre || "Efectivo";

            try {
                await window.withLoading(btnCobroRapido, async () => {
                    await completarVenta({
                        tipoDoc: "BOLETA",
                        cliente: null,
                        pagos: [{ idmetodo, metodoNombre, monto: total, codigo: "" }]
                    });
                }, "Procesando...");
            } catch (err) {
                alert(err.message || "Error al registrar la venta.");
            }
        });

        btnConfirmarVenta.addEventListener("click", () => {
            if (!cajaEstaAbierta() || carrito.length === 0) return;
            checkoutValidationError.style.display = "none";

            const t = recalcularTotales();
            const idmetodo = parseInt(selectMedioPago.value, 10) || (metodosPago[0]?.idmetodo || 1);
            const metodoNombre = metodosPago.find(m => m.idmetodo === idmetodo)?.nombre || "Efectivo";
            pagosCheckout = [{ idmetodo, metodoNombre, monto: t.total, codigo: "" }];
            renderPagos();

            const tipo = tipoComprobante.value;
            serieComprobante.value = tipo === "FACTURA" ? "F001" : "B001";
            correlativoComprobante.value = String(correlativos[tipo] || 1).padStart(8, "0");

            const tbody = document.getElementById("checkoutTablaProductos");
            tbody.innerHTML = "";
            carrito.forEach(item => {
                tbody.innerHTML += `<tr><td>${item.cantidad}</td><td>${window.escHtml(item.nombre)}</td><td style="text-align:right;">S/ ${(item.precio * item.cantidad).toFixed(2)}</td></tr>`;
            });

            document.getElementById("chkSubtotal").textContent = `S/ ${t.subtotal.toFixed(2)}`;
            document.getElementById("chkIgv").textContent = `S/ ${t.igv.toFixed(2)}`;
            document.getElementById("chkDescuento").textContent = `S/ ${t.desc.toFixed(2)}`;
            document.getElementById("chkTotal").textContent = `S/ ${t.total.toFixed(2)}`;

            checkoutOverlay.classList.add("active");
        });

        btnAgregarPago.addEventListener("click", () => {
            const totalVenta = recalcularTotales().total;
            const sumaActual = pagosCheckout.reduce((acc, p) => acc + (parseFloat(p.monto) || 0), 0);
            const restante = Math.max(0, +(totalVenta - sumaActual).toFixed(2));
            const fallbackMetodo = metodosPago.find(m => m.idmetodo !== pagosCheckout[0]?.idmetodo) || metodosPago[0] || { idmetodo: 1, nombre: "Efectivo" };
            pagosCheckout.push({ idmetodo: fallbackMetodo.idmetodo, metodoNombre: fallbackMetodo.nombre, monto: restante, codigo: "" });
            renderPagos();
        });

        btnCerrarCheckout.addEventListener("click", () => checkoutOverlay.classList.remove("active"));
        btnCancelarCheckout.addEventListener("click", () => checkoutOverlay.classList.remove("active"));

        tipoComprobante.addEventListener("change", () => {
            const tipo = tipoComprobante.value;
            serieComprobante.value = tipo === "FACTURA" ? "F001" : "B001";
            correlativoComprobante.value = String(correlativos[tipo] || 1).padStart(8, "0");
            checkoutValidationError.style.display = "none";
        });

        radiosClientType.forEach(r => {
            r.addEventListener("change", () => {
                clienteBuscadorSection.style.display = r.value === "registrado" && r.checked ? "block" : "none";
                if (r.value === "ocasional" && r.checked) clienteSeleccionado = null;
            });
        });

        const buscarCli = document.getElementById("buscarClienteInput");
        if (buscarCli) {
            buscarCli.addEventListener("input", () => {
                const val = buscarCli.value;
                const cli = clientes.find(c => {
                    const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                    return `${c.nro_documento} - ${nom}` === val;
                });
                const info = document.getElementById("clienteSeleccionadoInfo");
                if (cli) {
                    clienteSeleccionado = cli;
                    const nom = `${cli.nombre || ""} ${cli.apellido || ""}`.trim() || cli.razonsocial;
                    document.getElementById("lblCliNombre").textContent = nom;
                    document.getElementById("lblCliDoc").textContent = cli.nro_documento;
                    info.style.display = "block";
                    checkoutValidationError.style.display = "none";
                } else {
                    clienteSeleccionado = null;
                    info.style.display = "none";
                }
            });
        }

        const btnNewCli = document.querySelector(".btn-new-client");
        const iframeCliOverlay = document.getElementById("iframeClientOverlay");
        const iframeCli = document.getElementById("iframeClient");
        if (btnNewCli && iframeCliOverlay) {
            btnNewCli.addEventListener("click", (e) => {
                e.preventDefault();
                iframeCli.src = "../clientes/clientes.html?modal=true";
                iframeCliOverlay.classList.add("active");
            });
            document.getElementById("btnCerrarIframeClient").addEventListener("click", () => {
                iframeCliOverlay.classList.remove("active");
                iframeCli.src = "";
            });
        }

        window.addEventListener("message", async (event) => {
            if (event.data && event.data.type === "clienteCreado" && event.data.cliente) {
                await cargarClientesPOS();
                const c = event.data.cliente;
                const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                document.getElementById("buscarClienteInput").value = `${c.nro_documento} - ${nom}`;
                clienteSeleccionado = c;
                document.getElementById("lblCliNombre").textContent = nom;
                document.getElementById("lblCliDoc").textContent = c.nro_documento;
                document.getElementById("clienteSeleccionadoInfo").style.display = "block";
                if (iframeCliOverlay) iframeCliOverlay.classList.remove("active");
            }
        });

        btnGenerarComprobante.addEventListener("click", async () => {
            const total = recalcularTotales().total;
            const suma = pagosCheckout.reduce((acc, p) => acc + (parseFloat(p.monto) || 0), 0);
            if (Math.abs(total - suma) >= 0.01) {
                msgPagoError.style.display = "block";
                return;
            }

            const tipoDoc = tipoComprobante.value;
            const esRegistrado = document.querySelector('input[name="clientType"]:checked')?.value === "registrado";
            const cli = esRegistrado ? clienteSeleccionado : null;

            const errorValidacion = validarComprobante(tipoDoc, cli, total);
            if (errorValidacion) {
                checkoutValidationErrorText.textContent = errorValidacion;
                checkoutValidationError.style.display = "block";
                return;
            }

            try {
                await window.withLoading(btnGenerarComprobante, async () => {
                    await completarVenta({
                        tipoDoc,
                        cliente: cli,
                        pagos: pagosCheckout.map(p => ({ ...p }))
                    });
                }, "Emitiendo...");
            } catch (err) {
                checkoutValidationErrorText.textContent = err.message || "Error al generar comprobante.";
                checkoutValidationError.style.display = "block";
            }
        });

        document.getElementById("btnCerrarComprobanteModal").addEventListener("click", () => {
            comprobanteAccionesModal.style.display = "none";
        });

        document.getElementById("btnImprimirTicket").addEventListener("click", () => {
            window.print();
        });

        document.getElementById("btnDescargarA4").addEventListener("click", () => {
            if (!ultimoComprobante) return;
            const el = document.getElementById("comprobanteA4Container");
            const nombreArchivo = `${ultimoComprobante.venta.serie}-${ultimoComprobante.venta.correlativo}.pdf`;
            if (typeof html2pdf !== "undefined") {
                html2pdf().set({
                    margin: 10,
                    filename: nombreArchivo,
                    image: { type: "jpeg", quality: 0.98 },
                    html2canvas: { scale: 2 },
                    jsPDF: { unit: "mm", format: "a4", orientation: "portrait" }
                }).from(el).save();
            } else {
                window.print();
            }
        });

        const btnEnviarCorreo = document.getElementById("btnEnviarCorreo");
        btnEnviarCorreo.addEventListener("click", async () => {
            if (!ultimoComprobante?.venta?.idComprobante) return;
            const correo = (document.getElementById("correoDestinoComprobante").value || "").trim();
            const msgEl = document.getElementById("msgCorreoEnviado");
            if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) {
                msgEl.style.color = "#c62828";
                msgEl.textContent = "Ingrese un correo electrónico válido.";
                msgEl.style.display = "block";
                return;
            }
            try {
                await window.withLoading(btnEnviarCorreo, async () => {
                    await window.apiFetch(`/api/comprobantes/${ultimoComprobante.venta.idComprobante}/enviar-correo`, {
                        method: "POST",
                        body: { correo }
                    });
                    msgEl.style.color = "#2e7d32";
                    msgEl.textContent = `Comprobante enviado correctamente a ${correo}.`;
                    msgEl.style.display = "block";
                }, "Enviando...");
            } catch (err) {
                msgEl.style.color = "#c62828";
                msgEl.textContent = err.message || "No se pudo enviar el correo.";
                msgEl.style.display = "block";
            }
        });

        const waModalOverlay = document.getElementById("waModalOverlay");
        const btnWaCerrar = document.getElementById("btnWaCerrar");
        const btnWaEnviar = document.getElementById("btnWaEnviar");
        if (btnWaCerrar && waModalOverlay) {
            btnWaCerrar.addEventListener("click", () => { waModalOverlay.style.display = "none"; });
        }
        if (btnWaEnviar && waModalOverlay) {
            btnWaEnviar.addEventListener("click", () => {
                const tel = (document.getElementById("waTelefono")?.value || "").replace(/\D/g, "");
                if (!tel) { alert("Ingrese un número de WhatsApp."); return; }
                waModalOverlay.style.display = "none";
            });
        }
    }
});
