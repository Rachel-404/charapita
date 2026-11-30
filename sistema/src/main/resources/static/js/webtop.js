// =========================================================================
// WEBTOP.JS — Motor del Escritorio Web
// Carnes y Ahumados Charapita SAC
// =========================================================================


// ---------------------------------------------------------------------------
// 0. GESTIÓN DE TEMA — se ejecuta ANTES del DOMContentLoaded
//    para evitar parpadeo (flash of unstyled content)
// ---------------------------------------------------------------------------

/**
 * Aplica el tema al atributo data-theme del <body> y lo persiste.
 * @param {string} theme - 'corporativo' | 'dark' | 'light'
 */
function applyTheme(theme) {
    const valid = ['corporativo', 'dark', 'light'];
    if (!valid.includes(theme)) theme = 'corporativo';
    document.body.setAttribute('data-theme', theme);
    localStorage.setItem('webtop-theme', theme);

    // Sincronizar el select si ya existe en el DOM
    const sel = document.getElementById('theme-select');
    if (sel) sel.value = theme;
}

/**
 * Lee el tema guardado y lo aplica inmediatamente.
 * También enlaza el evento change del selector de tema.
 */
function initTheme() {
    const saved = localStorage.getItem('webtop-theme') || 'corporativo';
    applyTheme(saved);

    // El selector puede no existir aún si se llama antes del DOMContentLoaded;
    // el evento change se enlaza de forma segura al final de DOMContentLoaded.
}

// Aplicar tema inmediatamente para evitar flash
initTheme();


// Contiene TODA la lógica del escritorio:
//   - Definición completa de los 19 módulos
//   - Renderizado de íconos filtrado por rol
//   - Gestión de ventanas (crear, minimizar, maximizar, cerrar, arrastrar)
//   - Lógica de usuario (carga desde localStorage, verificación de caja)
//   - Taskbar unificada inferior (reloj, estado de caja, logout)
//   - Menú contextual del escritorio
// =========================================================================


// ---------------------------------------------------------------------------
// 1. DEFINICIÓN COMPLETA DE MÓDULOS (19 módulos — ninguno omitido)
// ---------------------------------------------------------------------------
//
// Propiedades:
//   title      : Nombre que aparece en el ícono y en la barra de título de la ventana
//   url        : Ruta del iframe que se carga dentro de la ventana
//   id         : ID único del elemento DOM de la ventana
//   icon       : Clase de FontAwesome para el ícono
//   colorClass : Clase CSS que define el color de fondo del ícono (.icon-green, etc.)
//   adminOnly  : Si es true, solo se muestra cuando el rol es ADMINISTRADOR

