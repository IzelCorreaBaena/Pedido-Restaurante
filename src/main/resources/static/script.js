'use strict';

const API = '/api';
const IGIC = 0.07;

const CATEGORIAS = {
    ENTRANTES: { texto: 'Entrantes', emoji: '🥗' },
    PRINCIPALES: { texto: 'Principales', emoji: '🍽️' },
    POSTRES: { texto: 'Postres', emoji: '🍰' },
    BEBIDAS: { texto: 'Bebidas', emoji: '🥤' }
};

const ESTADOS = {
    EN_PREPARACION: { texto: 'En preparación', color: '#f39c12' },
    LISTO_PARA_ENTREGAR: { texto: 'Listo para entregar', color: '#3498db' },
    ENTREGADO: { texto: 'Entregado', color: '#27ae60' },
    CUENTA_PEDIDA: { texto: 'Cuenta pedida', color: '#e74c3c' },
    PAGADO: { texto: 'Pagado', color: '#17a2b8' }
};

const METODOS = {
    TARJETA: '💳 Tarjeta',
    EFECTIVO: '💶 Efectivo'
};

// Emoji según palabras del nombre; si no coincide ninguna, el de la categoría
const EMOJIS_NOMBRE = [
    ['hamburguesa', '🍔'], ['pizza', '🍕'], ['papas', '🥔'], ['croqueta', '🧆'], ['ensalada', '🥗'],
    ['pescado', '🐟'], ['tarta', '🍰'], ['quesillo', '🍮'], ['agua', '💧'], ['cerveza', '🍺'], ['refresco', '🥤']
];

let carta = [];
/** Carrito: articuloId → cantidad */
let carrito = new Map();
let pedidoActual = null;
let vistaPendiente = null;

// ========== UTILIDADES ==========

/** Escapa texto antes de meterlo en HTML (evita inyección de código / XSS). */
function esc(valor) {
    return String(valor ?? '').replace(/[&<>"']/g, c => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[c]);
}

function euros(valor) {
    return Number(valor).toFixed(2) + ' €';
}

function emojiDe(articulo) {
    const nombre = articulo.nombre.toLowerCase();
    const encontrado = EMOJIS_NOMBRE.find(([clave]) => nombre.includes(clave));
    return encontrado ? encontrado[1] : (CATEGORIAS[articulo.categoria]?.emoji || '🍽️');
}

function mostrarToast(msg) {
    document.querySelector('.toast')?.remove();
    const toast = document.createElement('div');
    toast.className = 'toast';
    toast.textContent = msg;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 3000);
}

// ========== SESIÓN (personal) ==========

function obtenerSesion() {
    try {
        const sesion = JSON.parse(sessionStorage.getItem('sesion'));
        if (sesion && new Date(sesion.expiraEn) > new Date()) return sesion;
    } catch (e) { /* sesión corrupta o almacenamiento no disponible */ }
    return null;
}

function guardarSesion(sesion) {
    try { sessionStorage.setItem('sesion', JSON.stringify(sesion)); } catch (e) { /* sin almacenamiento */ }
    pintarUsuario();
}

function cerrarSesion() {
    try { sessionStorage.removeItem('sesion'); } catch (e) { /* sin almacenamiento */ }
    pintarUsuario();
    cambiarVista('cliente');
}

function pintarUsuario() {
    const sesion = obtenerSesion();
    const etiqueta = document.getElementById('nav-usuario');
    const salir = document.getElementById('btn-salir');
    etiqueta.textContent = sesion ? `👤 ${sesion.nombre}` : '';
    salir.hidden = !sesion;
}

function puedeVer(vista) {
    if (vista === 'cliente') return true;
    const sesion = obtenerSesion();
    if (!sesion) return false;
    return vista === 'admin' ? sesion.rol === 'ADMIN' : ['ADMIN', 'COCINA'].includes(sesion.rol);
}

// ========== LLAMADAS A LA API ==========

/**
 * Hace la petición, añade el token si hay sesión y convierte los errores
 * de la API (Problem Details) en un mensaje legible.
 */
async function api(ruta, { method = 'GET', body } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const sesion = obtenerSesion();
    if (sesion) headers['Authorization'] = `Bearer ${sesion.token}`;

    const res = await fetch(API + ruta, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
    });

    if (res.status === 401 && !ruta.startsWith('/auth')) {
        cerrarSesion();
        throw new Error('Tu sesión ha caducado. Vuelve a entrar.');
    }
    if (res.status === 204) return null;

    const datos = await res.json().catch(() => null);
    if (!res.ok) {
        const errores = datos?.errores ? Object.values(datos.errores).join('. ') : '';
        throw new Error(errores || datos?.detail || `Error ${res.status}`);
    }
    return datos;
}

