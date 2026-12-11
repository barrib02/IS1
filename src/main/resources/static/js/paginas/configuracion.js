const $ = id => document.getElementById(id);
const JSON_HEADERS = { "Content-Type": "application/json" };
const MAX_BIO = 500;

function mostrar(texto, correcto) {
	$("msg").textContent = texto;
	$("msg").className = "msg " + (correcto ? "ok" : "error");
	window.scrollTo({ top: 0, behavior: "smooth" });
}

function textoError(r, defecto) {
	return typeof r.datos === "string" && r.datos ? r.datos : defecto;
}

function actualizarContador() {
	const n = $("biografia").value.length;
	$("contadorBio").textContent = n + " / " + MAX_BIO;
	$("contadorBio").className = n > MAX_BIO ? "contador excedido" : "contador";
}
$("biografia").addEventListener("input", actualizarContador);

let privacidadGuardada = null;

function textoPrivacidad() {

    const textos = {
        PUBLICO: "Cualquier usuario de Shelfie puede consultar tu perfil.",
        PRIVADO: "Solo tú puedes consultar tu perfil.",
        SOLO_AMIGOS: "Solo tus amigos podrán consultar tu perfil cuando esté disponible el sistema de amistad."
    };

    $("textoPrivacidad").textContent =
        textos[$("privacidadPerfil").value] || "";
}

$("privacidadPerfil").addEventListener("change", async function () {

    const privacidad = this.value;

    this.disabled = true;

    try {

        const r = await Shelfie.apiSesion(
            "/api/perfil/privacidad",
            {
                method: "PUT",
                headers: JSON_HEADERS,
                body: JSON.stringify({ privacidad })
            }
        );

        if (r.ok) {

            privacidadGuardada = privacidad;

            textoPrivacidad();

            mostrar("Privacidad actualizada correctamente.", true);

        } else {

            this.value = privacidadGuardada;

            textoPrivacidad();

            mostrar(
                textoError(r, "No se ha podido cambiar la privacidad."),
                false
            );
        }

    } catch (error) {

        this.value = privacidadGuardada;

        textoPrivacidad();

        mostrar("No se ha podido cambiar la privacidad.", false);

    } finally {

        this.disabled = false;
    }
});

async function cargar() {
	const r = await Shelfie.apiSesion("/api/perfil");
	if (!r.ok || !r.datos) { mostrar("No se ha podido cargar tu perfil.", false); return; }

	$("nombre").value = r.datos.nombre || "";
	$("biografia").value = r.datos.biografia || "";
	actualizarContador();
	privacidadGuardada = r.datos.privacidadPerfil
    || (r.datos.perfilPublico === false ? "PRIVADO" : "PUBLICO");

$("privacidadPerfil").value = privacidadGuardada;
$("privacidadPerfil").disabled = false;

textoPrivacidad();
	if (r.datos.bannerUrl) { $("previaBanner").src = r.datos.bannerUrl; }
	if (r.datos.fotoPerfilUrl) { $("previaFoto").src = r.datos.fotoPerfilUrl; }
}

// ---------- Nombre y biografía ----------
$("guardarNombre").addEventListener("click", async function () {
	const r = await Shelfie.apiSesion("/api/perfil/nombre",
		{ method: "PUT", headers: JSON_HEADERS, body: JSON.stringify({ nombre: $("nombre").value }) });
	r.ok ? mostrar("Nombre actualizado.", true) : mostrar(textoError(r, "No se ha podido guardar el nombre."), false);
});

$("guardarBio").addEventListener("click", async function () {
	if ($("biografia").value.length > MAX_BIO) {
		mostrar("La biografía no puede superar los 500 caracteres.", false);
		return;
	}
	const r = await Shelfie.apiSesion("/api/perfil/biografia",
		{ method: "PUT", headers: JSON_HEADERS, body: JSON.stringify({ biografia: $("biografia").value }) });
	r.ok ? mostrar("Biografía guardada correctamente.", true)
		: mostrar(textoError(r, "No se ha podido guardar la biografía."), false);
});

// ---------- Banner y foto ----------
async function subirImagen(ruta, inputId, imagenId) {
	const archivo = $(inputId).files[0];
	if (!archivo) { return; }
	if (!archivo.type.startsWith("image/")) { mostrar("El archivo debe ser una imagen.", false); return; }

	const datos = new FormData();
	datos.append("archivo", archivo);

	const r = await Shelfie.apiSesion("/api/perfil/" + ruta, { method: "POST", body: datos });

	if (r.ok && r.datos && r.datos.url) {
		$(imagenId).src = r.datos.url;
		mostrar("Imagen actualizada correctamente.", true);
	} else {
		mostrar(textoError(r, "No se ha podido subir la imagen."), false);
	}
	$(inputId).value = "";
}