const DESKTOP_MODULES = [
    { title: 'Productos', url: 'inventario/productos.html', id: 'win-inventario-productos', icon: 'fa-solid fa-box-open', colorClass: 'icon-green', adminOnly: false },
    { title: 'Mermas', url: 'inventario/mermas.html', id: 'win-inventario-mermas', icon: 'fa-solid fa-trash-can', colorClass: 'icon-green', adminOnly: false },
    { title: 'Clientes', url: 'clientes/clientes.html', id: 'win-clientes-clientes', icon: 'fa-solid fa-users', colorClass: 'icon-blue', adminOnly: false },
    { title: 'Abrir Caja', url: 'caja/abrir-caja.html', id: 'win-caja-abrir', icon: 'fa-solid fa-cash-register', colorClass: 'icon-orange', adminOnly: false },
    { title: 'Cerrar Caja', url: 'caja/cerrar-caja.html', id: 'win-caja-cerrar', icon: 'fa-solid fa-lock', colorClass: 'icon-orange', adminOnly: false },
    { title: 'Historial Caja', url: 'caja/caja-historial.html', id: 'win-caja-historial', icon: 'fa-solid fa-list-check', colorClass: 'icon-orange', adminOnly: false },
    { title: 'Punto de Venta', url: 'ventas/pos.html', id: 'win-ventas-pos', icon: 'fa-solid fa-cart-shopping', colorClass: 'icon-crimson', adminOnly: false },
    { title: 'Hist. Ventas', url: 'ventas/ventas-historial.html', id: 'win-ventas-historial', icon: 'fa-solid fa-receipt', colorClass: 'icon-crimson', adminOnly: false },
    { title: 'Descuentos', url: 'ventas/descuentos.html', id: 'win-ventas-descuentos', icon: 'fa-solid fa-tag', colorClass: 'icon-crimson', adminOnly: false },
    { title: 'Nuevo Pedido', url: 'Pedidos/nuevo-pedido.html', id: 'win-pedidos-nuevo', icon: 'fa-solid fa-plus', colorClass: 'icon-purple', adminOnly: false },
    { title: 'Gestión Pedidos', url: 'Pedidos/gestion-pedidos.html', id: 'win-pedidos-gestion', icon: 'fa-solid fa-boxes-packing', colorClass: 'icon-purple', adminOnly: false },
    { title: 'Logística', url: 'Pedidos/logistica.html', id: 'win-pedidos-logistica', icon: 'fa-solid fa-truck-fast', colorClass: 'icon-purple', adminOnly: false },
    { title: 'Config. Perfil', url: 'seguridad/perfil.html', id: 'win-seguridad-perfil', icon: 'fa-solid fa-user-gear', colorClass: 'icon-slate', adminOnly: true },
    { title: 'Asignar Accesos', url: 'seguridad/accesos.html', id: 'win-seguridad-accesos', icon: 'fa-solid fa-shield-halved', colorClass: 'icon-slate', adminOnly: true },
    { title: 'Hist. Seguridad', url: 'seguridad/seguridad-historial.html', id: 'win-seguridad-historial', icon: 'fa-solid fa-clock-rotate-left', colorClass: 'icon-slate', adminOnly: true },
    { title: 'C-Level Dashboard', url: 'dashboard/estrategico.html', id: 'win-dashboard-estrategico', icon: 'fa-solid fa-chart-line', colorClass: 'icon-gold', adminOnly: false },
    { title: 'Reportes', url: 'reporte/reportes.html', id: 'win-reportes-analiticas', icon: 'fa-solid fa-chart-pie', colorClass: 'icon-gold', adminOnly: false }
];

const WEBTOP_RBAC = {
    ADMINISTRADOR: null,
    SUPERVISOR: ['estrategico.html','pos.html','ventas-historial.html','descuentos.html','nuevo-pedido.html','gestion-pedidos.html','productos.html','mermas.html','clientes.html','abrir-caja.html','cerrar-caja.html','caja-historial.html','reportes.html'],
    CAJERO: ['pos.html','ventas-historial.html','clientes.html','abrir-caja.html','cerrar-caja.html','caja-historial.html'],
    VENDEDOR: ['pos.html','ventas-historial.html','clientes.html','nuevo-pedido.html','gestion-pedidos.html'],
    ALMACENERO: ['productos.html','mermas.html','gestion-pedidos.html','logistica.html'],
    CONTADOR: ['estrategico.html','reportes.html','caja-historial.html','ventas-historial.html']
};


// ---------------------------------------------------------------------------
// 2. ESTADO GLOBAL
// ---------------------------------------------------------------------------
let highestZIndex     = 100;
let activeWindowId    = null;
window.cajaAbiertaGlobal = false;


// Helpers para persistencia de pestañas abiertas
function saveOpenWindow(titulo, url, idVentana, iconClass) {
    let windows = JSON.parse(sessionStorage.getItem('openWindows') || '[]');
    windows = windows.filter(w => w.idVentana !== idVentana);
    windows.push({ titulo, url, idVentana, iconClass });
    sessionStorage.setItem('openWindows', JSON.stringify(windows));
}
function removeOpenWindow(idVentana) {
    let windows = JSON.parse(sessionStorage.getItem('openWindows') || '[]');
    windows = windows.filter(w => w.idVentana !== idVentana);
    sessionStorage.setItem('openWindows', JSON.stringify(windows));
}