/** Ejecuta una acción y muestra el error en un toast si falla. */
async function intentar(accion) {
    try {
        return await accion();
    } catch (e) {
        mostrarToast(e.message || 'Error conectando con el servidor');
        return undefined;
    }
}

// ========== NAVEGACIÓN ==========

function cambiarVista(vista) {
    if (!puedeVer(vista)) {
        if (obtenerSesion()) {
            mostrarToast('Tu usuario no tiene acceso a esta sección');
            return;
        }
        abrirLogin(vista);
        return;
    }

    document.querySelectorAll('.vista').forEach(v => v.classList.remove('activa'));
    document.querySelectorAll('.nav button[id^="btn-"]').forEach(b => b.classList.remove('active'));
    document.getElementById(`vista-${vista}`)?.classList.add('activa');
    document.getElementById(`btn-${vista}`)?.classList.add('active');

    if (vista === 'cliente') { cargarMenu(); cargarMesas(); }
    if (vista === 'trabajador') cargarPedidos();
    if (vista === 'admin') { cargarAdminMenu(); cargarAdminPedidos(); cargarAdminMesas(); cargarHistorial(); }
}

function vistaActiva() {
    return document.querySelector('.vista.activa')?.id.replace('vista-', '');
}

// ========== LOGIN ==========

function abrirLogin(vista) {
    vistaPendiente = vista;
    document.getElementById('login-error').textContent = '';
    document.getElementById('login-password').value = '';
    document.getElementById('modal-login').classList.add('activo');
    document.getElementById('login-usuario').focus();
}

function cerrarLogin() {
    document.getElementById('modal-login').classList.remove('activo');
    vistaPendiente = null;
}

async function enviarLogin(evento) {
    evento.preventDefault();
    const username = document.getElementById('login-usuario').value.trim();
    const password = document.getElementById('login-password').value;
    const error = document.getElementById('login-error');
    try {
        const sesion = await api('/auth/login', { method: 'POST', body: { username, password } });
        guardarSesion(sesion);
        const destino = vistaPendiente;
        cerrarLogin();
        mostrarToast(`Hola, ${sesion.nombre}`);
        if (destino) cambiarVista(destino);
    } catch (e) {
        error.textContent = e.message;
    }
}

// ========== VISTA CLIENTE ==========

async function cargarMenu() {
    const contenedor = document.getElementById('menu');
    const datos = await intentar(() => api('/menu'));
    if (!datos) return;
    carta = datos;

    contenedor.innerHTML = Object.entries(CATEGORIAS).map(([clave, cat]) => {
        const platos = carta.filter(a => a.categoria === clave);
        if (platos.length === 0) return '';
        return `
            <h3 class="categoria-titulo">${cat.emoji} ${esc(cat.texto)}</h3>
            <div class="menu-grid">
                ${platos.map(plato => `
                    <div class="plato-card">
                        <span class="emoji">${emojiDe(plato)}</span>
                        <h4>${esc(plato.nombre)}</h4>
                        <p class="desc">${esc(plato.descripcion)}</p>
                        <div class="card-footer">
                            <span class="precio">${euros(plato.precio)}</span>
                            <button data-accion="agregar" data-id="${esc(plato.id)}">Añadir</button>
                        </div>
                    </div>`).join('')}
            </div>`;
    }).join('');
    actualizarCarrito();
}

