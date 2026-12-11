const id = Number(new URLSearchParams(window.location.search).get("id"));

async function cargar() {
	const caja = document.getElementById("contenido");

	if (!Number.isInteger(id) || id < 1) {
		caja.innerHTML = '<p class="callout error">Falta indicar la obra.</p>';
		return;
	}

	// Título de la obra y estado, a la vez.
	const [obra, validacion] = await Promise.all([
		Shelfie.api("/work/" + id),
		Shelfie.apiSesion("/api/obras/" + id + "/validacion")
	]);

	if (validacion.status === 403) {
		caja.innerHTML = '<p class="callout error">Solo el autor de la obra o un moderador pueden ver este estado.</p>';
		return;
	}

	if (!validacion.ok || !obra.ok) {
		caja.innerHTML = '<p class="callout error">No se ha podido consultar la obra.</p>';
		return;
	}

	const estado = validacion.datos.estado;
	const mensajes = {
		PENDIENTE: "Un moderador revisará tu obra pronto.",
		VALIDADA: "Tu obra ha sido aprobada y forma parte del catálogo.",
		RECHAZADA: "Tu obra ha sido rechazada. Corrígela y vuelve a enviarla."
	};

	let html = '<div class="cabecera-obra"><h2 style="margin:0">' + Shelfie.esc(obra.datos.titulo) + '</h2><span>' +
		Shelfie.chipTipo(obra.datos.tipo) + ' ' + Shelfie.chipEstado(estado) + '</span></div>' +
		'<p>' + Shelfie.esc(mensajes[estado] || "") + '</p>';

	// Justificación del moderador (si la hay).
	if (validacion.datos.justificacion) {
		const clase = estado === "RECHAZADA" ? "callout error" : "callout ok";
		html += '<p class="' + clase + '"><b>Justificación del moderador:</b> ' +
			Shelfie.esc(validacion.datos.justificacion) + '</p>';
	}

	html += '<div class="acciones"><a class="btn" href="/subir-obra.html?id=' + id + '">Editar obra</a>' +
		'<a class="btn btn-sec" href="/work.html?id=' + id + '">Ver ficha</a></div>';

	caja.innerHTML = html;
}

cargar();
