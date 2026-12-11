const $ = id => document.getElementById(id);
const esc = Shelfie.esc;
const idUsuario = new URLSearchParams(window.location.search).get("id");

const NOMBRE_PRIVACIDAD = { PUBLICO: "Público", SOLO_AMIGOS: "Solo amigos", PRIVADO: "Privado" };

let vista = null;

function mostrarMensaje(texto, esError) {
	$("mensaje").textContent = texto;
	$("mensaje").className = esError ? "error" : "";
}

function ocultarTodo() {
	$("cabecera").hidden = true;
	$("avisoBloqueado").hidden = true;
	$("contenidoCompleto").hidden = true;
}

// ---------- Carga del perfil ----------
async function cargar() {

	if (!idUsuario) {
		ocultarTodo();
		mostrarMensaje("Falta indicar el usuario.", true);
		return;
	}

	const r = await Shelfie.api("/api/vista-usuario/" + enc(idUsuario));

	if (r.status === 401) {
		window.location.href = "/login.html";
		return;
	}
	if (r.status === 403) {
		ocultarTodo();
		mostrarMensaje("Este perfil es privado.", true);
		return;
	}
	if (!r.ok || typeof r.datos !== "object" || r.datos === null) {
		ocultarTodo();
		mostrarMensaje("No se ha podido cargar el perfil.", true);
		return;
	}

	vista = r.datos;

	if (vista.relacion === "PROPIO") {
		window.location.replace("/perfil.html");
		return;
	}

	mostrarMensaje("", false);
	document.title = vista.nombre + " - Shelfie";

	pintarCabecera();
	pintarBotonSeguir();
	pintarContadores();

	if (vista.puedeVerTodo) {
		$("avisoBloqueado").hidden = true;
		$("contenidoCompleto").hidden = false;
		$("tipoPerfil").textContent = NOMBRE_PRIVACIDAD[vista.privacidadPerfil] || vista.privacidadPerfil;
		cargarFavoritos();
		cargarListas();
				cargarInsignias();
	} else {
		$("contenidoCompleto").hidden = true;
		$("avisoBloqueado").hidden = false;
		$("textoBloqueado").textContent = vista.relacion === "SOLICITUD_ENVIADA"
			? "Has enviado una solicitud a " + vista.nombre + ". Cuando la acepte podrás ver sus favoritos, listas y seguidores."
			: "El perfil de " + vista.nombre + " es solo para amigos. Envíale una solicitud de seguimiento para ver el resto de su perfil.";
	}
}

function enc(texto) {
	return encodeURIComponent(texto);
}

function pintarCabecera() {
	$("cabecera").hidden = false;
	$("nombreUsuario").textContent = vista.nombre;
	$("biografiaUsuario").textContent = vista.biografia || "Este usuario todavía no ha escrito una biografía.";

	const foto = $("fotoUsuario");

	foto.src =
	    vista.fotoPerfilUrl
	    || "/images/avatar-default.jpg";


	const banner = $("bannerUsuario");
	if (vista.bannerUrl) {
		banner.src = vista.bannerUrl;
		banner.style.display = "block";
	} else {
		banner.removeAttribute("src");
		banner.style.display = "none";
	}
}

// ---------- Botón seguir / dejar de seguir ----------
function pintarBotonSeguir() {
	const b = $("botonSeguir");
	b.disabled = false;

	if (vista.relacion === "SIGUE") {
		b.textContent = "Dejar de seguir";
		b.className = "btn btn-sec";
	} else if (vista.relacion === "SOLICITUD_ENVIADA") {
		b.textContent = "Solicitud enviada · Cancelar";
		b.className = "btn btn-sec";
	} else {
		b.textContent = vista.requiereSolicitud ? "Enviar solicitud" : "Seguir";
		b.className = "btn";
	}
}

$("botonSeguir").addEventListener("click", async () => {

	const b = $("botonSeguir");
	b.disabled = true;

	const yaRelacionado = vista.relacion === "SIGUE" || vista.relacion === "SOLICITUD_ENVIADA";

	const r = await Shelfie.api("/api/seguimiento/" + enc(vista.id), {
		method: yaRelacionado ? "DELETE" : "POST"
	});

	if (r.status === 401) {
		window.location.href = "/login.html";
		return;
	}
	if (!r.ok) {
		mostrarMensaje(typeof r.datos === "string" ? r.datos : "No se ha podido completar la acción.", true);
		b.disabled = false;
		return;
	}

	// Recargamos todo: al seguir o dejar de seguir puede cambiar lo que se ve.
	await cargar();
});

