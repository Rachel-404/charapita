document.addEventListener("DOMContentLoaded", async () => {
    let regiones = [];
    let paraderos = [];
    let productos = [];
    let descuentos = [];
    let clientes = [];
    let currentUser = null;

    let carrito = [];
    let categoriaActiva = "all";
    let clienteSeleccionadoId = null;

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
    const btnConfirmarVenta = document.getElementById("btnConfirmarVenta");
    const selectDescuento = document.getElementById("selectDescuento");
    const valDescuentoCalculado = document.getElementById("valDescuentoCalculado");
    const checkoutOverlay = document.getElementById("checkoutOverlay");

    window.toggleDeliveryFields = () => {
        const tipo = document.getElementById("tipoEntrega").value;
        const div = document.getElementById("deliveryFields");
        if (tipo === "DELIVERY") {
            div.style.display = "block";
            const sel = document.getElementById("selectRegion");
            sel.innerHTML = '<option value="">Seleccione una región...</option>';
            regiones.forEach(r => { sel.innerHTML += `<option value="${r.idregion}">${window.escHtml(r.nombre)}</option>`; });
        } else {
            div.style.display = "none";
        }
    };

    window.cargarParaderosYDirecciones = async () => {
        const idregion = parseInt(document.getElementById("selectRegion").value, 10);
        const selParadero = document.getElementById("selectParadero");
        const selDir = document.getElementById("selectDireccion");

        selParadero.innerHTML = '<option value="">Seleccione un paradero...</option>';
        if (idregion) {
            paraderos.filter(p => (p.regionesCobertura || []).some(r => r.idregion === idregion)).forEach(p => {
                selParadero.innerHTML += `<option value="${p.idparadero}">${window.escHtml(p.nombre)}</option>`;
            });
        }

        selDir.innerHTML = '<option value="">Seleccione o agregue una dirección...</option>';
        if (clienteSeleccionadoId) {
            try {
                const dirs = await window.apiFetch(`/api/logistica/direcciones/${clienteSeleccionadoId}`);
                (dirs || []).filter(d => !idregion || d.region?.idregion === idregion).forEach(d => {
                    selDir.innerHTML += `<option value="${d.iddireccion}">${window.escHtml(d.direccionDetallada)}</option>`;
                });
            } catch (e) {}
        }
    };

    let direccionEditandoId = null;

    window.nuevaDireccionCliente = () => {
        if (!clienteSeleccionadoId) {
            alert("Seleccione primero un cliente registrado para agregar una dirección.");
            return;
        }
        direccionEditandoId = null;
        document.getElementById("tituloModalDireccion").innerHTML = '<i class="fa-solid fa-map-location-dot"></i> Nueva Dirección';
        document.getElementById("txtNuevaDireccion").value = "";
        document.getElementById("modalDireccion").style.display = "flex";
    };

    window.editarDireccionCliente = () => {
        const selDir = document.getElementById("selectDireccion");
        const id = parseInt(selDir.value, 10);
        if (!id) {
            alert("Seleccione primero la dirección que desea editar.");
            return;
        }
        direccionEditandoId = id;
        document.getElementById("tituloModalDireccion").innerHTML = '<i class="fa-solid fa-pen-to-square"></i> Editar Dirección';
        document.getElementById("txtNuevaDireccion").value = selDir.options[selDir.selectedIndex].text;
        document.getElementById("modalDireccion").style.display = "flex";
    };

    window.eliminarDireccionCliente = async () => {
        const selDir = document.getElementById("selectDireccion");
        const id = parseInt(selDir.value, 10);
        if (!id) {
            alert("Seleccione primero la dirección que desea eliminar.");
            return;
        }
        if (!confirm("¿Seguro que desea eliminar esta dirección del cliente?")) return;
        try {
            await window.apiFetch(`/api/logistica/direcciones/${id}`, { method: "DELETE" });
            await window.cargarParaderosYDirecciones();
        } catch (err) {
            alert(err.message || "Error al eliminar la dirección.");
        }
    };

    window.guardarNuevaDireccion = async () => {
        const detalle = document.getElementById("txtNuevaDireccion").value.trim();
        if (!detalle) return alert("Ingrese la dirección.");
        const idregion = parseInt(document.getElementById("selectRegion").value, 10);
        if (!idregion) return alert("Seleccione primero una región.");
        if (!clienteSeleccionadoId) return alert("Seleccione primero un cliente registrado.");

        try {
            if (direccionEditandoId) {
                await window.apiFetch(`/api/logistica/direcciones/${direccionEditandoId}`, {
                    method: "PUT",
                    body: { idregion, direccionDetallada: detalle }
                });
            } else {
                await window.apiFetch("/api/logistica/direcciones", {
                    method: "POST",
                    body: { idcliente: clienteSeleccionadoId, idregion, direccionDetallada: detalle }
                });
            }
            direccionEditandoId = null;
            document.getElementById("modalDireccion").style.display = "none";
            await window.cargarParaderosYDirecciones();
        } catch (err) {
            alert(err.message || "Error al guardar dirección.");
        }
    };

    await init();

    async function init() {
        try {
            currentUser = await window.apiFetch("/api/usuarios/me");
            document.getElementById("chkNombreVendedor").value = `${currentUser.nombre || ""} ${currentUser.apellido || ""}`.trim();
        } catch (e) {
            return;
        }

        await Promise.all([
            cargarCatalogo(),
            cargarDescuentos(),
            cargarClientes(),
            cargarLogistica()
        ]);

        renderProductos();
        configurarEventos();
    }

    async function cargarCatalogo() {
        try {
            const data = await window.apiFetch("/api/productos/catalogo");
            productos = (data || []).map(p => ({
                idproducto: p.idproducto,
                codigo: (p.sku && String(p.sku).trim()) ? String(p.sku).trim() : `ID-${p.idproducto}`,
                nombre: p.producto,
                precio: parseFloat(p.precio || 0),
                stockActual: parseInt(p.stockactual ?? 0, 10) || 0,
                stockMinimo: parseInt(p.stockminimo ?? 5, 10) || 5,
                categoria: { nombre: p.categoria || "General" },
                presentacion: { descripcion: p.presentacion || "Und" },
                imagen: "../img/logo.png",
                estado: p.estado === true
            }));

            categoriesContainer.innerHTML = '<button class="btn-category active" data-cat="all">Todas</button>';
            const cats = [...new Set(productos.filter(p => p.estado).map(p => p.categoria.nombre))];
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
        } catch (err) {
            productsGrid.innerHTML = `<div class="cart-empty" style="grid-column:1/-1;color:#c62828;"><p>${window.escHtml(err.message)}</p></div>`;
        }
    }

    async function cargarDescuentos() {
        selectDescuento.innerHTML = '<option value="0">Ninguno</option>';
        try {
            descuentos = await window.apiFetch("/api/descuentos/activos");
            (descuentos || []).forEach(d => {
                selectDescuento.innerHTML += `<option value="${d.porcentaje}">${window.escHtml(d.nombre)} (${d.porcentaje}%)</option>`;
            });
        } catch (e) {}
    }

    async function cargarClientes() {
        try {
            const lista = await window.apiFetch("/api/clientes");
            clientes = (lista || []).filter(c => c.estado !== false);
            const dl = document.getElementById("clientesDataList");
            if (dl) {
                dl.innerHTML = "";
                clientes.forEach(c => {
                    const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                    dl.innerHTML += `<option value="${window.escHtml(c.nro_documento)} - ${window.escHtml(nom)}">`;
                });
            }
        } catch (e) {}
    }

    async function cargarLogistica() {
        try {
            const [regs, pars] = await Promise.all([
                window.apiFetch("/api/logistica/regiones"),
                window.apiFetch("/api/logistica/paraderos")
            ]);
            regiones = regs || [];
            paraderos = pars || [];
        } catch (e) {}
    }

    function getStockBadgeInfo(prod) {
        if (prod.stockActual <= 0) return { cls: "stock-out", text: "Agotado" };
        if (prod.stockActual <= (prod.stockMinimo || 5)) return { cls: "stock-critical", text: `Crítico: ${prod.stockActual}` };
        if (prod.stockActual <= (prod.stockMinimo || 5) + 5) return { cls: "stock-low", text: `Bajo: ${prod.stockActual}` };
        return { cls: "stock-ok", text: `Stock: ${prod.stockActual}` };
    }

    function renderProductos() {
        const q = (searchInput.value || "").toLowerCase().trim();
        const lista = productos.filter(p => {
            if (!p.estado) return false;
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
                card.addEventListener("click", () => {
                    const ex = carrito.find(c => c.idproducto === p.idproducto);
                    const nextQty = ex ? ex.cantidad + 1 : 1;
                    if (nextQty > p.stockActual) {
                        alert(`Stock insuficiente. Disponible: ${p.stockActual}.`);
                        return;
                    }
                    if (ex) ex.cantidad = nextQty;
                    else carrito.push({ idproducto: p.idproducto, nombre: p.nombre, precio: p.precio, cantidad: 1 });
                    renderCarrito();
                });
            }
            productsGrid.appendChild(card);
        });
    }

    function renderCarrito() {
        cartItemsContainer.querySelectorAll(".cart-item").forEach(el => el.remove());
        if (carrito.length === 0) {
            emptyCartMsg.style.display = "block";
            btnConfirmarVenta.disabled = true;
        } else {
            emptyCartMsg.style.display = "none";
            btnConfirmarVenta.disabled = false;
            carrito.forEach(item => {
                const prodRef = productos.find(p => p.idproducto === item.idproducto);
                const maxStock = prodRef ? prodRef.stockActual : item.cantidad;
                const div = document.createElement("div");
                div.className = "cart-item";
                div.innerHTML = `
                    <div class="item-info">
                        <div class="item-name">${window.escHtml(item.nombre)}</div>
                        <div class="item-price">S/ ${item.precio.toFixed(2)} c/u</div>
                    </div>
                    <div class="item-qty">
                        <button type="button" data-op="-1">-</button>
                        <span>${item.cantidad}</span>
                        <button type="button" data-op="1">+</button>
                    </div>
                    <div class="item-subtotal">S/ ${(item.precio * item.cantidad).toFixed(2)}</div>
                    <button type="button" class="item-remove"><i class="fa-solid fa-trash"></i></button>
                `;
                div.querySelector('[data-op="-1"]').addEventListener("click", () => {
                    item.cantidad--;
                    if (item.cantidad <= 0) carrito = carrito.filter(x => x.idproducto !== item.idproducto);
                    renderCarrito();
                });
                div.querySelector('[data-op="1"]').addEventListener("click", () => {
                    if (item.cantidad + 1 > maxStock) {
                        alert(`Stock insuficiente. Disponible: ${maxStock}.`);
                        return;
                    }
                    item.cantidad++;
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
        const desc = +(bruto * (parseFloat(selectDescuento.value || "0") / 100)).toFixed(2);
        const total = +Math.max(0, bruto - desc).toFixed(2);
        const subtotal = igvToggle.checked ? total / 1.18 : total;
        const igv = total - subtotal;

        lblSubtotal.textContent = `S/ ${subtotal.toFixed(2)}`;
        lblIgv.textContent = `S/ ${igv.toFixed(2)}`;
        valDescuentoCalculado.textContent = desc.toFixed(2);
        lblTotal.textContent = `S/ ${total.toFixed(2)}`;
        return { subtotal, igv, desc, total };
    }

    function configurarEventos() {
        const renderDebounced = typeof window.debounce === "function" ? window.debounce(renderProductos, 300) : renderProductos;
        searchInput.addEventListener("input", renderDebounced);
        igvToggle.addEventListener("change", recalcularTotales);
        selectDescuento.addEventListener("change", recalcularTotales);

        btnConfirmarVenta.addEventListener("click", () => {
            if (carrito.length === 0) return;

            const tb = document.getElementById("checkoutTablaProductos");
            tb.innerHTML = "";
            carrito.forEach(i => {
                tb.innerHTML += `<tr><td>${i.cantidad}</td><td>${window.escHtml(i.nombre)}</td><td style="text-align:right;">S/ ${(i.precio * i.cantidad).toFixed(2)}</td></tr>`;
            });
            const t = recalcularTotales();
            document.getElementById("chkSubtotal").textContent = `S/ ${t.subtotal.toFixed(2)}`;
            document.getElementById("chkIgv").textContent = `S/ ${t.igv.toFixed(2)}`;
            document.getElementById("chkDescuento").textContent = `S/ ${t.desc.toFixed(2)}`;
            document.getElementById("chkTotal").textContent = `S/ ${t.total.toFixed(2)}`;
            checkoutOverlay.classList.add("active");
        });

        document.getElementById("btnCerrarCheckout").addEventListener("click", () => checkoutOverlay.classList.remove("active"));
        document.getElementById("btnCancelarCheckout").addEventListener("click", () => checkoutOverlay.classList.remove("active"));

        document.getElementsByName("clientType").forEach(r => {
            r.addEventListener("change", () => {
                document.getElementById("clienteBuscadorSection").style.display = r.value === "registrado" && r.checked ? "block" : "none";
                if (r.value === "ocasional" && r.checked) clienteSeleccionadoId = null;
            });
        });

        const buscarCli = document.getElementById("buscarClienteInput");
        if (buscarCli) {
            buscarCli.addEventListener("input", () => {
                const cli = clientes.find(c => {
                    const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                    return `${c.nro_documento} - ${nom}` === buscarCli.value;
                });
                if (cli) {
                    clienteSeleccionadoId = cli.idcliente;
                    const nom = `${cli.nombre || ""} ${cli.apellido || ""}`.trim() || cli.razonsocial;
                    document.getElementById("lblCliNombre").textContent = nom;
                    document.getElementById("lblCliDoc").textContent = cli.nro_documento;
                    document.getElementById("clienteSeleccionadoInfo").style.display = "block";
                    if (document.getElementById("tipoEntrega").value === "DELIVERY") {
                        window.cargarParaderosYDirecciones();
                    }
                }
            });
        }

        const btnNewCli = document.querySelector(".btn-new-client");
        const iframeCliOverlay = document.getElementById("iframeClientOverlay");
        const iframeCli = document.getElementById("iframeClient");
        const btnCerrarIframeCli = document.getElementById("btnCerrarIframeClient");
        if (btnNewCli && iframeCliOverlay && iframeCli) {
            btnNewCli.addEventListener("click", (e) => {
                e.preventDefault();
                iframeCli.src = "../clientes/clientes.html?modal=true";
                iframeCliOverlay.classList.add("active");
            });
        }
        if (btnCerrarIframeCli && iframeCliOverlay && iframeCli) {
            btnCerrarIframeCli.addEventListener("click", () => {
                iframeCliOverlay.classList.remove("active");
                iframeCli.src = "";
            });
        }
        window.addEventListener("message", async (event) => {
            if (event.data && event.data.type === "clienteCreado" && event.data.cliente) {
                await cargarClientes();
                const c = event.data.cliente;
                const nom = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.razonsocial || "";
                if (buscarCli) buscarCli.value = `${c.nro_documento} - ${nom}`;
                clienteSeleccionadoId = c.idcliente;
                document.getElementById("lblCliNombre").textContent = nom;
                document.getElementById("lblCliDoc").textContent = c.nro_documento;
                document.getElementById("clienteSeleccionadoInfo").style.display = "block";
                if (iframeCliOverlay) {
                    iframeCliOverlay.classList.remove("active");
                    if (iframeCli) iframeCli.src = "";
                }
            }
        });

        const btnGenerar = document.getElementById("btnGenerarComprobante");
        btnGenerar.addEventListener("click", async () => {
            const idClienteFinal = clienteSeleccionadoId;
            if (!idClienteFinal) {
                alert("Debe seleccionar un cliente registrado o registrar uno nuevo para crear el pedido.");
                return;
            }
            const t = recalcularTotales();
            const tipoEntrega = document.getElementById("tipoEntrega").value || "RECOJO";
            const estadoPago = document.getElementById("selectEstadoPago")?.value || "PENDIENTE";
            const selReg = document.getElementById("selectRegion");
            const selPar = document.getElementById("selectParadero");
            const selDir = document.getElementById("selectDireccion");

            if (tipoEntrega === "DELIVERY" && (selReg.selectedIndex <= 0 || selPar.selectedIndex <= 0 || selDir.selectedIndex <= 0)) {
                alert("Para envío por paradero seleccione región, dirección del cliente y paradero.");
                return;
            }

            const nombreRegion = tipoEntrega === "DELIVERY" && selReg.selectedIndex > 0 ? selReg.options[selReg.selectedIndex].text : null;
            const nombreParadero = tipoEntrega === "DELIVERY" && selPar.selectedIndex > 0 ? selPar.options[selPar.selectedIndex].text : null;
            const direccionDetallada = tipoEntrega === "DELIVERY" && selDir.selectedIndex > 0 ? selDir.options[selDir.selectedIndex].text : null;

            const payload = {
                cliente: { idcliente: idClienteFinal },
                usuario: { idusuario: currentUser.idusuario },
                tipoEntrega,
                estadoPago,
                nombreRegion,
                nombreParadero,
                direccionDetallada,
                descuento: t.desc,
                observacion: document.getElementById("observacionVenta")?.value.trim() || null,
                detalles: carrito.map(i => ({
                    producto: { idproducto: i.idproducto },
                    cantidad: i.cantidad
                }))
            };

            try {
                await window.withLoading(btnGenerar, async () => {
                    const creado = await window.apiFetch("/api/pedidos", {
                        method: "POST",
                        body: payload
                    });
                    carrito = [];
                    renderCarrito();
                    checkoutOverlay.classList.remove("active");
                    alert(`¡Pedido #${creado.idpedido} registrado correctamente en estado PENDIENTE!`);
                }, "Registrando...");
            } catch (err) {
                alert(err.message || "Error al registrar el pedido.");
            }
        });
    }
});
