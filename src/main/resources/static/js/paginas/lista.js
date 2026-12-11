const $ = id => document.getElementById(id);
const listaId = new URLSearchParams(window.location.search).get("id");
let lista = null;
let estadosObras = new Map();

// Llama a la API. Sin sesión redirige al login; si hay error lanza su mensaje.
async function api(url, opciones) {
	const r = await Shelfie.api(url, opciones);

	if (r.status === 401 || r.status === 403) {
		window.location.href = "/login.html";
		throw new Error("Debes iniciar sesión.");
	}
	if (!r.ok) {
		throw new Error(typeof r.datos === "string" && r.datos ? r.datos : "Error " + r.status);
	}
	return r.datos;
}

function mostrar(texto, correcto) {
	$("mensaje").textContent = texto;
	$("mensaje").className = "msg " + (correcto ? "ok" : "error");
}

function crear(etiqueta, texto, clase) {
	const el = document.createElement(etiqueta);
	if (texto !== undefined) { el.textContent = texto; }
	if (clase) { el.className = clase; }
	return el;
}

function pintar() {
	$("nombreLista").textContent = lista.nombre;
	$("creadorLista").textContent = "Creador: " + lista.creador;
	$("descripcionLista").textContent = lista.descripcion || "";
	document.title = lista.nombre + " - Shelfie";

	$("visibilidad").textContent = lista.publica ? "Pública" : "Privada";
	$("visibilidad").className = lista.publica ? "chip genero" : "chip";

	const n = lista.obras.length;
	$("contador").textContent = " " + n + (n === 1 ? " obra" : " obras");

	const contenedor = $("obras");
	contenedor.innerHTML = "";

	if (n === 0) {
		contenedor.appendChild(crear("p", "Esta lista todavía no tiene obras.", "vacio"));
		return;
	}

	lista.obras.forEach(obra => {
		const fila = crear("div", undefined, "lista-fila");

		// Miniatura de la portada (si la obra tiene).
		if (obra.imagenUrl && obra.imagenUrl.startsWith("https://")) {
		    const mini = crear("img");
		    mini.src = obra.imagenUrl;
		    mini.alt = "";
		    mini.loading = "lazy";
		    mini.style.cssText = "width:40px;height:auto;border-radius:4px";
		    fila.appendChild(mini);
		}

		const titulo = crear("span", undefined, "titulo");
		const enlace = crear("a", obra.titulo);

		if (
		    obra.fuenteApi === "TMDB" &&
		    obra.idExterno != null &&
		    ["PELICULA", "SERIE"].includes(obra.tipo)
		) {
		    enlace.href = "/work.html?fuente=TMDB"
		        + "&tipo=" + encodeURIComponent(obra.tipo)
		        + "&idExterno=" + encodeURIComponent(obra.idExterno);
		} else {
		    enlace.href = "/work.html?id=" + encodeURIComponent(obra.id);
		}
		titulo.appendChild(enlace);
		fila.appendChild(titulo);

		fila.appendChild(crear("span", Shelfie.NOMBRE_TIPO[obra.tipo] || obra.tipo, "chip " + Shelfie.claseTipo(obra.tipo)));
		const estado = estadosObras.get(String(obra.id));

		if (estado === "NO_DISPONIBLE") {

		    fila.appendChild(
		        crear("span", "Estado no disponible", "chip")
		    );

		} else {

		    fila.appendChild(
		        EstadosShelfie.crearEtiqueta(obra.tipo, estado)
		    );
		}
		// Solo el dueño puede quitar obras.
		if (lista.mia) {
			const quitar = crear("button", "Quitar", "btn btn-peligro btn-peq");
			quitar.type = "button";
			quitar.addEventListener("click", () => quitarObra(obra));
			fila.appendChild(quitar);
		}

		contenedor.appendChild(fila);
	});
}

async function quitarObra(obra) {
	if (!confirm("¿Quitar \"" + obra.titulo + "\" de la lista?")) { return; }

	try {
		await api("/api/listas/" + listaId + "/obras/" + obra.id, { method: "DELETE" });
		await cargar();
		mostrar("Obra eliminada de la lista.", true);
	} catch (error) {
		mostrar(error.message, false);
	}
}

async function cargar() {

    lista = await api("/api/listas/" + listaId);

    const perfil = await api("/api/perfil");

    estadosObras = await EstadosShelfie.obtenerVarios(
        perfil.id,
        lista.obras.map(obra => obra.id)
    );

    pintar();
}

async function iniciar() {
	if (!listaId) {
		mostrar("Falta el identificador de la lista.", false);
		return;
	}
	try {
		await cargar();
	} catch (error) {
		mostrar(error.message, false);
	}
}

$("copiarEnlace").addEventListener("click", async function () {
	try {
		await navigator.clipboard.writeText(window.location.href);
		mostrar("Enlace copiado.", true);
	} catch (e) {
		mostrar("No se ha podido copiar el enlace.", false);
	}
});

$("compartir").addEventListener("click", async function () {
	if (!navigator.share) {
		mostrar("Tu navegador no permite compartir. Usa Copiar enlace.", false);
		return;
	}
	try {
		await navigator.share({
			title: lista ? lista.nombre : "Lista de Shelfie",
			text: "Mira esta lista de Shelfie",
			url: window.location.href
		});
	} catch (e) { /* el usuario canceló */ }
});

iniciar();