async function cargarMesas() {
    const datos = await intentar(() => api('/mesas'));
    if (!datos) return;
    const select = document.getElementById('mesa');
    const elegida = select.value;
    select.innerHTML = '<option value="">Mesa</option>' +
        datos.mesas.map(n => `<option value="${esc(n)}">Mesa ${esc(n)}</option>`).join('');
    select.value = elegida;
}

function agregar(id) {
    const articulo = carta.find(a => a.id === id);
    if (!articulo) return;
    carrito.set(id, (carrito.get(id) || 0) + 1);
    actualizarCarrito();
    mostrarToast(`${articulo.nombre} añadido`);
}

function cambiarCantidad(id, delta) {
    const nueva = (carrito.get(id) || 0) + delta;
    if (nueva <= 0) carrito.delete(id); else carrito.set(id, nueva);
    actualizarCarrito();
}

function actualizarCarrito() {
    const lista = document.getElementById('lista-carrito');
    let subtotal = 0;
    const filas = [];

    for (const [id, cantidad] of carrito) {
        const articulo = carta.find(a => a.id === id);
        if (!articulo) { carrito.delete(id); continue; }
        const importe = Number(articulo.precio) * cantidad;
        subtotal += importe;
        filas.push(`
            <li>
                <span>${esc(articulo.nombre)}</span>
                <span class="carrito-acciones">
                    <button class="btn-cantidad" data-accion="menos" data-id="${esc(id)}" aria-label="Quitar uno">−</button>
                    <strong>${cantidad}</strong>
                    <button class="btn-cantidad" data-accion="mas" data-id="${esc(id)}" aria-label="Añadir uno">+</button>
                    <span class="importe">${euros(importe)}</span>
                </span>
            </li>`);
    }

    lista.innerHTML = filas.length ? filas.join('') : '<li class="carrito-empty">Añade platos desde la carta</li>';
    const igic = Math.round(subtotal * IGIC * 100) / 100;
    document.getElementById('subtotal').textContent = euros(subtotal);
    document.getElementById('igic').textContent = euros(igic);
    document.getElementById('total').textContent = euros(subtotal + igic);
}

async function enviarPedido() {
    const mesaElem = document.getElementById('mesa');
    const clienteInput = document.getElementById('cliente');
    const mesa = parseInt(mesaElem.value, 10);

    if (!mesa || carrito.size === 0) {
        mostrarToast('Selecciona mesa y añade platos');
        return;
    }

    const pedido = await intentar(() => api('/pedidos', {
        method: 'POST',
        body: {
            nombreCliente: clienteInput.value.trim(),
            mesa,
            lineas: [...carrito].map(([articuloId, cantidad]) => ({ articuloId, cantidad }))
        }
    }));
    if (!pedido) return;

    pedidoActual = pedido;
    carrito.clear();
    actualizarCarrito();

    document.getElementById('lista-carrito').innerHTML = `
        <li class="confirmacion-pedido">
            <span class="check">✓</span>
            <strong>Pedido confirmado</strong>
            <span class="detalle">#${esc(pedido.id)} · Mesa ${esc(pedido.mesa)} · ${euros(pedido.total)} (IGIC incl.)</span>
            <span class="detalle">Tu pedido se está preparando. Puedes añadir más platos con el mismo nombre y mesa.</span>
            <div class="confirmacion-botones">
                <button class="btn-pagar" data-accion="abrir-pago">Pedir la cuenta</button>
                <button class="btn-link" data-accion="seguir">Seguir pidiendo</button>
            </div>
        </li>`;
}

// ========== PAGO (CLIENTE) ==========

