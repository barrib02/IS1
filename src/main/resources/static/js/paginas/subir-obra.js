const $ = id => document.getElementById(id);
//Mismos límites que el servidor (el servidor vuelve a comprobarlos).
const FORMATOS_IMAGEN = ["image/jpeg", "image/png", "image/webp"];
const MAX_BYTES_IMAGEN = 5 * 1024 * 1024;

// Al elegir un archivo: lo validamos y mostramos la vista previa.
$("imagen").addEventListener("change", function () {
    const archivo = this.files[0];
    $("avisoImagen").textContent = "";

    if (!archivo) {                       // el usuario canceló la selección
        $("previaImagen").hidden = true;
        return;
    }
    if (!FORMATOS_IMAGEN.includes(archivo.type)) {
        $("avisoImagen").textContent = "La imagen debe ser JPG, PNG o WEBP.";
        this.value = "";                  // descartamos el archivo
        $("previaImagen").hidden = true;
        return;
    }
    if (archivo.size > MAX_BYTES_IMAGEN) {
        $("avisoImagen").textContent = "La imagen no puede superar los 5 MB.";
        this.value = "";
        $("previaImagen").hidden = true;
        return;
    }
    // URL temporal solo para mostrar la imagen en el navegador.
    $("previaImagen").src = URL.createObjectURL(archivo);
    $("previaImagen").hidden = false;
});

// Sube la foto elegida a la obra indicada. Devuelve true si todo fue bien o no había foto.
async function subirFoto(idObra) {
    const archivo = $("imagen").files[0];
    if (!archivo) { return true; }        // no eligió foto: nada que hacer

    const datos = new FormData();
    datos.append("archivo", archivo);     // el nombre debe coincidir con @RequestParam("archivo")

    // Sin cabecera Content-Type: el navegador la pone sola con el "boundary".
    const r = await Shelfie.apiSesion("/api/obras/" + idObra + "/imagen",
        { method: "POST", body: datos });

    if (!r.ok) {
        mostrar("La obra se ha guardado, pero la imagen no: "
            + textoError(r, "No se ha podido subir."), false);
        return false;
    }
    return true;
}

const JSON_HEADERS = { "Content-Type": "application/json" };

// Si la URL trae ?id=7 estamos EDITANDO la obra 7; si no, creando una nueva.
const obraId = Number(new URLSearchParams(window.location.search).get("id")) || null;


// Géneros disponibles según el tipo de obra.
const GENEROS_POR_TIPO = {
LIBRO: ["FANTASIA","CIENCIA_FICCION","TERROR","ROMANCE","CRIMEN","MISTERIO","DRAMA","THRILLER","COMEDIA","AVENTURA","ACCION","HISTORICO","JUVENIL","INFANTIL","ENSAYO","POESIA","AUTOAYUDA"],
PELICULA: ["ACCION","AVENTURA","ANIMACION","COMEDIA","CRIMEN","DOCUMENTAL","DRAMA","INFANTIL","FANTASIA","HISTORICO","TERROR","MUSICAL","MISTERIO","ROMANCE","CIENCIA_FICCION","THRILLER","BELICO","WESTERN"],
SERIE: ["ACCION","AVENTURA","ANIMACION","COMEDIA","CRIMEN","DOCUMENTAL","DRAMA","INFANTIL","FANTASIA","MISTERIO","ROMANCE","CIENCIA_FICCION","THRILLER","BELICO","TELENOVELA","ANIME","REALITY"],
VIDEOJUEGO: ["ACCION","AVENTURA","RPG","SHOOTER","ESTRATEGIA","PLATAFORMAS","PUZZLE","SIMULACION","DEPORTES","CARRERAS","SANDBOX","SURVIVAL","MULTIJUGADOR","TERROR","CIENCIA_FICCION","FANTASIA"]
};
const MAX_GENEROS = 5;
function generosSeleccionados() {
return Array.from(document.querySelectorAll("#generos input:checked")).map(i => i.value);
}
// Dibuja las casillas del tipo elegido y conserva las que sigan siendo válidas.
function pintarGeneros(marcados) {
const actuales = new Set(marcados || generosSeleccionados());
$("generos").innerHTML = (GENEROS_POR_TIPO[$("tipo").value] || []).map(g => `
<label style="display:inline-block;font-weight:normal;margin:0 12px 6px 0">
<input type="checkbox" value="${g}" style="width:auto" ${actuales.has(g) ? "checked" : ""}>
${Shelfie.esc(Shelfie.formatearEnum(g))}
</label>`).join("");
$("avisoGeneros").textContent = "";
}
$("generos").addEventListener("change", function (evento) {
if (generosSeleccionados().length > MAX_GENEROS) {
evento.target.checked = false;
$("avisoGeneros").textContent = "Solo puedes elegir " + MAX_GENEROS + " géneros.";
} else {
$("avisoGeneros").textContent = "";
}
});
$("tipo").addEventListener("change", () => pintarGeneros());