// ---------- Contadores ----------
// Con acceso, el número es un enlace a la página de la lista; sin acceso, solo se ve el número.
function pintarContadores() {

	const seguidores = vista.numeroSeguidores + (vista.numeroSeguidores === 1 ? " seguidor" : " seguidores");
	const seguidos = vista.numeroSeguidos + " seguidos";

	if (vista.puedeVerTodo) {
		const base = "/conexiones.html?id=" + enc(vista.id) + "&tipo=";
		$("contSeguidores").innerHTML = '<a href="' + base + 'seguidores">' + esc(seguidores) + "</a>";
		$("contSeguidos").innerHTML = '<a href="' + base + 'seguidos">' + esc(seguidos) + "</a>";
	} else {
		$("contSeguidores").innerHTML = "<span>" + esc(seguidores) + "</span>";
		$("contSeguidos").innerHTML = "<span>" + esc(seguidos) + "</span>";
	}
}

// ---------- Favoritos ----------
// Espera: [{ obraId, titulo, tipo, posicion, fuenteApi, idExterno }]
function enlaceFavorito(f) {
	const externas = {
		GOOGLE_BOOKS: ["LIBRO"],
		TMDB: ["PELICULA", "SERIE"],
		RAWG: ["VIDEOJUEGO"]
	};

	if (f.idExterno != null && externas[f.fuenteApi] && externas[f.fuenteApi].includes(f.tipo)) {
		return "/work.html?fuente=" + enc(f.fuenteApi) + "&tipo=" + enc(f.tipo) + "&idExterno=" + enc(f.idExterno);
	}
	return "/work.html?id=" + enc(f.obraId);
}

async function cargarFavoritos() {

	const caja = $("favoritos");
	caja.innerHTML = "<p>Cargando…</p>";

	const r = await Shelfie.api("/api/vista-usuario/" + enc(vista.id) + "/favoritos");

	if (!r.ok || !Array.isArray(r.datos)) {
		caja.innerHTML = '<p class="msg error">No se han podido cargar los favoritos.</p>';
		return;
	}
	if (r.datos.length === 0) {
		caja.innerHTML = '<p class="vacio">Este usuario todavía no tiene favoritos.</p>';
		return;
	}

	caja.innerHTML = Object.keys(Shelfie.NOMBRE_TIPO).map(tipo => {

		const items = r.datos.filter(f => f.tipo === tipo).sort((a, b) => a.posicion - b.posicion);
		if (items.length === 0) {
			return "";
		}

		return '<div class="bloque"><h3>' + esc(Shelfie.NOMBRE_TIPO[tipo]) + "</h3>"
			+ items.map(f => '<div class="fav"><span class="posicion">' + esc(f.posicion) + "</span>"
				+ '<span class="titulo"><a href="' + esc(enlaceFavorito(f)) + '">' + esc(f.titulo) + "</a></span></div>").join("")
			+ "</div>";
	}).join("");
}

// ---------- Listas públicas ----------
// Espera: [{ id, nombre, descripcion, numeroObras }]
async function cargarListas() {

	const caja = $("listas");
	caja.innerHTML = "<p>Cargando…</p>";

	const r = await Shelfie.api("/api/vista-usuario/" + enc(vista.id) + "/listas");

	if (!r.ok || !Array.isArray(r.datos)) {
		caja.innerHTML = '<p class="msg error">No se han podido cargar las listas.</p>';
		return;
	}
	if (r.datos.length === 0) {
		caja.innerHTML = '<p class="vacio">Este usuario no tiene listas públicas.</p>';
		return;
	}

	caja.innerHTML = r.datos.map(l => {
		const n = Number(l.numeroObras || 0);
		return '<div class="lista"><span class="titulo"><a href="/lista.html?id=' + enc(l.id) + '">'
			+ esc(l.nombre) + " (" + n + (n === 1 ? " obra)" : " obras)") + "</a></span>"
			+ (l.descripcion ? "<span>" + esc(l.descripcion) + "</span>" : "") + "</div>";
	}).join("");
}

// ---------- Insignias ----------
async function cargarInsignias() {
const caja = $("insignias");
caja.innerHTML = "<p>Cargando…</p>";
const r = await Shelfie.api("/api/vista-usuario/" + enc(vista.id) + "/insignias");
if (!r.ok || !Array.isArray(r.datos)) {
caja.innerHTML = '<p class="msg error">No se han podido cargar las insignias.</p>';
return;
}
if (r.datos.length === 0) {
caja.innerHTML = '<p class="vacio">Este usuario todavía no tiene insignias.</p>';
return;
}
caja.innerHTML = '<div class="rejilla">' + r.datos.map(i =>
'<div class="tarjeta-obra"><div style="font-size:2rem">' + esc(i.icono) + "</div><h3>" + esc(i.nombre)
+ "</h3><p>" + esc(i.descripcion) + "</p><small>Conseguida el "
+ esc(new Date(i.fecha).toLocaleDateString("es-ES")) + "</small></div>").join("") + "</div>";
}


cargar();
