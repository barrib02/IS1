const $ = id => document.getElementById(id);
const JSON_HEADERS = { "Content-Type": "application/json" };

let usuarioId = null;
let valoracionActualId = null;
let resenaActualId = null;
let obraCargadaId = null;

const estrellas = Shelfie.estrellas($("estrellas"), { onChange: actualizarResultado });

Shelfie.obtenerPerfil().then(perfil => { if (perfil) { usuarioId = perfil.id; } });

function mostrar(texto, correcto) {
	$("mensajeGuardado").textContent = texto;
	$("mensajeGuardado").className = "msg " + (correcto ? "ok" : "error");
}

function actualizarResultado() {
	const n = estrellas.get();
	$("resultado").textContent = n === 0
		? "Todavía no has seleccionado ninguna puntuación."
		: "Has seleccionado " + n + (n === 1 ? " estrella." : " estrellas.");
}

function contarPalabras() {
	const texto = $("textoResena").value.trim();
	const palabras = texto === "" ? 0 : texto.split(/\s+/).length;
	$("contadorPalabras").textContent = palabras + " / 200 palabras";
	$("contadorPalabras").style.color = palabras > 200 ? "var(--error)" : "inherit";
	return palabras;
}
$("textoResena").addEventListener("input", contarPalabras);

function limpiarFormulario() {
	valoracionActualId = null;
	resenaActualId = null;
	obraCargadaId = null;
	estrellas.set(0);
	$("textoResena").value = "";
	contarPalabras();
	actualizarResultado();
}

// Al cambiar el ID de la obra se vacía todo hasta que se vuelva a cargar.
$("obraId").addEventListener("input", function () {
	limpiarFormulario();
	$("resultado").textContent = "Pulsa Cargar valoración para consultar esta obra.";
});

function obraValida() {
	const obraId = Number($("obraId").value);
	if (!Number.isInteger(obraId) || obraId < 1) {
		mostrar("Introduce un ID de obra válido.", false);
		return null;
	}
	if (usuarioId === null) {
		mostrar("Inicia sesión para valorar obras.", false);
		return null;
	}
	return obraId;
}

$("cargarValoracion").addEventListener("click", async function () {
	const obraId = obraValida();
	if (obraId === null) { return; }

	limpiarFormulario();

	const [val, res] = await Promise.all([
		Shelfie.api("/api/valoraciones/obra/" + obraId + "/usuario/" + usuarioId),
		Shelfie.api("/api/resenas/obra/" + obraId + "/usuario/" + usuarioId)
	]);

	obraCargadaId = obraId;

	if (!val.ok || !val.datos) {
		mostrar("Esta obra todavía no tiene valoración. Puedes crear una nueva.", true);
		return;
	}

	valoracionActualId = val.datos.id;
	estrellas.set(val.datos.puntuacion);
	actualizarResultado();

	if (res.ok && res.datos) {
		resenaActualId = res.datos.id;
		$("textoResena").value = res.datos.texto;
		contarPalabras();
	}

	mostrar("¡Valoración cargada correctamente!", true);
});

$("guardarValoracion").addEventListener("click", async function () {
	const obraId = obraValida();
	if (obraId === null) { return; }

	const texto = $("textoResena").value.trim();

	if (obraCargadaId !== obraId) { mostrar("Primero pulsa Cargar valoración para esta obra.", false); return; }
	if (estrellas.get() === 0) { mostrar("Debes seleccionar las estrellas.", false); return; }
	if (contarPalabras() > 200) { mostrar("La reseña no puede superar las 200 palabras.", false); return; }

	$("guardarValoracion").disabled = true;

	try {
		const puntuacion = estrellas.get();

		// Estrellas: POST si es nueva, PUT si ya existía.
		const rVal = valoracionActualId === null
			? await Shelfie.api("/api/valoraciones", {
				method: "POST", headers: JSON_HEADERS,
				body: JSON.stringify({ usuarioId, obraId, puntuacion })
			})
			: await Shelfie.api("/api/valoraciones/" + valoracionActualId, {
				method: "PUT", headers: JSON_HEADERS,
				body: JSON.stringify({ puntuacion })
			});

		if (!rVal.ok) { throw new Error("Error al guardar las estrellas."); }
		valoracionActualId = rVal.datos.id;

		if (texto === "") {
			mostrar("¡Estrellas guardadas correctamente!", true);
			return;
		}

		// Reseña: igual, POST si es nueva y PUT si ya existía.
		const rRes = resenaActualId === null
			? await Shelfie.api("/api/resenas", {
				method: "POST", headers: JSON_HEADERS,
				body: JSON.stringify({ usuarioId, obraId, valoracionId: valoracionActualId, texto })
			})
			: await Shelfie.api("/api/resenas/" + resenaActualId, {
				method: "PUT", headers: JSON_HEADERS,
				body: JSON.stringify({ texto })
			});

		if (!rRes.ok) { throw new Error("Las estrellas se han guardado, pero la reseña no."); }
		resenaActualId = rRes.datos.id;
		mostrar("¡Estrellas y reseña guardadas correctamente!", true);

	} catch (error) {
		mostrar(error.message, false);
	} finally {
		$("guardarValoracion").disabled = false;
	}
});

$("eliminarValoracion").addEventListener("click", async function () {
	if (valoracionActualId === null) {
		mostrar("Primero carga una valoración para eliminarla.", false);
		return;
	}
	if (!confirm("¿Seguro que quieres eliminar las estrellas y la reseña?")) { return; }

	// Primero la reseña (si existe) y después la valoración.
	if (resenaActualId !== null) {
		const rRes = await Shelfie.api("/api/resenas/" + resenaActualId, { method: "DELETE" });
		if (!rRes.ok) { mostrar("No se ha podido eliminar la reseña.", false); return; }
	}

	const rVal = await Shelfie.api("/api/valoraciones/" + valoracionActualId, { method: "DELETE" });
	if (!rVal.ok) { mostrar("No se ha podido eliminar la valoración.", false); return; }

	const obraId = obraCargadaId;
	limpiarFormulario();
	obraCargadaId = obraId;   // la obra sigue cargada: se puede crear una valoración nueva
	mostrar("¡Valoración y reseña eliminadas correctamente!", true);
});