// ---------------------------------------------------------------------------
// 3. PUNTO DE ENTRADA — se ejecuta cuando el DOM está listo
// ---------------------------------------------------------------------------
document.addEventListener('DOMContentLoaded', async () => {
    let usuario = null;
    try {
        const res = await fetch('/api/usuarios/me', { credentials: 'include' });
        if (!res.ok) throw new Error('401');
        const u = await res.json();
        const rolNombre = (u?.rol?.nombre || '').trim().toUpperCase();
        usuario = {
            idusuario: u.idusuario,
            nombreCompleto: `${u.nombre || ''} ${u.apellido || ''}`.trim(),
            rol: rolNombre
        };
        localStorage.setItem('user', JSON.stringify(usuario));
    } catch (e) {
        localStorage.removeItem('user');
        localStorage.removeItem('lastActivityAt');
        window.location.href = 'login.html';
        return;
    }

    const rol = (usuario.rol || 'VENDEDOR').toUpperCase();
    const isAdmin = (rol === 'ADMINISTRADOR');

    const elName = document.getElementById('tb-user-name');
    const elRole = document.getElementById('tb-user-role');
    if (elName) elName.textContent = usuario.nombreCompleto || 'Usuario';
    if (elRole) elRole.textContent = usuario.rol;

    const cajaContainer = document.getElementById('tb-caja-container');
    const gestionBtn    = document.getElementById('tb-gestion-caja');

    const puedeVerCaja = (rol === 'ADMINISTRADOR' || rol === 'SUPERVISOR' || rol === 'CAJERO' || rol === 'VENDEDOR');
    if (puedeVerCaja) {
        if (cajaContainer) {
            cajaContainer.style.display = 'flex';
            cajaContainer.addEventListener('click', () => window.abrirVentanaCaja());
        }
        if (gestionBtn) gestionBtn.style.display = 'inline-flex';
        await verificarCaja(usuario.idusuario);
    }

    renderDesktopIcons(usuario, isAdmin);
    initClock();

    const btnLogout = document.getElementById('tb-logout');
    if (btnLogout) {
        btnLogout.addEventListener('click', () => logout());
    }

    // 3.6 Selector de tema — enlazar evento y sincronizar valor inicial
    const themeSelect = document.getElementById('theme-select');
    if (themeSelect) {
        // Sincronizar el select con el tema actualmente aplicado
        themeSelect.value = localStorage.getItem('webtop-theme') || 'corporativo';
        themeSelect.addEventListener('change', () => {
            applyTheme(themeSelect.value);
        });
    }

    // 3.7 Menú contextual (clic derecho en el escritorio)
    const desktopEl = document.getElementById('desktop');
    if (desktopEl) {
        desktopEl.addEventListener('contextmenu', (e) => {
            e.preventDefault();
            openContextMenu(e.clientX, e.clientY);
        });
    }

    // Cerrar menú contextual al hacer clic en cualquier otro lugar
    document.addEventListener('click', () => closeContextMenu());

    // 3.8 Restaurar ventanas abiertas previamente
    const savedWindows = JSON.parse(sessionStorage.getItem('openWindows') || '[]');
    savedWindows.forEach(w => {
        window.crearVentana(w.titulo, w.url, w.idVentana, w.iconClass);
    });
});



async function verificarCaja(idusuario) {
    try {
        const res = await fetch(`/api/caja/movimientos/activo/${idusuario}`, { credentials: 'include' });
        window.cajaAbiertaGlobal = res.ok;
    } catch (e) {
        window.cajaAbiertaGlobal = false;
    }

    const icon  = document.getElementById('tb-caja-icon');
    const title = document.getElementById('tb-caja-title');
    const msg   = document.getElementById('tb-caja-msg');

    if (window.cajaAbiertaGlobal) {
        if (icon)  { icon.className = 'fa-solid fa-lock-open'; icon.style.color = '#4CAF50'; }
        if (title) title.textContent = 'Caja Abierta';
        if (msg)   msg.textContent   = 'Turno activo';
    } else {
        if (icon)  { icon.className = 'fa-solid fa-lock'; icon.style.color = '#FF9800'; }
        if (title) title.textContent = 'Caja Cerrada';
        if (msg)   msg.textContent   = 'Requiere apertura';
    }
}

async function logout() {
    try { await fetch('/api/usuarios/logout', { method: 'POST', credentials: 'include' }); } catch (e) {}
    localStorage.removeItem('user');
    localStorage.removeItem('lastActivityAt');
    window.location.href = 'login.html';
}


