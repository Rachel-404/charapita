// include.js - Header, Sidebar, Navegación Global, Sesión Real, Inactividad (15 min), RBAC y Utilidades

window.cajaAbiertaGlobal = false;

window.obtenerBasePath = function () {
    const scriptEl = document.querySelector('script[src*="include.js"]');
    if (scriptEl) {
        const src = scriptEl.getAttribute('src') || '';
        const calc = src.replace(/js\/include\.js(\?.*)?$/, '');
        if (calc !== '') return calc;
    }
    const subcarpetas = ['ventas', 'caja', 'clientes', 'pedidos', 'inventario', 'reporte', 'dashboard', 'seguridad'];
    const partes = window.location.pathname.replace(/\\/g, '/').split('/').filter(Boolean);
    if (partes.length >= 2) {
        const carpetaPadre = partes[partes.length - 2].toLowerCase();
        if (subcarpetas.includes(carpetaPadre)) return '../';
    }
    return '';
};

window.irA = function (rutaDesdeRaiz) {
    if (!rutaDesdeRaiz) return;
    const basePath = window.obtenerBasePath();
    const rutaLimpia = String(rutaDesdeRaiz).replace(/^(\.\.\/)+/, '').replace(/^\/+/, '');
    const destino = basePath + rutaLimpia;
    if (rutaLimpia === 'login.html' || rutaLimpia === 'index.html') {
        window.top.location.href = destino;
    } else {
        window.location.href = destino;
    }
};

window.debounce = function (fn, delay = 300) {
    let timer;
    return function (...args) {
        clearTimeout(timer);
        timer = setTimeout(() => fn.apply(this, args), delay);
    };
};

window.paginarLista = function (lista, paginaActual = 1, porPagina = 8) {
    const total = Array.isArray(lista) ? lista.length : 0;
    const totalPaginas = Math.max(1, Math.ceil(total / porPagina));
    const pagina = Math.min(Math.max(1, paginaActual), totalPaginas);
    const inicio = (pagina - 1) * porPagina;
    return { items: (lista || []).slice(inicio, inicio + porPagina), pagina, totalPaginas, total };
};

window.renderPaginacion = function (containerId, pagina, totalPaginas, totalRegistros, onPageChange) {
    const el = document.getElementById(containerId);
    if (!el) return;
    if (totalRegistros === 0) {
        el.innerHTML = '';
        return;
    }
    el.innerHTML = `
        <span class="pagination-info">Mostrando página <strong>${pagina}</strong> de <strong>${totalPaginas}</strong> (${totalRegistros} registros)</span>
        <div class="pagination-btns">
            <button type="button" class="btn-page" data-dir="prev" ${pagina <= 1 ? 'disabled' : ''}>&laquo; Anterior</button>
            <button type="button" class="btn-page" data-dir="next" ${pagina >= totalPaginas ? 'disabled' : ''}>Siguiente &raquo;</button>
        </div>
    `;
    const prev = el.querySelector('[data-dir="prev"]');
    const next = el.querySelector('[data-dir="next"]');
    if (prev) prev.addEventListener('click', () => { if (pagina > 1) onPageChange(pagina - 1); });
    if (next) next.addEventListener('click', () => { if (pagina < totalPaginas) onPageChange(pagina + 1); });
};

// Asegurar utilidades globales disponibles incluso si algún entorno carga include.js aislado
if (typeof window.getUsuarioActual !== 'function') {
    window.getUsuarioActual = function () {
        try {
            const raw = localStorage.getItem('user');
            return raw ? JSON.parse(raw) : null;
        } catch (e) {
            return null;
        }
    };
}
if (typeof window.limpiarSesionLocal !== 'function') {
    window.limpiarSesionLocal = function () {
        localStorage.removeItem('user');
        localStorage.removeItem('lastActivityAt');
    };
}
if (typeof window.apiFetch !== 'function') {
    window.apiFetch = async function (url, options = {}) {
        const headers = Object.assign({}, options.headers || {});
        let body = options.body;
        if (body && typeof body === 'object' && !(body instanceof FormData)) {
            headers['Content-Type'] = headers['Content-Type'] || 'application/json';
            body = JSON.stringify(body);
        } else if (typeof body === 'string' && !headers['Content-Type']) {
            headers['Content-Type'] = 'application/json';
        }
        const res = await fetch(url, { method: options.method || 'GET', headers, body, credentials: 'include' });
        const ct = res.headers.get('content-type') || '';
        const payload = res.status !== 204 ? (ct.includes('application/json') ? await res.json().catch(() => null) : await res.text().catch(() => null)) : null;
        if (res.status === 401) {
            window.limpiarSesionLocal();
            window.top.location.href = window.obtenerBasePath() + 'login.html';
            throw new Error((payload && payload.message) || 'No autenticado o sesión expirada.');
        }
        if (res.status === 403) {
            throw new Error((payload && payload.message) || 'Acceso denegado: no tienes permisos para esta acción.');
        }
        if (!res.ok) {
            throw new Error((payload && payload.message) || (typeof payload === 'string' && payload) || `Error HTTP ${res.status}`);
        }
        return payload;
    };
}
if (typeof window.withLoading !== 'function') {
    window.withLoading = async function (btn, fn, loadingText = 'Procesando...') {
        if (!btn) return fn();
        if (btn.disabled) return;
        const orig = btn.innerHTML;
        btn.disabled = true;
        btn.innerHTML = `<i class="fa-solid fa-spinner fa-spin"></i> ${loadingText}`;
        try { return await fn(); } finally { btn.disabled = false; btn.innerHTML = orig; }
    };
}
if (typeof window.escHtml !== 'function') {
    window.escHtml = function (str) {
        const d = document.createElement('div');
        d.textContent = str == null ? '' : String(str);
        return d.innerHTML;
    };
}