function abrirModalPago() {
    if (!pedidoActual) {
        mostrarToast('No hay pedido activo');
        return;
    }
    document.getElementById('modal-total').textContent = euros(pedidoActual.total);
    document.getElementById('modal-pago').classList.add('activo');
}

function cerrarModalPago() {
    document.getElementById('modal-pago').classList.remove('activo');
}

async function confirmarPago(metodo) {
    if (!pedidoActual) return;
    const pedido = await intentar(() => api(`/pedidos/${pedidoActual.id}/cuenta`, {
        method: 'POST',
        body: { metodoPago: metodo }
    }));
    cerrarModalPago();
    if (!pedido) return;

    document.getElementById('lock-details').innerHTML = `
        Pedido <strong>#${esc(pedido.id)}</strong> · Mesa <strong>${esc(pedido.mesa)}</strong><br>
        Total: <strong>${euros(pedido.total)}</strong> · Pago: <strong>${esc(METODOS[pedido.metodoPago])}</strong>`;
    document.getElementById('lock-screen').classList.add('activo');
    pedidoActual = null;
}

function desbloquearPantalla() {
    document.getElementById('lock-screen').classList.remove('activo');
    document.getElementById('cliente').value = '';
    document.getElementById('mesa').value = '';
    actualizarCarrito();
}

// ========== VISTA COCINA ==========

function etiquetaEstado(estado) {
    return `<span class="estado ${esc(estado)}">${esc(ESTADOS[estado]?.texto || estado)}</span>`;
}

async function cargarPedidos() {
    const pedidos = await intentar(() => api('/pedidos'));
    const contenedor = document.getElementById('lista-pedidos');
    if (!pedidos) {
        contenedor.innerHTML = '<p class="empty-msg">No se pudieron cargar los pedidos</p>';
        return;
    }

    document.getElementById('stat-total').textContent = pedidos.length;
    document.getElementById('stat-prep').textContent = pedidos.filter(p => p.estado === 'EN_PREPARACION').length;
    document.getElementById('stat-mesas').textContent = new Set(pedidos.map(p => p.mesa)).size;
    document.getElementById('stat-cuentas').textContent = pedidos.filter(p => p.estado === 'CUENTA_PEDIDA').length;

    // Avisos de cuentas pedidas
    document.getElementById('notificaciones-pago').innerHTML = pedidos
        .filter(p => p.estado === 'CUENTA_PEDIDA')
        .map(p => `
            <div class="notif-banner">
                <span class="notif-text">
                    <strong>Mesa ${esc(p.mesa)}</strong> (${esc(p.nombreCliente)}) ha pedido la cuenta:
                    <strong>${euros(p.total)}</strong> · ${esc(METODOS[p.metodoPago])}
                </span>
                <button data-accion="cobrar" data-id="${esc(p.id)}">Cobrado ✓</button>
            </div>`).join('');

    if (pedidos.length === 0) {
        contenedor.innerHTML = '<p class="empty-msg">No hay pedidos activos. Aparecerán aquí automáticamente.</p>';
        return;
    }

    const textoBoton = { EN_PREPARACION: 'Marcar listo', LISTO_PARA_ENTREGAR: 'Marcar entregado' };

    contenedor.innerHTML = pedidos.map(p => `
        <div class="pedido-card" style="border-left-color:${ESTADOS[p.estado]?.color || '#6b9edd'}">
            <div class="header">
                <span class="id">#${esc(p.id)}</span>
                <span class="mesa">Mesa ${esc(p.mesa)}</span>
            </div>
            <div class="cliente">👤 ${esc(p.nombreCliente)}</div>
            <ul class="articulos">
                ${p.lineas.map(l => `<li>• ${esc(l.nombre)} ×${esc(l.cantidad)}</li>`).join('')}
            </ul>
            <div class="total-line">
                ${etiquetaEstado(p.estado)}
                <span class="total">${euros(p.total)}</span>
            </div>
            <div class="acciones">
                ${textoBoton[p.estado] ? `<button data-accion="avanzar" data-id="${esc(p.id)}">${textoBoton[p.estado]}</button>` : ''}
                ${p.estado === 'CUENTA_PEDIDA' ? `<button data-accion="cobrar" data-id="${esc(p.id)}">Cobrado</button>` : ''}
                <button class="btn-danger" data-accion="eliminar-pedido" data-id="${esc(p.id)}">Eliminar</button>
            </div>
        </div>`).join('');
}

