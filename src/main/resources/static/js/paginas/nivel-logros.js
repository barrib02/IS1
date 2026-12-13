(function () {
	const esc = (s) => String(s ?? '').replace(/[&<>"']/g,
		(c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

	async function pedir(url) {
		const r = await fetch(url);
		if (!r.ok) throw new Error(String(r.status));
		return r.json();
	}

	function pintarNivel(cont, n, conReglas) {
		cont.innerHTML = `
			<p><strong>Nivel ${n.nivel}</strong> · ${n.puntos} puntos</p>
			<div class="barra-nivel" role="progressbar" aria-valuemin="0" aria-valuemax="100"
				aria-valuenow="${n.progreso}"><span style="width:${n.progreso}%"></span></div>
			<p class="vacio">Te faltan ${n.puntosSiguienteNivel - n.puntos} puntos para el nivel ${n.nivel + 1}.</p>`
			+ (conReglas ? `
			<p><strong>¿Cómo se consiguen puntos?</strong></p>
			<ul>
				<li>Cambiar el estado de una obra: 2 puntos</li>
				<li>Valorar una obra: 5 puntos</li>
				<li>Escribir una reseña: 15 puntos</li>
				<li>Crear una lista: 10 puntos</li>
				<li>Completar una obra: 20 puntos</li>
			</ul>
			<p class="vacio">Cada acción da puntos una sola vez por obra o lista.</p>` : '');
	}

	function pintarLogros(cont, lista) {
		const ganados = lista.filter((l) => l.conseguido).length;
		cont.innerHTML = `<p class="vacio">${ganados} de ${lista.length} logros conseguidos.</p>
			<div class="rejilla-logros">` + lista.map((l) => {
			const fecha = l.fecha ? new Date(l.fecha).toLocaleDateString('es-ES') : '';
			const estado = l.conseguido
				? `<small>Conseguido el ${esc(fecha)}</small>`
				: `<small>Progreso: ${l.progreso} / ${l.meta}</small>`;
			return `<div class="logro ${l.conseguido ? '' : 'bloqueado'}">
				<div class="icono" aria-hidden="true">${esc(l.icono)}</div>
				<strong>${esc(l.nombre)}</strong>
				<p>Requisito: ${esc(l.descripcion)}</p>${estado}</div>`;
		}).join('') + '</div>';
	}

	const hechos = new WeakSet();

		function intentar() {
			const nivel = document.getElementById('contenidoNivel');
			if (nivel && !hechos.has(nivel)) {
				hechos.add(nivel);
				pedir('/api/nivel').then((n) => pintarNivel(nivel, n, true))
					.catch((e) => { nivel.innerHTML = '<p class="vacio">No se ha podido cargar el nivel (' + esc(e.message) + ').</p>'; });
			}

			const logros = document.getElementById('contenidoLogros');
			if (logros && !hechos.has(logros)) {
				hechos.add(logros);
				pedir('/api/logros').then((l) => pintarLogros(logros, l))
					.catch((e) => { logros.innerHTML = '<p class="vacio">No se han podido cargar los logros (' + esc(e.message) + ').</p>'; });
			}

			const otro = document.getElementById('nivelUsuario');
			if (otro && !hechos.has(otro)) {
				hechos.add(otro);
				const id = new URLSearchParams(location.search).get('id');
				if (id) {
					pedir('/api/vista-usuario/' + encodeURIComponent(id) + '/nivel')
						.then((n) => pintarNivel(otro, n, false))
						.catch(() => { otro.innerHTML = '<p class="vacio">Nivel no disponible.</p>'; });
				}
			}
		}

		// Funciona aunque el script se cargue tarde y aunque las pestañas se creen después.
		if (document.readyState === 'loading') {
			document.addEventListener('DOMContentLoaded', intentar);
		} else {
			intentar();
		}
		new MutationObserver(intentar).observe(document.documentElement, { childList: true, subtree: true });
	})();