function mostrar(texto, correcto) {
	$("msg").textContent = texto;
	$("msg").className = "msg " + (correcto ? "ok" : "error");
}

// Texto de error del servidor, o uno genérico.
function textoError(r, defecto) {
	return typeof r.datos === "string" && r.datos ? r.datos : defecto;
}

// ---------- Modo edición: cargar la obra y comprobar permisos ----------
async function prepararEdicion() {
	$("tituloPagina").textContent = "Editar obra";
	$("guardar").textContent = "Guardar cambios";

	// La obra y su estado se piden a la vez. /validacion responde 403 si no eres el autor.
	const [obra, validacion] = await Promise.all([
		Shelfie.api("/work/" + obraId),
		Shelfie.apiSesion("/api/obras/" + obraId + "/validacion")
	]);

	if (!obra.ok) {
		$("formObra").hidden = true;
		$("avisos").innerHTML = '<p class="callout error">Esa obra no existe.</p>';
		return;
	}

	if (!validacion.ok) {
		$("formObra").hidden = true;
		$("avisos").innerHTML = '<p class="callout error">Solo el autor de la obra (o un moderador) puede editarla.</p>';
		return;
	}

	// Rellenamos el formulario con los datos actuales.
	$("titulo").value = obra.datos.titulo || "";
	$("autor").value = obra.datos.autor || "";
	$("tipo").value = obra.datos.tipo || "LIBRO";
	$("descripcion").value = obra.datos.descripcion || "";

		pintarGeneros(obra.datos.generos || []);

	let avisos = '<p class="callout">Si cambias algo, la obra volverá a <b>revisarse</b> por un moderador antes de aparecer como validada.</p>';

	if (obra.datos.imagenUrl) {
	    $("previaImagen").src = obra.datos.imagenUrl;
	    $("previaImagen").hidden = false;
	}

	// Si la rechazaron, mostramos el motivo para que sepa qué corregir.
	if (validacion.datos.estado === "RECHAZADA" && validacion.datos.justificacion) {
		avisos = '<p class="callout error"><b>Motivo del rechazo:</b> ' +
			Shelfie.esc(validacion.datos.justificacion) + '</p>' + avisos;
	}

	$("avisos").innerHTML = avisos;
}
//Guarda la búsqueda que ya ha sido comprobada.
let comprobacionRealizada = null;

// Genera el enlace a una obra existente.
function enlaceCoincidencia(obra) {

    if (obra.fuenteApi && obra.idExterno) {

        const parametros = new URLSearchParams({
            fuente: obra.fuenteApi,
            tipo: obra.tipo,
            idExterno: obra.idExterno
        });

        return "/work.html?" + parametros.toString();
    }

    return "/work.html?id=" +
        encodeURIComponent(obra.id);
}

// Reinicia la comprobación si cambia el título o el tipo.
function reiniciarComprobacion() {

    comprobacionRealizada = null;

    $("coincidencias").hidden = true;
    $("confirmarOriginal").checked = false;
    $("resultadosCoincidencias").innerHTML = "";

    if (!obraId) {
        $("guardar").textContent = "Comprobar y enviar";
    }
}

$("titulo").addEventListener("input", reiniciarComprobacion);
$("tipo").addEventListener("change", reiniciarComprobacion);