// ---------------------------------------------------------------------------
// 6. RELOJ EN TIEMPO REAL
// ---------------------------------------------------------------------------
function initClock() {
    function update() {
        const now      = new Date();
        const timeEl   = document.getElementById('tb-clock-time');
        const dateEl   = document.getElementById('tb-clock-date');
        const datetimeEl = document.getElementById('tb-datetime');

        const timeStr = now.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' });
        const dateStr = now.toLocaleDateString('es-PE',  { day: '2-digit', month: '2-digit', year: 'numeric' });

        if (timeEl)     timeEl.textContent     = timeStr;
        if (dateEl)     dateEl.textContent     = dateStr;
        if (datetimeEl) datetimeEl.textContent = `${dateStr} ${timeStr}`;
    }
    setInterval(update, 1000);
    update();
}


// ---------------------------------------------------------------------------
// 7. RENDERIZAR ÍCONOS DEL ESCRITORIO
// ---------------------------------------------------------------------------
function renderDesktopIcons(usuario, isAdmin) {
    const container = document.getElementById('desktop-icons');
    if (!container) return;

    container.innerHTML = '';

    const permitidas = WEBTOP_RBAC[(usuario.rol || '').toUpperCase()];

    DESKTOP_MODULES.forEach(mod => {
        if (mod.adminOnly && !isAdmin) return;
        const file = mod.url.split('/').pop();
        if (permitidas && !permitidas.includes(file)) return;

        const icon = document.createElement('div');
        icon.className = 'desktop-icon';
        icon.setAttribute('data-id', mod.id);
        icon.setAttribute('data-tooltip', mod.title);
        icon.title = mod.title;

        icon.innerHTML = `
            <div class="icon-img ${mod.colorClass}">
                <i class="${mod.icon}"></i>
            </div>
            <span class="icon-label">${mod.title}</span>
        `;

        // Doble clic → abrir ventana
        icon.addEventListener('dblclick', () => {
            crearVentana(mod.title, mod.url, mod.id, mod.icon);
        });

        // Un clic → seleccionar ícono (visual)
        icon.addEventListener('click', (e) => {
            e.stopPropagation();
            document.querySelectorAll('.desktop-icon.selected')
                    .forEach(el => el.classList.remove('selected'));
            icon.classList.add('selected');
        });

        container.appendChild(icon);
    });

    // Deseleccionar al hacer clic en el fondo del escritorio
    document.getElementById('desktop').addEventListener('click', (e) => {
        if (e.target.id === 'desktop' || e.target.id === 'desktop-icons') {
            document.querySelectorAll('.desktop-icon.selected')
                    .forEach(el => el.classList.remove('selected'));
        }
    });
}


// ---------------------------------------------------------------------------
// 8. CREAR VENTANA FLOTANTE
// ---------------------------------------------------------------------------

/**
 * Crea una nueva ventana con iframe o trae al frente la ya existente.
 * Es una función global para que otros módulos puedan llamarla.
 *
 * @param {string} titulo     - Título visible de la ventana
 * @param {string} url        - URL que se carga en el iframe
 * @param {string} idVentana  - ID único del elemento DOM de la ventana
 * @param {string} [iconClass]- Clase FontAwesome del ícono (opcional)
 */
window.crearVentana = function(titulo, url, idVentana, iconClass) {

    // Si la ventana ya existe: restaurar o traer al frente
    const existing = document.getElementById(idVentana);
    if (existing) {
        if (existing.classList.contains('minimized')) {
            existing.classList.remove('minimized');
        }
        bringToFront(existing);
        return;
    }

    // Calcular posición en cascada
    const openCount  = document.querySelectorAll('.window').length;
    const cascade    = (openCount % 8) * 28;
    const initialTop = 40 + cascade;
    const initialLeft = 60 + cascade;

    // Crear elemento de ventana
    const win = document.createElement('div');
    win.className = 'window opening';
    win.id        = idVentana;
    win.style.top    = `${initialTop}px`;
    win.style.left   = `${initialLeft}px`;
    win.style.zIndex = ++highestZIndex;

    const headerIcon = iconClass
        ? `<i class="${iconClass} window-header-icon"></i>`
        : `<i class="fa-solid fa-window-maximize window-header-icon"></i>`;

    win.innerHTML = `
        <div class="window-header">
            <div class="window-header-left">
                ${headerIcon}
                <span class="window-title">${titulo}</span>
            </div>
            <div class="window-controls">
                <button class="btn-minimize" title="Minimizar">&#x2013;</button>
                <button class="btn-maximize" title="Maximizar / Restaurar">&#x25A1;</button>
                <button class="btn-close"    title="Cerrar">&#x2715;</button>
            </div>
        </div>
        <div class="window-body">
            <iframe src="${url}" loading="lazy" allowfullscreen></iframe>
        </div>
    `;

    document.getElementById('desktop').appendChild(win);

    // Quitar clase opening al terminar la animación
    setTimeout(() => win.classList.remove('opening'), 250);

    // Crear botón en la sección central de la taskbar
    const taskbarWindows = document.getElementById('taskbar-windows');
    const taskbarBtn     = document.createElement('button');
    taskbarBtn.className = 'taskbar-item active';
    taskbarBtn.setAttribute('data-target', idVentana);
    taskbarBtn.title     = titulo;

    if (iconClass) {
        taskbarBtn.innerHTML = `<i class="${iconClass}"></i><span>${titulo}</span>`;
    } else {
        taskbarBtn.innerHTML = `<span>${titulo}</span>`;
    }

    if (taskbarWindows) taskbarWindows.appendChild(taskbarBtn);

    // Enlazar todos los eventos de la ventana
    attachWindowEvents(win, taskbarBtn);
    bringToFront(win);
    
    // Guardar para persistencia al recargar
    saveOpenWindow(titulo, url, idVentana, iconClass);
};