(function () {
    const INACTIVIDAD_MS = 15 * 60 * 1000;

    const RBAC_RUTAS = {
        ADMINISTRADOR: [
            'estrategico.html',
            'pos.html', 'ventas-historial.html', 'descuentos.html',
            'nuevo-pedido.html', 'gestion-pedidos.html', 'logistica.html',
            'productos.html', 'mermas.html',
            'clientes.html',
            'abrir-caja.html', 'cerrar-caja.html', 'caja-historial.html',
            'reportes.html',
            'perfil.html', 'accesos.html', 'seguridad-historial.html', 'catalogos.html'
        ],
        SUPERVISOR: [
            'estrategico.html',
            'pos.html', 'ventas-historial.html', 'descuentos.html',
            'nuevo-pedido.html', 'gestion-pedidos.html', 'logistica.html',
            'productos.html', 'mermas.html',
            'clientes.html',
            'abrir-caja.html', 'cerrar-caja.html', 'caja-historial.html'
        ],
        CAJERO: [
            'pos.html',
            'nuevo-pedido.html', 'gestion-pedidos.html',
            'productos.html',
            'clientes.html',
            'abrir-caja.html', 'cerrar-caja.html', 'caja-historial.html'
        ],
        VENDEDOR: [
            'pos.html',
            'nuevo-pedido.html', 'gestion-pedidos.html',
            'productos.html',
            'clientes.html',
            'abrir-caja.html', 'cerrar-caja.html'
        ],
        ALMACENERO: [
            'estrategico.html',
            'productos.html', 'mermas.html',
            'gestion-pedidos.html', 'logistica.html'
        ],
        CONTADOR: [
            'estrategico.html',
            'caja-historial.html', 'ventas-historial.html', 'productos.html'
        ]
    };

    const RBAC_HOME = {
        ADMINISTRADOR: 'dashboard/estrategico.html',
        SUPERVISOR: 'dashboard/estrategico.html',
        CAJERO: 'ventas/pos.html',
        VENDEDOR: 'ventas/pos.html',
        ALMACENERO: 'inventario/productos.html',
        CONTADOR: 'dashboard/estrategico.html'
    };

    const RUTA_POR_ARCHIVO = {
        'estrategico.html': 'dashboard/estrategico.html',
        'pos.html': 'ventas/pos.html',
        'ventas-historial.html': 'ventas/ventas-historial.html',
        'descuentos.html': 'ventas/descuentos.html',
        'nuevo-pedido.html': 'Pedidos/nuevo-pedido.html',
        'gestion-pedidos.html': 'Pedidos/gestion-pedidos.html',
        'logistica.html': 'Pedidos/logistica.html',
        'productos.html': 'inventario/productos.html',
        'mermas.html': 'inventario/mermas.html',
        'clientes.html': 'clientes/clientes.html',
        'abrir-caja.html': 'caja/abrir-caja.html',
        'cerrar-caja.html': 'caja/cerrar-caja.html',
        'caja-historial.html': 'caja/caja-historial.html',
        'reportes.html': 'reporte/reportes.html',
        'perfil.html': 'seguridad/perfil.html',
        'accesos.html': 'seguridad/accesos.html',
        'seguridad-historial.html': 'seguridad/seguridad-historial.html',
        'catalogos.html': 'seguridad/catalogos.html'
    };

    async function cerrarSesionReal(basePath, porInactividad = false) {
        try {
            await fetch('/api/usuarios/logout', { method: 'POST', credentials: 'include' });
        } catch (e) {}
        localStorage.removeItem('user');
        localStorage.removeItem('lastActivityAt');
        if (porInactividad) {
            alert('Tu sesión ha finalizado tras 15 minutos de inactividad.');
        }
        window.top.location.href = basePath + 'login.html';
    }

    async function verificarSesionServidor(basePath) {
        try {
            const user = await window.apiFetch('/api/usuarios/me');
            const rolNombre = (user?.rol?.nombre || '').trim().toUpperCase();
            if (!user || !rolNombre) throw new Error('Sesión inválida');
            const sesion = {
                idusuario: user.idusuario,
                dni: user.dni,
                nombre: user.nombre,
                apellido: user.apellido,
                nombreCompleto: `${user.nombre || ''} ${user.apellido || ''}`.trim(),
                correo: user.correo,
                rol: rolNombre
            };
            localStorage.setItem('user', JSON.stringify(sesion));
            localStorage.setItem('lastActivityAt', String(Date.now()));
            return sesion;
        } catch (e) {
            localStorage.removeItem('user');
            localStorage.removeItem('lastActivityAt');
            window.top.location.href = basePath + 'login.html';
            return null;
        }
    }

    function iniciarMonitorInactividad(basePath) {
        let timer = null;
        let lastSaved = Date.now();

        const resetTimer = () => {
            clearTimeout(timer);
            const now = Date.now();
            if (now - lastSaved > 3000) {
                localStorage.setItem('lastActivityAt', String(now));
                lastSaved = now;
            }
            timer = setTimeout(() => cerrarSesionReal(basePath, true), INACTIVIDAD_MS);
        };

        ['mousemove', 'keydown', 'click', 'scroll', 'touchstart'].forEach(ev => {
            document.addEventListener(ev, resetTimer, { passive: true });
        });
        resetTimer();
    }

    function validarAccesoUrl(rol, basePath) {
        const rolUpper = (rol || '').toUpperCase();
        const permitidas = RBAC_RUTAS[rolUpper] || [];
        const currentFile = window.location.pathname.split('/').pop() || 'estrategico.html';

        if (!permitidas.includes(currentFile)) {
            const destino = RBAC_HOME[rolUpper] || RUTA_POR_ARCHIVO[permitidas[0]] || 'login.html';
            window.location.href = basePath + destino;
            return false;
        }
        return true;
    }

    function aplicarRbacSidebarYHeader(shell, rol, basePath) {
        const rolUpper = (rol || '').toUpperCase();
        const permitidas = RBAC_RUTAS[rolUpper] || [];

        shell.querySelectorAll('.sidebar-section').forEach(section => {
            let visibles = 0;
            section.querySelectorAll('.sidebar-link').forEach(link => {
                const hrefFile = (link.getAttribute('href') || '').split('/').pop();
                if (!permitidas.includes(hrefFile)) {
                    link.style.display = 'none';
                } else {
                    visibles++;
                }
            });
            if (visibles === 0) section.style.display = 'none';
        });

        const logoLink = shell.querySelector('.header-logo-link');
        if (logoLink) {
            logoLink.setAttribute('href', basePath + (RBAC_HOME[rolUpper] || 'login.html'));
        }

        const puedeCaja = permitidas.includes('abrir-caja.html') || permitidas.includes('cerrar-caja.html');
        const cajaContainer = document.getElementById('header-caja-container');
        const btnGestion = document.getElementById('btn-gestion-caja');
        if (!puedeCaja) {
            if (cajaContainer) cajaContainer.style.display = 'none';
            if (btnGestion) btnGestion.style.display = 'none';
        }
        const btnPerfil = document.getElementById('btn-header-perfil');
        if (btnPerfil && !permitidas.includes('perfil.html')) {
            btnPerfil.style.display = 'none';
        }
    }

    async function cargarFragmento(url) {
        const res = await fetch(url, { credentials: 'include' });
        if (!res.ok) throw new Error('HTTP ' + res.status);
        return await res.text();
    }

    window.refrescarEstadoCajaHeader = async function (idusuario) {
        const icon = document.getElementById('header-caja-icon');
        const title = document.getElementById('header-caja-title');
        const msg = document.getElementById('header-caja-msg');
        const btnGestion = document.getElementById('btn-gestion-caja');
        const basePath = window.obtenerBasePath();

        try {
            const res = await fetch(`/api/caja/movimientos/activo/${idusuario}?operativo=true`, { credentials: 'include' });
            window.cajaAbiertaGlobal = res.ok;
        } catch (e) {
            window.cajaAbiertaGlobal = false;
        }

        if (!icon || !title || !msg) return;
        if (window.cajaAbiertaGlobal) {
            icon.className = 'fa-solid fa-lock-open';
            icon.style.color = '#4CAF50';
            title.textContent = 'Caja Abierta';
            msg.textContent = 'Turno activo';
            if (btnGestion) btnGestion.setAttribute('href', basePath + 'caja/cerrar-caja.html');
        } else {
            icon.className = 'fa-solid fa-lock';
            icon.style.color = '#FF9800';
            title.textContent = 'Caja Cerrada';
            msg.textContent = 'Requiere apertura';
            if (btnGestion) btnGestion.setAttribute('href', basePath + 'caja/abrir-caja.html');
        }
    };

    document.addEventListener('DOMContentLoaded', async () => {
        const basePath = window.obtenerBasePath();
        const lastAtRaw = localStorage.getItem('lastActivityAt');
        if (lastAtRaw && (Date.now() - Number(lastAtRaw) > INACTIVIDAD_MS)) {
            await cerrarSesionReal(basePath, true);
            return;
        }
        const usuario = await verificarSesionServidor(basePath);
        if (!usuario) return;

        iniciarMonitorInactividad(basePath);
        if (!validarAccesoUrl(usuario.rol, basePath)) return;

        if (window.self !== window.top) return;

        const [headerHtml, menuHtml] = await Promise.all([
            cargarFragmento(basePath + 'include/header.html'),
            cargarFragmento(basePath + 'include/menu.html')
        ]);

        const shell = document.createElement('div');
        shell.className = 'app-shell';

        const headerWrapper = document.createElement('div');
        headerWrapper.innerHTML = headerHtml;
        const headerEl = headerWrapper.querySelector('header') || headerWrapper.firstElementChild;

        const appBody = document.createElement('div');
        appBody.className = 'app-body';

        const menuWrapper = document.createElement('div');
        menuWrapper.innerHTML = menuHtml;
        const sidebarEl = menuWrapper.querySelector('aside') || menuWrapper.firstElementChild;

        const mainContent = document.createElement('main');
        mainContent.className = 'app-main-content';

        const pathLower = window.location.pathname.toLowerCase();
        if (pathLower.endsWith('pos.html') || pathLower.endsWith('reportes.html')) {
            mainContent.classList.add('no-padding');
        }

        while (document.body.firstChild) {
            mainContent.appendChild(document.body.firstChild);
        }

        document.body.classList.add('has-app-shell');
        if (headerEl) shell.appendChild(headerEl);
        if (sidebarEl) appBody.appendChild(sidebarEl);
        appBody.appendChild(mainContent);
        shell.appendChild(appBody);
        document.body.appendChild(shell);

        shell.querySelectorAll('.main-header img[src], .main-header a[href], .main-header a[data-route], .app-sidebar a[href], .app-sidebar a[data-route]').forEach(el => {
            const attr = el.tagName === 'IMG' ? 'src' : 'href';
            const route = el.getAttribute('data-route') || el.getAttribute(attr);
            if (route && route !== '#' && !route.startsWith('http') && !route.startsWith('data:')) {
                el.setAttribute(attr, basePath + route.replace(/^(\.\.\/)+/, '').replace(/^\/+/, ''));
            }
        });

        aplicarRbacSidebarYHeader(shell, usuario.rol, basePath);

        const currentFile = window.location.pathname.split('/').pop() || 'estrategico.html';
        shell.querySelectorAll('.sidebar-link').forEach(link => {
            const hrefFile = (link.getAttribute('data-route') || link.getAttribute('href') || '').split('/').pop();
            if (hrefFile === currentFile) link.classList.add('active');
        });

        const nameEl = document.getElementById('header-user-name');
        const roleEl = document.getElementById('header-user-role');
        if (nameEl) nameEl.textContent = usuario.nombreCompleto || usuario.correo;
        if (roleEl) roleEl.textContent = usuario.rol;

        const actualizarFecha = () => {
            const dtEl = document.getElementById('header-datetime');
            if (!dtEl) return;
            const now = new Date();
            dtEl.textContent = now.toLocaleDateString('es-PE', {
                year: 'numeric', month: '2-digit', day: '2-digit',
                hour: '2-digit', minute: '2-digit', second: '2-digit'
            });
        };
        actualizarFecha();
        setInterval(actualizarFecha, 1000);

        await window.refrescarEstadoCajaHeader(usuario.idusuario);
        const cajaContainer = document.getElementById('header-caja-container');
        if (cajaContainer) {
            cajaContainer.title = 'Ir a gestión de caja';
            cajaContainer.addEventListener('click', () => {
                window.irA(window.cajaAbiertaGlobal ? 'caja/cerrar-caja.html' : 'caja/abrir-caja.html');
            });
        }

        const btnToggle = document.getElementById('btn-toggle-menu');
        const sidebar = document.getElementById('app-sidebar');
        if (btnToggle && sidebar) {
            btnToggle.addEventListener('click', () => sidebar.classList.toggle('collapsed'));
        }

        const btnLogout = document.getElementById('btn-logout');
        if (btnLogout) {
            btnLogout.addEventListener('click', () => cerrarSesionReal(basePath, false));
        }
    });
})();