async function avanzarPedido(id) {
    if (await intentar(() => api(`/pedidos/${id}/avanzar`, { method: 'POST' }))) {
        refrescarPedidos();
    }
}

async function cobrarPedido(id) {
    if (await intentar(() => api(`/pedidos/${id}/cobrar`, { method: 'POST' }))) {
        mostrarToast('Pedido cobrado');
        refrescarPedidos();
    }
}

async function eliminarPedido(id) {
    if (!await mostrarConfirm('¿Eliminar este pedido?', 'Esta acción no se puede deshacer.', 'Eliminar')) return;
    if (await intentar(() => api(`/pedidos/${id}`, { method: 'DELETE' }).then(() => true))) {
        mostrarToast('Pedido eliminado');
        refrescarPedidos();
    }
}

function refrescarPedidos() {
    if (vistaActiva() === 'trabajador') cargarPedidos();
    if (vistaActiva() === 'admin') { cargarAdminPedidos(); cargarHistorial(); }
}

// Refresco automático del panel de cocina
setInterval(() => {
    if (vistaActiva() === 'trabajador' && obtenerSesion()) cargarPedidos();
}, 5000);

// ========== VISTA ADMIN ==========

async function cargarAdminMenu() {
    const articulos = await intentar(() => api('/menu'));
    if (!articulos) return;
    carta = articulos;
    const tbody = document.getElementById('admin-menu-body');

    if (articulos.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" class="celda-vacia">No hay artículos</td></tr>';
        return;
    }
    tbody.innerHTML = articulos.map(a => `
        <tr>
            <td>${esc(CATEGORIAS[a.categoria]?.texto || a.categoria)}</td>
            <td>${esc(a.nombre)}</td>
            <td>${esc(a.descripcion)}</td>
            <td><strong>${euros(a.precio)}</strong></td>
            <td class="actions">
                <button data-accion="editar-articulo" data-id="${esc(a.id)}">Editar</button>
                <button class="del" data-accion="eliminar-articulo" data-id="${esc(a.id)}">Eliminar</button>
            </td>
        </tr>`).join('');
}

function leerFormularioArticulo(prefijo) {
    return {
        nombre: document.getElementById(`${prefijo}-nombre`).value.trim(),
        descripcion: document.getElementById(`${prefijo}-desc`).value.trim(),
        precio: parseFloat(document.getElementById(`${prefijo}-precio`).value),
        categoria: document.getElementById(`${prefijo}-categoria`).value
    };
}

async function agregarArticuloAdmin() {
    const datos = leerFormularioArticulo('art');
    if (!datos.nombre || !(datos.precio > 0)) {
        mostrarToast('Completa nombre y precio correctamente');
        return;
    }
    if (await intentar(() => api('/admin/articulos', { method: 'POST', body: datos }))) {
        ['art-nombre', 'art-desc', 'art-precio'].forEach(id => { document.getElementById(id).value = ''; });
        cargarAdminMenu();
        mostrarToast('Artículo añadido a la carta');
    }
}

async function editarArticuloAdmin(id) {
    const articulo = carta.find(a => a.id === id);
    if (!articulo) return;
    const datos = await mostrarModalEditarArticulo(articulo);
    if (!datos) return;
    if (await intentar(() => api(`/admin/articulos/${id}`, { method: 'PUT', body: datos }))) {
        cargarAdminMenu();
        mostrarToast('Artículo actualizado');
    }
}

