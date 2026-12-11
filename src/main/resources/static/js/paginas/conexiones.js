const $ = id => document.getElementById(id);
const esc = Shelfie.esc;
const enc = encodeURIComponent;

const params = new URLSearchParams(window.location.search);
const idUsuario = params.get("id");
let tipo = params.get("tipo") === "seguidos" ? "seguidos" : "seguidores";

let nombre = "";
let peticion = 0;   // para ignorar respuestas antiguas si se cambia de pestaña rápido

function error(texto) {
	$("estado").className = "msg error";
	$("estado").textContent = texto;
	$("resultados").innerHTML = "";
}

function marcarPestana() {
	$("pestSeguidores").classList.toggle("activa", tipo === "seguidores");
	$("pestSeguidos").classList.toggle("activa", tipo === "seguidos");
	$("pestSeguidores").setAttribute("aria-pressed", String(tipo === "seguidores"));
	$("pestSeguidos").setAttribute("aria-pressed", String(tipo === "seguidos"));

	const etiqueta = tipo === "seguidores" ? "Seguidores" : "Seguidos";
	$("titulo").textContent = nombre ? etiqueta + " de " + nombre : etiqueta;
	document.title = etiqueta + (nombre ? " de " + nombre : "") + " - Shelfie";
}

async function cargarLista() {

	const miPeticion = ++peticion;
	marcarPestana();

	$("estado").className = "msg";
	$("estado").textContent = "Cargando…";
	$("resultados").innerHTML = "";

	const r = await Shelfie.apiSesion("/api/vista-usuario/" + enc(idUsuario) + "/" + tipo);

	if (miPeticion !== peticion) { return; }

	if (r.status === 403) {
		error("No tienes acceso a esta lista.");
		return;
	}
	if (!r.ok || !Array.isArray(r.datos)) {
		error("No se ha podido cargar la lista.");
		return;
	}

	$("estado").textContent = "";

	if (r.datos.length === 0) {
		$("resultados").innerHTML = '<p class="vacio">'
			+ (tipo === "seguidores" ? "Todavía no tiene seguidores." : "Todavía no sigue a nadie.") + "</p>";
		return;
	}

	$("resultados").innerHTML = r.datos.map(p => {
		const foto = p.fotoPerfilUrl
			? '<img class="mini-avatar" src="' + esc(Shelfie.miniatura(p.fotoPerfilUrl, 100)) + '" alt="">'
			: '<span class="mini-avatar"></span>';

		return '<div class="persona">' + foto
			+ '<span class="nombre"><a href="/usuario.html?id=' + enc(p.id) + '">' + esc(p.nombre) + "</a></span></div>";
	}).join("");
}

function cambiarPestana(nueva) {
	if (nueva === tipo) { return; }
	tipo = nueva;

	// Mantenemos la URL al día sin recargar la página.
	history.replaceState(null, "", "/conexiones.html?id=" + enc(idUsuario) + "&tipo=" + tipo);
	cargarLista();
}

$("pestSeguidores").addEventListener("click", () => cambiarPestana("seguidores"));
$("pestSeguidos").addEventListener("click", () => cambiarPestana("seguidos"));

async function iniciar() {

	if (!idUsuario) {
		error("Falta indicar el usuario.");
		return;
	}

	// Necesitamos el nombre y saber si hay acceso (la lista solo es visible con permiso).
	const v = await Shelfie.apiSesion("/api/vista-usuario/" + enc(idUsuario));

	if (v.status === 403) {
		error("Este perfil es privado.");
		return;
	}
	if (!v.ok || typeof v.datos !== "object" || v.datos === null) {
		error("No se ha podido cargar el usuario.");
		return;
	}

	nombre = v.datos.nombre;

	// Enlace de vuelta al perfil correcto (el propio o el de otro usuario).
	$("volver").href = v.datos.relacion === "PROPIO" ? "/perfil.html" : "/usuario.html?id=" + enc(idUsuario);

	if (!v.datos.puedeVerTodo) {
		marcarPestana();
		error("Las listas de " + nombre + " solo las ven sus amigos. Cuando acepte tu solicitud podrás verlas.");
		return;
	}

	cargarLista();
}

iniciar();