$("subirBanner").addEventListener("click", () => $("archivoBanner").click());
$("subirFoto").addEventListener("click", () => $("archivoFoto").click());
$("archivoBanner").addEventListener("change", () => subirImagen("banner", "archivoBanner", "previaBanner"));
$("archivoFoto").addEventListener("change", () => subirImagen("foto", "archivoFoto", "previaFoto"));

// ---------- Eliminar cuenta ----------
$("eliminarCuenta").addEventListener("click", async function () {
	const password = $("passwordEliminar").value;
	if (!password) { mostrar("Escribe tu contraseña para confirmar.", false); return; }
	if (!confirm("¿Seguro que quieres eliminar tu cuenta? No se puede deshacer.")) { return; }

	$("eliminarCuenta").disabled = true;
	const r = await Shelfie.api("/api/cuenta/eliminar",
		{ method: "POST", headers: JSON_HEADERS, body: JSON.stringify({ password }) });

	if (r.ok) {
		window.location.href = "/registro.html";
	} else {
		$("eliminarCuenta").disabled = false;
		mostrar(textoError(r, "No se ha podido eliminar la cuenta."), false);
	}
});
async function cargarPaises() {

    try {

        const [lista, actual] = await Promise.all([
            Shelfie.apiSesion("/api/pais/disponibles"),
            Shelfie.apiSesion("/api/pais")
        ]);

        if (!lista.ok || !actual.ok
                || !Array.isArray(lista.datos)) {

            mostrar("No se han podido cargar los países.", false);
            return;
        }

        const selector = $("pais");

        selector.replaceChildren();

        lista.datos.forEach(pais => {

            const opcion = document.createElement("option");

            opcion.value = pais.codigo;
            opcion.textContent = pais.nombre;

            selector.appendChild(opcion);
        });

        selector.value = actual.datos.pais || "ES";

        selector.disabled = false;
        $("guardarPais").disabled = false;

    } catch (error) {

        mostrar("No se han podido cargar los países.", false);
    }
}

$("guardarPais").addEventListener("click", async function () {

    this.disabled = true;
    $("pais").disabled = true;

    try {

        const r = await Shelfie.apiSesion(
            "/api/pais",
            {
                method: "PUT",
                headers: JSON_HEADERS,
                body: JSON.stringify({
                    pais: $("pais").value
                })
            }
        );

        if (r.ok) {

            mostrar("País actualizado correctamente.", true);

        } else {

            mostrar("No se ha podido guardar el país.", false);
        }

    } catch (error) {

        mostrar("No se ha podido guardar el país.", false);

    } finally {

        this.disabled = false;
        $("pais").disabled = false;
    }
});


// ---------- Notificaciones (H5.1) ----------
let prefsNotifGuardadas = null;

function casillasNotif() {
return Array.from(document.querySelectorAll("[data-notif]"));
}

function mensajeNotif(texto, correcto) {
$("msgNotif").textContent = texto;
$("msgNotif").className = "msg " + (correcto ? "ok" : "error");
}

function pintarPrefsNotif(prefs) {
casillasNotif().forEach(c => { c.checked = !!prefs[c.dataset.notif]; });
const nav = document.querySelector('[data-notif="avisosNavegador"]');
if (nav) {
if (!("Notification" in window)) {
nav.checked = false;
nav.disabled = true;
} else if (Notification.permission !== "granted") {
nav.checked = false;
}
}
}

async function cargarNotif() {
const r = await Shelfie.apiSesion("/api/preferencias-notificaciones");
if (!r.ok || !r.datos) {
mensajeNotif("No se han podido cargar las preferencias de notificaciones.", false);
return;
}
prefsNotifGuardadas = r.datos;
casillasNotif().forEach(c => { c.disabled = false; });
pintarPrefsNotif(r.datos);
}

async function guardarNotif(cambiada) {
let aviso = null;
// Al activar los avisos del navegador pedimos permiso al usuario y guardamos su respuesta.
if (cambiada.dataset.notif === "avisosNavegador" && cambiada.checked) {
let permiso = ("Notification" in window) ? Notification.permission : "denied";
if (permiso === "default") {
permiso = await Notification.requestPermission();
}
if (permiso !== "granted") {
cambiada.checked = false;
aviso = "El navegador no permite los avisos. Actívalos en los ajustes del sitio para usarlos.";
}
}
const cuerpo = {};
casillasNotif().forEach(c => { cuerpo[c.dataset.notif] = c.checked; });
const r = await Shelfie.apiSesion("/api/preferencias-notificaciones",
{ method: "PUT", headers: JSON_HEADERS, body: JSON.stringify(cuerpo) });
if (r.ok) {
prefsNotifGuardadas = r.datos;
mensajeNotif(aviso || "Preferencias guardadas.", !aviso);
} else {
if (prefsNotifGuardadas) { pintarPrefsNotif(prefsNotifGuardadas); }
mensajeNotif("No se han podido guardar las preferencias.", false);
}
}

casillasNotif().forEach(c => c.addEventListener("change", () => guardarNotif(c)));
cargarNotif();

cargarPaises();

cargar();
