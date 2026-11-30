(function () {
    'use strict';

    const api = window.apiFetch;
    const esc = window.escHtml || ((s) => String(s ?? ''));

    let todosDescuentos = [];
    let filtrados = [];
    let paginaActual = 1;

    const tbody = document.getElementById('descuentosTbody');
    const searchInput = document.getElementById('searchInput');
    const filterEstado = document.getElementById('filterEstado');
    const filterPctMin = document.getElementById('filterPctMin');
    const filterPctMax = document.getElementById('filterPctMax');
    const btnLimpiar = document.getElementById('btnLimpiar');
    const btnNuevo = document.getElementById('btnNuevoDescuento');
    const alertCont = document.getElementById('ac');

    const modal = document.getElementById('descuentoModal');
    const modalTitle = document.getElementById('modalTitle');
    const btnClose = document.getElementById('btnCloseModal');
    const btnCancel = document.getElementById('btnCancelModal');
    const btnGuardar = document.getElementById('btnGuardar');
    const inpId = document.getElementById('iddescuento');
    const inpNombre = document.getElementById('modalNombre');
    const inpPct = document.getElementById('modalPorcentaje');
    const selEstado = document.getElementById('modalEstado');
    const grupoEstado = document.getElementById('grupoEstado');

    const statTotal = document.getElementById('statTotal');
    const statActivos = document.getElementById('statActivos');
    const statInactivos = document.getElementById('statInactivos');
    const countVisible = document.getElementById('countVisible');
    const countTotal = document.getElementById('countTotal');

    function showAlert(msg, type = 'ok') {
        const icon = type === 'ok' ? 'fa-circle-check' : 'fa-circle-xmark';
        const div = document.createElement('div');
        div.className = `al ${type === 'ok' ? 'ok' : 'err'}`;
        div.innerHTML = `<i class="fa-solid ${icon}"></i> ${esc(msg)}`;
        alertCont?.appendChild(div);
        setTimeout(() => div.remove(), 3500);
    }

    function actualizarStats() {
        const total = todosDescuentos.length;
        const activos = todosDescuentos.filter(d => d.estado === true).length;
        if (statTotal) statTotal.textContent = total;
        if (statActivos) statActivos.textContent = activos;
        if (statInactivos) statInactivos.textContent = total - activos;
    }

    async function cargarDescuentos() {
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;padding:30px"><i class="fa-solid fa-spinner fa-spin"></i> Cargando...</td></tr>';
        }
        try {
            const data = await api('/api/descuentos');
            todosDescuentos = Array.isArray(data) ? data : [];
            actualizarStats();
            aplicarFiltros(false);
        } catch (err) {
            showAlert(err.message || 'Error al cargar descuentos.', 'err');
            if (tbody) {
                tbody.innerHTML = `<tr><td colspan="5" style="text-align:center;padding:24px;color:#c62828">${esc(err.message || 'Error de conexión')}</td></tr>`;
            }
        }
    }

    function aplicarFiltros(resetPage = true) {
        if (resetPage === true) paginaActual = 1;
        const q = (searchInput?.value || '').trim().toLowerCase();
        const estado = filterEstado?.value || '';
        const pctMin = filterPctMin?.value !== '' ? parseFloat(filterPctMin.value) : null;
        const pctMax = filterPctMax?.value !== '' ? parseFloat(filterPctMax.value) : null;

        filtrados = todosDescuentos.filter(d => {
            if (q && !(d.nombre || '').toLowerCase().includes(q)) return false;
            if (estado !== '' && String(Boolean(d.estado)) !== estado) return false;
            const pct = parseFloat(d.porcentaje ?? 0);
            if (pctMin !== null && pct < pctMin) return false;
            if (pctMax !== null && pct > pctMax) return false;
            return true;
        });

        renderTabla();
    }

    function renderTabla() {
        if (countTotal) countTotal.textContent = todosDescuentos.length;
        if (countVisible) countVisible.textContent = filtrados.length;

        if (filtrados.length === 0) {
            tbody.innerHTML = `<tr><td colspan="5">
                <div class="es"><i class="fa-solid fa-tag"></i><p>No se encontraron descuentos con esos filtros.</p></div>
            </td></tr>`;
            if (typeof window.renderPaginacion === 'function') {
                window.renderPaginacion('descuentosPagination', 1, 1, 0, () => {});
            }
            return;
        }

        const pag = typeof window.paginarLista === 'function'
            ? window.paginarLista(filtrados, paginaActual, 8)
            : { items: filtrados, pagina: 1, totalPaginas: 1, total: filtrados.length };
        paginaActual = pag.pagina;

        tbody.innerHTML = pag.items.map((d, i) => {
            const pct = parseFloat(d.porcentaje || 0).toFixed(2);
            const activo = d.estado === true;
            const eClass = activo ? 'act' : 'ina';
            const eLabel = activo ? 'Activo' : 'Inactivo';
            const toggleClass = activo ? 'tof' : 'ton';
            const toggleIcon = activo ? 'fa-ban' : 'fa-circle-check';
            const toggleTitle = activo ? 'Deshabilitar' : 'Habilitar';
            const nro = (pag.pagina - 1) * 8 + i + 1;

            return `<tr>
                <td><strong>#${nro}</strong></td>
                <td><strong>${esc(d.nombre)}</strong></td>
                <td><span class="pb"><i class="fa-solid fa-percent" style="font-size:.75rem"></i> ${pct}%</span></td>
                <td><span class="eb ${eClass}">${eLabel}</span></td>
                <td>
                    <div class="ac">
                        <button class="bi ed" title="Editar" onclick="editarDescuento(${d.iddescuento})">
                            <i class="fa-solid fa-pen"></i>
                        </button>
                        <button class="bi ${toggleClass}" title="${toggleTitle}" onclick="toggleEstado(${d.iddescuento}, ${activo})">
                            <i class="fa-solid ${toggleIcon}"></i>
                        </button>
                    </div>
                </td>
            </tr>`;
        }).join('');

        if (typeof window.renderPaginacion === 'function') {
            window.renderPaginacion('descuentosPagination', pag.pagina, pag.totalPaginas, pag.total, (np) => {
                paginaActual = np;
                renderTabla();
            });
        }
    }

    function abrirModal() { modal?.classList.add('active'); }
    function cerrarModal() {
        modal?.classList.remove('active');
        if (inpId) inpId.value = '';
        if (inpNombre) inpNombre.value = '';
        if (inpPct) inpPct.value = '';
        if (selEstado) selEstado.value = 'true';
        if (grupoEstado) grupoEstado.style.display = 'none';
    }

    btnNuevo?.addEventListener('click', () => {
        cerrarModal();
        if (modalTitle) modalTitle.innerHTML = '<i class="fa-solid fa-tag"></i> Nuevo Descuento';
        abrirModal();
    });

    btnClose?.addEventListener('click', cerrarModal);
    btnCancel?.addEventListener('click', cerrarModal);
    modal?.addEventListener('click', e => { if (e.target === modal) cerrarModal(); });

    window.editarDescuento = function (id) {
        const d = todosDescuentos.find(x => x.iddescuento === id);
        if (!d) return;
        modalTitle.innerHTML = '<i class="fa-solid fa-pen"></i> Editar Descuento';
        inpId.value = d.iddescuento;
        inpNombre.value = d.nombre;
        inpPct.value = parseFloat(d.porcentaje).toFixed(2);
        selEstado.value = String(Boolean(d.estado));
        grupoEstado.style.display = 'block';
        abrirModal();
    };

    window.toggleEstado = async function (id, estadoActual) {
        const accion = estadoActual ? 'deshabilitar' : 'habilitar';
        if (!confirm(`¿Deseas ${accion} este descuento?`)) return;
        try {
            await api(`/api/descuentos/${id}/estado?activo=${!estadoActual}`, { method: 'PATCH' });
            showAlert(`Descuento ${estadoActual ? 'deshabilitado' : 'habilitado'} correctamente.`);
            await cargarDescuentos();
        } catch (err) {
            showAlert(err.message || 'No se pudo cambiar el estado.', 'err');
        }
    };

    btnGuardar?.addEventListener('click', async () => {
        const nombre = inpNombre.value.trim();
        const pct = parseFloat(inpPct.value);
        if (!nombre) {
            showAlert('Ingresa el nombre del descuento.', 'err');
            return;
        }
        if (Number.isNaN(pct) || pct < 0 || pct > 100) {
            showAlert('El porcentaje debe estar entre 0 y 100.', 'err');
            return;
        }
        const idRaw = inpId.value;
        const body = {
            nombre,
            porcentaje: pct,
            estado: idRaw ? (selEstado.value === 'true') : true
        };

        await window.withLoading(btnGuardar, async () => {
            try {
                if (idRaw) {
                    await api(`/api/descuentos/${idRaw}`, { method: 'PUT', body: JSON.stringify(body) });
                    showAlert('Descuento actualizado correctamente.');
                } else {
                    await api('/api/descuentos', { method: 'POST', body: JSON.stringify(body) });
                    showAlert('Descuento registrado correctamente.');
                }
                cerrarModal();
                await cargarDescuentos();
            } catch (err) {
                showAlert(err.message || 'Error al guardar el descuento.', 'err');
            }
        }, 'Guardando...');
    });

    const aplicarDebounced = typeof window.debounce === 'function'
        ? window.debounce(() => aplicarFiltros(true), 250)
        : () => aplicarFiltros(true);

    searchInput?.addEventListener('input', aplicarDebounced);
    filterEstado?.addEventListener('change', () => aplicarFiltros(true));
    filterPctMin?.addEventListener('input', aplicarDebounced);
    filterPctMax?.addEventListener('input', aplicarDebounced);
    btnLimpiar?.addEventListener('click', () => {
        if (searchInput) searchInput.value = '';
        if (filterEstado) filterEstado.value = '';
        if (filterPctMin) filterPctMin.value = '';
        if (filterPctMax) filterPctMax.value = '';
        aplicarFiltros(true);
    });

    cargarDescuentos();
})();