async function eliminarArticuloAdmin(id) {
    if (!await mostrarConfirm('¿Quitar este artículo?', 'Dejará de aparecer en la carta. Los pedidos antiguos lo conservan.', 'Quitar')) return;
    if (await intentar(() => api(`/admin/articulos/${id}`, { method: 'DELETE' }).then(() => true))) {
        cargarAdminMenu();
        mostrarToast('Artículo eliminado de la carta');
    }
}

async function cargarAdminPedidos() {
    const pedidos = await intentar(() => api('/pedidos'));
    if (!pedidos) return;
    const tbody = document.getElementById('admin-pedidos-body');
    document.getElementById('admin-pedidos-empty').style.display = pedidos.length ? 'none' : 'block';

    tbody.innerHTML = pedidos.map(p => `
        <tr>
            <td>#${esc(p.id)}</td>
            <td>${esc(p.nombreCliente)}</td>
            <td>Mesa ${esc(p.mesa)}</td>
            <td>${etiquetaEstado(p.estado)}</td>
            <td><strong>${euros(p.total)}</strong></td>
            <td>${p.metodoPago ? esc(METODOS[p.metodoPago]) : '—'}</td>
            <td class="actions">
                <button data-accion="estado-admin" data-id="${esc(p.id)}">Estado</button>
                <button class="del" data-accion="eliminar-pedido" data-id="${esc(p.id)}">Eliminar</button>
            </td>
        </tr>`).join('');
}

async function adminCambiarEstado(id) {
    const estado = await mostrarModalEstado();
    if (!estado) return;
    if (await intentar(() => api(`/admin/pedidos/${id}/estado`, { method: 'PUT', body: { estado } }))) {
        mostrarToast('Estado actualizado');
        refrescarPedidos();
    }
}

async function cargarAdminMesas() {
    const datos = await intentar(() => api('/mesas'));
    if (datos) document.getElementById('admin-num-mesas').value = datos.mesas.length;
}

async function guardarMesas() {
    const numMesas = parseInt(document.getElementById('admin-num-mesas').value, 10);
    if (!(numMesas >= 1)) {
        mostrarToast('Número de mesas no válido');
        return;
    }
    if (await intentar(() => api('/admin/mesas', { method: 'PUT', body: { numMesas } }))) {
        mostrarToast(`Ahora hay ${numMesas} mesas`);
    }
}

async function cargarHistorial() {
    const datos = await intentar(() => api('/admin/historial/hoy'));
    if (!datos) return;

    document.getElementById('hist-ventas').textContent = euros(datos.totalVentas);
    document.getElementById('hist-pedidos').textContent = datos.totalPedidos;
    document.getElementById('hist-tarjeta').textContent = datos.pagosTarjeta;
    document.getElementById('hist-efectivo').textContent = datos.pagosEfectivo;

    const hayPedidos = datos.pedidos.length > 0;
    document.getElementById('historial-table').style.display = hayPedidos ? '' : 'none';
    document.getElementById('historial-empty').style.display = hayPedidos ? 'none' : 'block';

    document.getElementById('historial-body').innerHTML = datos.pedidos.map(p => `
        <tr>
            <td>#${esc(p.id)}</td>
            <td>${esc(p.nombreCliente)}</td>
            <td>Mesa ${esc(p.mesa)}</td>
            <td class="celda-articulos">${p.lineas.map(l => `${esc(l.nombre)} ×${esc(l.cantidad)}`).join(', ')}</td>
            <td><strong>${euros(p.total)}</strong></td>
            <td>${esc(METODOS[p.metodoPago] || '—')}</td>
            <td>${p.fechaPago ? esc(p.fechaPago.substring(11, 16)) : '—'}</td>
        </tr>`).join('');
}