// Consulta Neon y la API correspondiente.
async function comprobarObra(cuerpo) {

    const clave = JSON.stringify([
        cuerpo.titulo.trim(),
        cuerpo.tipo
    ]);

    // Si ya se mostraron las coincidencias,
    // exigimos que el usuario las haya revisado.
    if (comprobacionRealizada === clave) {

        if (!$("confirmarOriginal").checked) {

            mostrar(
                "Revisa las coincidencias antes de continuar.",
                false
            );

            return false;
        }

        return true;
    }

    const parametros = new URLSearchParams({
        titulo: cuerpo.titulo.trim(),
        tipo: cuerpo.tipo
    });

    mostrar("Buscando obras existentes...", true);

    const r = await Shelfie.apiSesion(
        "/api/obras/comprobar?" + parametros.toString()
    );

    if (!r.ok || !Array.isArray(r.datos)) {

        mostrar(
            "No se ha podido comprobar el catálogo. " +
            "Inténtalo de nuevo antes de registrar la obra.",
            false
        );

        return false;
    }

    // Evitamos utilizar una comprobación antigua
    // si se modificó el formulario durante la consulta.
    if (
        $("titulo").value.trim() !== cuerpo.titulo.trim() ||
        $("tipo").value !== cuerpo.tipo
    ) {
        reiniciarComprobacion();
        mostrar("El formulario ha cambiado. Comprueba de nuevo.", false);
        return false;
    }

    // No se han encontrado coincidencias.
    if (r.datos.length === 0) {
        return true;
    }

    const contenedor = $("resultadosCoincidencias");

    contenedor.innerHTML = "";

    r.datos.forEach(obra => {

        const fila = document.createElement("div");

        fila.style.display = "flex";
        fila.style.alignItems = "center";
        fila.style.gap = "15px";
        fila.style.marginBottom = "15px";

        if (
            obra.imagenUrl &&
            obra.imagenUrl.startsWith("https://")
        ) {

            const imagen = document.createElement("img");

            imagen.src = obra.imagenUrl;
            imagen.alt = "";
            imagen.width = 55;
            imagen.loading = "lazy";
            imagen.style.borderRadius = "5px";

            fila.appendChild(imagen);
        }

        const informacion = document.createElement("div");

        const enlace = document.createElement("a");

        enlace.href = enlaceCoincidencia(obra);
        enlace.target = "_blank";
        enlace.rel = "noopener noreferrer";
        enlace.textContent = obra.titulo;

        informacion.appendChild(enlace);

        const origen = document.createElement("p");

        origen.textContent =
            (Shelfie.NOMBRE_TIPO[obra.tipo] || obra.tipo) +
            " · " +
            (obra.fuenteApi || "Catálogo de Shelfie");

        informacion.appendChild(origen);

        fila.appendChild(informacion);
        contenedor.appendChild(fila);
    });

    comprobacionRealizada = clave;

    $("coincidencias").hidden = false;
    $("confirmarOriginal").checked = false;
    $("guardar").textContent = "Enviar obra para validación";

    mostrar(
        "Hemos encontrado posibles coincidencias. Revísalas.",
        true
    );

    return false;
}

// ---------- Guardar (crear o editar) ----------
// ---------- Guardar (crear o editar) ----------
$("formObra").addEventListener("submit", async function (evento) {

    evento.preventDefault();

	const cuerpo = {
	titulo: $("titulo").value.trim(),
	autor: $("autor").value,
	tipo: $("tipo").value,
	descripcion: $("descripcion").value,
	generos: generosSeleccionados()
	};

    if (!cuerpo.titulo) {

        mostrar("Introduce un título.", false);

        return;
    }

    $("guardar").disabled = true;

    try {

        // Solo comprobamos las obras nuevas.
        if (!obraId) {

            const puedeContinuar = await comprobarObra(cuerpo);

            if (!puedeContinuar) {
                return;
            }
            cuerpo.coincidenciasRevisadas =
                comprobacionRealizada === JSON.stringify([
                    cuerpo.titulo.trim(),
                    cuerpo.tipo
                ]) && $("confirmarOriginal").checked;
        }

        // Conservamos el sistema de registro y edición existente.
        const r = await Shelfie.apiSesion(
            obraId ? "/api/obras/" + obraId : "/api/obras",
            {
                method: obraId ? "PUT" : "POST",
                headers: JSON_HEADERS,
                body: JSON.stringify(cuerpo)
            }
        );

        if (!r.ok) {

            if (!obraId && r.status === 409) {

                reiniciarComprobacion();

                mostrar(
                    "Debes comprobar nuevamente las obras existentes.",
                    false
                );

                return;
            }

            if (!obraId && r.status === 503) {

                mostrar(
                    "La API no está disponible. Inténtalo más tarde.",
                    false
                );

                return;
            }

            mostrar(
                textoError(r, "No se ha podido guardar la obra."),
                false
            );

            return;
        }

     // La obra ya está guardada: ahora subimos su foto (si la hay).
        const fotoOk = await subirFoto(r.datos.id);
        if (!fotoOk) { return; }   // el aviso ya se ha mostrado

        const texto = obraId
            ? "Cambios guardados. La obra volverá a ser revisada por un moderador."
            : "Obra enviada para validación.";

        $("msg").className = "msg ok";

        $("msg").innerHTML = Shelfie.esc(texto) +
            ' <a href="/estado-validacion.html?id=' +
            Number(r.datos.id) +
            '">Ver estado de validación</a>';

        if (!obraId) {

			$("formObra").reset();
			$("previaImagen").hidden = true;
			pintarGeneros([]);
			reiniciarComprobacion();
        }

    } catch (error) {

        mostrar(
            "No se ha podido completar la operación. Inténtalo de nuevo.",
            false
        );

    } finally {

        $("guardar").disabled = false;
    }
});

if (obraId) {
prepararEdicion();
} else {
pintarGeneros([]);
reiniciarComprobacion();
}
