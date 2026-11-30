// api.js - Cliente HTTP centralizado con manejo de sesión (cookies), 401/403 y estado de carga
(function () {
    'use strict';

    function calcBasePath() {
        if (typeof window.obtenerBasePath === 'function') {
            return window.obtenerBasePath();
        }
        const subcarpetas = ['ventas', 'caja', 'clientes', 'pedidos', 'inventario', 'reporte', 'dashboard', 'seguridad'];
        const partes = window.location.pathname.replace(/\\/g, '/').split('/').filter(Boolean);
        if (partes.length >= 2 && subcarpetas.includes(partes[partes.length - 2].toLowerCase())) {
            return '../';
        }
        return '';
    }

    window.getUsuarioActual = function () {
        try {
            const raw = localStorage.getItem('user');
            return raw ? JSON.parse(raw) : null;
        } catch (e) {
            return null;
        }
    };

    window.limpiarSesionLocal = function () {
        localStorage.removeItem('user');
        localStorage.removeItem('lastActivityAt');
    };

    window.apiFetch = async function (url, options = {}) {
        const headers = Object.assign({}, options.headers || {});
        let body = options.body;

        if (body && typeof body === 'object' && !(body instanceof FormData)) {
            if (!headers['Content-Type']) {
                headers['Content-Type'] = 'application/json';
            }
            body = JSON.stringify(body);
        } else if (typeof body === 'string' && !headers['Content-Type']) {
            headers['Content-Type'] = 'application/json';
        }

        const res = await fetch(url, {
            method: options.method || 'GET',
            headers,
            body,
            credentials: 'include'
        });

        const contentType = res.headers.get('content-type') || '';
        let payload = null;
        if (res.status !== 204) {
            if (contentType.includes('application/json')) {
                try { payload = await res.json(); } catch (e) { payload = null; }
            } else {
                try { payload = await res.text(); } catch (e) { payload = null; }
            }
        }

        if (res.status === 401) {
            const enLogin = window.location.pathname.toLowerCase().endsWith('login.html');
            if (!enLogin) {
                window.limpiarSesionLocal();
                alert('Tu sesión ha expirado o no estás autenticado. Inicia sesión nuevamente.');
                window.top.location.href = calcBasePath() + 'login.html';
            }
            const msg401 = (payload && payload.message) ? payload.message : 'No autenticado o sesión expirada.';
            throw new Error(msg401);
        }

        if (res.status === 403) {
            const msg403 = (payload && payload.message) ? payload.message : 'Acceso denegado: no tienes permisos para esta acción.';
            throw new Error(msg403);
        }

        if (!res.ok) {
            const msgErr = (payload && typeof payload === 'object' && payload.message)
                ? payload.message
                : (typeof payload === 'string' && payload.trim() ? payload : `Error HTTP ${res.status}`);
            throw new Error(msgErr);
        }

        return payload;
    };

    window.withLoading = async function (btn, fn, loadingText = 'Procesando...') {
        if (!btn) return fn();
        if (btn.disabled) return;
        const originalHtml = btn.innerHTML;
        btn.disabled = true;
        btn.innerHTML = `<i class="fa-solid fa-spinner fa-spin"></i> ${loadingText}`;
        try {
            return await fn();
        } finally {
            btn.disabled = false;
            btn.innerHTML = originalHtml;
        }
    };

    window.escHtml = function (str) {
        const div = document.createElement('div');
        div.textContent = str == null ? '' : String(str);
        return div.innerHTML;
    };
})();