// ---------------------------------------------------------------------------
// 9. EVENTOS DE UNA VENTANA (arrastre, minimizar, maximizar, cerrar, taskbar)
// ---------------------------------------------------------------------------
function attachWindowEvents(win, taskbarBtn) {
    const header      = win.querySelector('.window-header');
    const btnClose    = win.querySelector('.btn-close');
    const btnMaximize = win.querySelector('.btn-maximize');
    const btnMinimize = win.querySelector('.btn-minimize');

    // Traer al frente al hacer clic sobre la ventana
    win.addEventListener('mousedown', () => bringToFront(win));

    // ── Cerrar ───────────────────────────────────────────────────────────
    btnClose.addEventListener('click', () => {
        win.style.transition = 'opacity 0.15s ease, transform 0.15s ease';
        win.style.opacity    = '0';
        win.style.transform  = 'scale(0.88)';
        setTimeout(() => {
            win.remove();
            if (taskbarBtn) taskbarBtn.remove();
            removeOpenWindow(win.id);
        }, 160);
    });

    // ── Maximizar / Restaurar ────────────────────────────────────────────
    btnMaximize.addEventListener('click', () => {
        win.classList.toggle('maximized');
        bringToFront(win);
    });

    // Doble clic en header → maximizar / restaurar
    header.addEventListener('dblclick', () => {
        win.classList.toggle('maximized');
        bringToFront(win);
    });

    // ── Minimizar ────────────────────────────────────────────────────────
    btnMinimize.addEventListener('click', () => {
        win.classList.add('minimized');
        win.classList.remove('focused');
        if (taskbarBtn) taskbarBtn.classList.remove('active');
    });

    // ── Botón de la taskbar ──────────────────────────────────────────────
    if (taskbarBtn) {
        taskbarBtn.addEventListener('click', () => {
            if (win.classList.contains('minimized')) {
                // Restaurar minimizada
                win.classList.remove('minimized');
                bringToFront(win);
            } else if (parseInt(win.style.zIndex) === highestZIndex) {
                // Está en frente → minimizar
                win.classList.add('minimized');
                win.classList.remove('focused');
                taskbarBtn.classList.remove('active');
            } else {
                // Está detrás → traer al frente
                bringToFront(win);
            }
        });
    }

    // ── Arrastrar (Drag & Drop) ──────────────────────────────────────────
    let isDragging = false;
    let startX, startY, originLeft, originTop;

    header.addEventListener('mousedown', (e) => {
        if (win.classList.contains('maximized')) return;
        if (e.target.tagName === 'BUTTON') return; // No arrastrar si se presiona un botón

        isDragging = true;
        startX     = e.clientX;
        startY     = e.clientY;
        originLeft = win.offsetLeft;
        originTop  = win.offsetTop;
        e.preventDefault();
    });

    document.addEventListener('mousemove', (e) => {
        if (!isDragging) return;

        const desktopEl = document.getElementById('desktop');
        const deskW     = desktopEl ? desktopEl.offsetWidth  : window.innerWidth;
        const deskH     = desktopEl ? desktopEl.offsetHeight : window.innerHeight;

        const newLeft = originLeft + (e.clientX - startX);
        const newTop  = originTop  + (e.clientY - startY);

        // Limitar dentro del escritorio
        win.style.left = `${Math.max(-win.offsetWidth + 80, Math.min(newLeft, deskW - 80))}px`;
        win.style.top  = `${Math.max(0,                     Math.min(newTop,  deskH - 34))}px`;
    });

    document.addEventListener('mouseup', () => { isDragging = false; });
}


