(function () {
	const BASE = '/api/moderacion/moderadores';
	const $ = (id) => document.getElementById(id);

	const esc = (s) => String(s ?? '').replace(/[&<>"']/g,
		(c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

	function aviso(texto, error) {
		const p = $('msg');
		p.textContent = texto || '';
		p.style.color = error ? 'var(--error)' : '';
	}

	async function api(url, opciones) {
		const r = await fetch(url, opciones);
		if (r.status === 401) {
			location.href = '/login.html';
			throw new Error('Debes iniciar sesión');
		}
		if (!r.ok) {
			throw new Error((await r.text()) || 'Error ' + r.status);
		}
		return r.json();
	}

	function fila(u) {
		const esMod = u.rol === 'MODERADOR';
		let boton = '';
		if (esMod && !u.esYo) {
			boton = `<button type="button" class="btn btn-peligro" data-accion="quitar" data-id="${u.id}">Quitar rol</button>`;
		} else if (!esMod) {
			boton = `<button type="button" class="btn" data-accion="dar" data-id="${u.id}">Hacer moderador</button>`;
		}
		return `<div class="lista">
			<span class="titulo">${esc(u.nombre)}${u.esYo ? ' (tú)' : ''}</span>
			<span class="etiqueta">${esMod ? 'Moderador' : 'Usuario'}</span>${boton}</div>`;
	}

	function pintar(contenedor, lista, vacio) {
		contenedor.innerHTML = lista.length ? lista.map(fila).join('') : `<p class="vacio">${vacio}</p>`;
	}

	async function cargarActuales() {
		pintar($('actuales'), await api(BASE), 'No hay moderadores.');
	}

	async function buscar() {
		const texto = $('texto').value.trim();
		if (texto.length < 2) {
			aviso('Escribe al menos 2 letras.', true);
			return;
		}
		aviso('');
		pintar($('resultados'), await api(BASE + '/buscar?texto=' + encodeURIComponent(texto)),
			'No se han encontrado usuarios.');
	}

	async function cambiar(accion, id) {
		await api(`${BASE}/${id}/${accion}`, { method: 'PUT' });
		aviso(accion === 'dar' ? 'Moderador nombrado.' : 'Rol de moderador retirado.');
		await cargarActuales();
		if ($('texto').value.trim().length >= 2) {
			await buscar();
		}
	}

	function alPulsar(e) {
		const b = e.target.closest('button[data-accion]');
		if (!b) return;
		cambiar(b.dataset.accion, b.dataset.id).catch((err) => aviso(err.message, true));
	}

	document.addEventListener('DOMContentLoaded', () => {
		$('actuales').addEventListener('click', alPulsar);
		$('resultados').addEventListener('click', alPulsar);
		$('buscar').addEventListener('click', () => buscar().catch((err) => aviso(err.message, true)));
		$('texto').addEventListener('keydown', (e) => {
			if (e.key === 'Enter') buscar().catch((err) => aviso(err.message, true));
		});
		cargarActuales().catch((err) => aviso(err.message, true));
	});
})();