async function limpiarHistorial() {
    if (!await mostrarConfirm('¿Limpiar historial?', 'Se eliminarán todos los pedidos cobrados.', 'Limpiar')) return;
    if (await intentar(() => api('/admin/historial', { method: 'DELETE' }).then(() => true))) {
        cargarHistorial();
        mostrarToast('Historial limpiado');
    }
}

// ========== MODALES ==========

/** Abre un modal y devuelve una promesa que se resuelve con lo que elija el usuario. */
function abrirModal(idOverlay, configurar) {
    return new Promise(resolve => {
        const overlay = document.getElementById(idOverlay);
        const cerrar = valor => {
            overlay.classList.remove('activo');
            overlay.onclick = null;
            resolve(valor);
        };
        configurar(cerrar);
        overlay.classList.add('activo');
    });
}

function mostrarConfirm(titulo, mensaje, textoBoton) {
    return abrirModal('modal-confirm', cerrar => {
        document.getElementById('confirm-titulo').textContent = titulo;
        document.getElementById('confirm-mensaje').textContent = mensaje;
        const aceptar = document.getElementById('confirm-aceptar');
        aceptar.textContent = textoBoton || 'Aceptar';
        aceptar.onclick = () => cerrar(true);
        document.getElementById('confirm-cancelar').onclick = () => cerrar(false);
    });
}

function mostrarModalEditarArticulo(articulo) {
    return abrirModal('modal-editar-articulo', cerrar => {
        document.getElementById('edit-nombre').value = articulo.nombre;
        document.getElementById('edit-desc').value = articulo.descripcion || '';
        document.getElementById('edit-precio').value = articulo.precio;
        document.getElementById('edit-categoria').value = articulo.categoria;
        document.getElementById('edit-art-guardar').onclick = () => {
            const datos = leerFormularioArticulo('edit');
            if (!datos.nombre || !(datos.precio > 0)) {
                mostrarToast('Completa nombre y precio correctamente');
                return;
            }
            cerrar(datos);
        };
        document.getElementById('edit-art-cancelar').onclick = () => cerrar(null);
    });
}

function mostrarModalEstado() {
    return abrirModal('modal-estado', cerrar => {
        const grid = document.getElementById('estado-opciones');
        grid.innerHTML = Object.entries(ESTADOS).map(([valor, e]) => `
            <button data-estado="${esc(valor)}">
                <span class="estado-dot" style="background:${e.color}"></span>
                ${esc(e.texto)}
            </button>`).join('');
        grid.querySelectorAll('button').forEach(btn => { btn.onclick = () => cerrar(btn.dataset.estado); });
        document.getElementById('estado-cancelar').onclick = () => cerrar(null);
    });
}

// ========== EVENTOS ==========

/** Un único listener para todos los botones generados dinámicamente (data-accion). */
document.addEventListener('click', evento => {
    const boton = evento.target.closest('[data-accion]');
    if (!boton) return;
    const id = Number(boton.dataset.id);
    const acciones = {
        'agregar': () => agregar(id),
        'mas': () => cambiarCantidad(id, 1),
        'menos': () => cambiarCantidad(id, -1),
        'abrir-pago': abrirModalPago,
        'seguir': actualizarCarrito,
        'avanzar': () => avanzarPedido(id),
        'cobrar': () => cobrarPedido(id),
        'eliminar-pedido': () => eliminarPedido(id),
        'editar-articulo': () => editarArticuloAdmin(id),
        'eliminar-articulo': () => eliminarArticuloAdmin(id),
        'estado-admin': () => adminCambiarEstado(id)
    };
    acciones[boton.dataset.accion]?.();
});

document.addEventListener('keydown', evento => {
    if (evento.key === 'Escape') cerrarLogin();
});

document.addEventListener('DOMContentLoaded', () => {
    document.getElementById('form-login').addEventListener('submit', enviarLogin);
    pintarUsuario();
    cambiarVista('cliente');
});