// ---------------------------------------------------------------------------
// 10. TRAER VENTANA AL FRENTE (gestión de z-index)
// ---------------------------------------------------------------------------
function bringToFront(winElement) {
    highestZIndex++;
    winElement.style.zIndex = highestZIndex;
    activeWindowId          = winElement.id;

    // Quitar 'focused' de todas las ventanas y marcar la activa
    document.querySelectorAll('.window').forEach(w => w.classList.remove('focused'));
    winElement.classList.add('focused');

    // Actualizar estados activos en la taskbar
    document.querySelectorAll('.taskbar-item').forEach(btn => btn.classList.remove('active'));
    const taskbarBtn = document.querySelector(`.taskbar-item[data-target="${winElement.id}"]`);
    if (taskbarBtn && !winElement.classList.contains('minimized')) {
        taskbarBtn.classList.add('active');
    }
}


// ---------------------------------------------------------------------------
// 11. FUNCIONES GLOBALES (usadas por include.js, menu.html y otras partes)
// ---------------------------------------------------------------------------

/**
 * Abre una ventana desde el menú hamburguesa (compatibilidad con menu.html).
 * Aunque el menú ya no existe en el escritorio, se mantiene la función
 * en caso de que otros templates la referencien.
 */
window.abrirDesdeMenu = function(titulo, url, idVentana) {
    const mod        = DESKTOP_MODULES.find(m => m.id === idVentana);
    const iconClass  = mod ? mod.icon : null;
    crearVentana(titulo, url, idVentana, iconClass);
};

/**
 * Abre la ventana de caja correspondiente según el estado actual.
 * Llamada desde el botón "Gestión de Caja" de la taskbar.
 */
window.abrirVentanaCaja = function(event) {
    if (event) event.preventDefault();
    if (window.cajaAbiertaGlobal) {
        crearVentana('Cerrar Caja', 'caja/cerrar-caja.html', 'win-caja-cerrar', 'fa-solid fa-lock');
    } else {
        crearVentana('Abrir Caja', 'caja/abrir-caja.html', 'win-caja-abrir', 'fa-solid fa-cash-register');
    }
};

/**
 * Minimiza todas las ventanas abiertas.
 */
window.minimizarTodas = function() {
    document.querySelectorAll('.window').forEach(win => {
        win.classList.add('minimized');
        win.classList.remove('focused');
        const btn = document.querySelector(`.taskbar-item[data-target="${win.id}"]`);
        if (btn) btn.classList.remove('active');
    });
    closeContextMenu();
};

/**
 * Cierra y elimina todas las ventanas abiertas.
 */
window.cerrarTodas = function() {
    document.querySelectorAll('.window').forEach(win => win.remove());
    document.querySelectorAll('#taskbar-windows .taskbar-item').forEach(btn => btn.remove());
    closeContextMenu();
};


// ---------------------------------------------------------------------------
// 12. MENÚ CONTEXTUAL DEL ESCRITORIO (clic derecho)
// ---------------------------------------------------------------------------
function openContextMenu(x, y) {
    const menu = document.getElementById('context-menu');
    if (!menu) return;

    // Calcular posición para que no salga de la pantalla
    menu.style.display = 'block';    // Necesario para medir offsetWidth/Height
    const menuW  = menu.offsetWidth  || 210;
    const menuH  = menu.offsetHeight || 90;
    const screenW = window.innerWidth;
    const screenH = window.innerHeight;

    menu.style.left = `${Math.min(x, screenW - menuW - 8)}px`;
    menu.style.top  = `${Math.min(y, screenH - menuH - 60)}px`;

    menu.classList.add('visible');
}

function closeContextMenu() {
    const menu = document.getElementById('context-menu');
    if (menu) {
        menu.classList.remove('visible');
        menu.style.display = 'none';
    }
}
