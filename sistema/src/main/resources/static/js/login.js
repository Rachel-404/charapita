document.addEventListener('DOMContentLoaded', () => {
    const loginForm = document.getElementById('loginForm');
    const btnSubmit = document.querySelector('.btn-login');
    const inputCorreo = document.getElementById('correo');
    const inputContrasena = document.getElementById('contrasena');
    const loginError = document.getElementById('loginError');
    const loginErrorText = document.getElementById('loginErrorText');

    const HOME_POR_ROL = {
        ADMINISTRADOR: 'dashboard/estrategico.html',
        SUPERVISOR: 'dashboard/estrategico.html',
        CAJERO: 'ventas/pos.html',
        VENDEDOR: 'ventas/pos.html',
        ALMACENERO: 'inventario/productos.html',
        CONTADOR: 'dashboard/estrategico.html'
    };

    function mostrarError(mensaje) {
        if (loginError && loginErrorText) {
            loginErrorText.textContent = mensaje;
            loginError.style.display = 'block';
        }
    }

    function ocultarError() {
        if (loginError) loginError.style.display = 'none';
    }

    if (loginForm) {
        loginForm.addEventListener('submit', async function (event) {
            event.preventDefault();
            ocultarError();

            const correo = (inputCorreo.value || '').trim();
            const contrasena = inputContrasena.value || '';

            if (!correo || !contrasena) {
                mostrarError('Ingrese su correo electrónico y contraseña.');
                return;
            }

            try {
                await window.withLoading(btnSubmit, async () => {
                    const user = await window.apiFetch('/api/usuarios/login', {
                        method: 'POST',
                        body: { correo, contrasena }
                    });

                    const rolNombre = (user?.rol?.nombre || 'VENDEDOR').trim().toUpperCase();
                    const nombreCompleto = `${user?.nombre || ''} ${user?.apellido || ''}`.trim();

                    const sesion = {
                        idusuario: user.idusuario,
                        dni: user.dni,
                        nombre: user.nombre,
                        apellido: user.apellido,
                        nombreCompleto,
                        correo: user.correo,
                        rol: rolNombre
                    };

                    localStorage.setItem('user', JSON.stringify(sesion));
                    localStorage.setItem('lastActivityAt', String(Date.now()));

                    const destino = HOME_POR_ROL[rolNombre] || 'ventas/pos.html';
                    window.location.href = destino;
                }, 'Iniciando...');
            } catch (err) {
                mostrarError(err.message || 'Credenciales inválidas.');
            }
        });
    }
});
