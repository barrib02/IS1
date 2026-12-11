const $ = id => document.getElementById(id);
const enc = encodeURIComponent;

let modo = "obras";        // "obras" o "listas"
let numeroPeticion = 0;    // sirve para ignorar respuestas antiguas
let controladorSug = null; // permite cancelar la petición de sugerencias anterior

const NOMBRE_TIPO = Shelfie.NOMBRE_TIPO;
const NOMBRE_PLURAL = { LIBRO: "libros", PELICULA: "películas", SERIE: "series", VIDEOJUEGO: "videojuegos" };

// ---------- Cambio de pestaña ----------
const PLACEHOLDER = { obras: "Busca por título…", listas: "Busca una lista…", usuarios: "Busca un usuario…", creadores: "Busca un director, autor o desarrollador…" };

function cambiarModo(nuevo) {
	modo = nuevo;
	["obras", "listas", "usuarios", "creadores"].forEach(m => {
		const boton = $("modo" + m[0].toUpperCase() + m.slice(1));
		boton.classList.toggle("activa", m === nuevo);
		boton.setAttribute("aria-pressed", String(m === nuevo));
	});
	$("tipo").hidden = (nuevo !== "obras");
	$("idioma").hidden = (nuevo !== "obras");
	$("titulo").placeholder = PLACEHOLDER[nuevo];
	ocultarSugerencias();
	ejecutar();
}

// ---------- Petición común ----------
// Devuelve un array (vacío si hay error) y escribe el estado en pantalla.
async function pedir(url) {
	$("estado").className = "msg";
	$("estado").textContent = "Cargando…";

	const r = await Shelfie.api(url);

	if (r.status === 401 || r.status === 403) {
		$("estado").className = "msg error";
		$("estado").innerHTML = 'Inicia sesión para ver las listas y usuarios. <a href="/login.html">Iniciar sesión</a>';
		return [];
	}
	if (!r.ok || !Array.isArray(r.datos)) {
		$("estado").className = "msg error";
		$("estado").textContent = "No se ha podido cargar. Inténtalo de nuevo.";
		return [];
	}

	$("estado").textContent = "";
	return r.datos;
}

// Avisa a los lectores de pantalla de cuántos resultados hay (la zona #estado es role="status").
function anunciarResultados(datos) {
	if (!Array.isArray(datos) || datos.length === 0) { return; }
	$("estado").className = "msg";
	$("estado").textContent = datos.length === 1 ? "1 resultado" : datos.length + " resultados";
}

// ---------- Buscar (botón, Intro o cambio de filtro) ----------
async function ejecutar() {

    const texto = $("titulo").value.trim();
    const tipo = $("tipo").value;
    const idioma = $("idioma").value;
    const miPeticion = ++numeroPeticion;
    cargarRecomendaciones();
    ocultarSugerencias();

    let datos;

    if (modo === "obras") {

        if (!texto) {

            $("encabezado").textContent = tipo
                ? "Descubre " + NOMBRE_PLURAL[tipo]
                : "Descubre";

            datos = await pedir(
                "/explorar/estantes"
                + (tipo ? "?tipo=" + enc(tipo) : "")
            );

            if (miPeticion === numeroPeticion) {
                pintarEstantes(datos);
            }

        } else {

            $("encabezado").textContent = "Resultados";

            const parametros = new URLSearchParams({
                titulo: texto
            });

            if (tipo) {
                parametros.set("tipo", tipo);
            }
            if (idioma) {
                parametros.set("idioma", idioma);
            }

            datos = await pedir(
                "/search?" + parametros.toString()
            );

            if (miPeticion === numeroPeticion) {
                pintarObras(datos);
                anunciarResultados(datos);
            }
        }

    } else if (modo== "listas"){

        if (!texto) {

            $("encabezado").textContent = "Listas públicas";

            datos = await pedir("/api/listas/publicas");

        } else {

            $("encabezado").textContent = "Resultados";

            datos = await pedir(
                "/api/listas/buscar?texto=" + enc(texto)
            );
        }

        if (miPeticion === numeroPeticion) {
            pintarListas(datos);
            anunciarResultados(datos);
        }
		} else if (modo === "creadores") {
		$("encabezado").textContent = "Creadores";
		if (texto.length < 2) {
		$("estado").textContent = "";
		$("resultados").className = "rejilla";
		$("resultados").innerHTML = '<p class="vacio">Escribe al menos 2 letras para buscar creadores.</p>';
		return;
		}
		datos = await pedir("/api/creadores/buscar?texto=" + enc(texto));
		if (miPeticion === numeroPeticion) {
		pintarCreadores(datos);
		anunciarResultados(datos);
		}
		} else {
		$("encabezado").textContent = "Usuarios";

        if (texto.length < 2) {
            $("estado").textContent = "";
            $("resultados").className = "rejilla";
            $("resultados").innerHTML = '<p class="vacio">Escribe al menos 2 letras para buscar usuarios.</p>';
            return;
        }

        datos = await pedir("/api/perfil/buscar?texto=" + enc(texto));

        if (miPeticion === numeroPeticion) {
            pintarUsuarios(datos);
            anunciarResultados(datos);
        }
    }
}

// ---------- Pintar resultados ----------

/**
 * Genera el enlace de una obra.
 * Las obras de Neon utilizan su ID interno.
 * Las obras externas de TMDB utilizan su ID externo.
 */

 function enlaceObra(obra) {
	    if (
	        obra.idExterno &&
	        (
	            (obra.fuenteApi === "GOOGLE_BOOKS" &&
	                obra.tipo === "LIBRO") ||

	            (obra.fuenteApi === "TMDB" &&
	                ["PELICULA", "SERIE"].includes(obra.tipo)) ||

	            (obra.fuenteApi === "RAWG" &&
	                obra.tipo === "VIDEOJUEGO")
	        )
	    ) {
	    	const parametros = new URLSearchParams({
	    	    fuente: obra.fuenteApi,
	    	    tipo: obra.tipo,
	    	    idExterno: obra.idExterno
	    	});

	    	if (obra.fuenteApi === "TMDB") {
	    	    parametros.set("idioma", $("idioma").value || "es");
	    	}

	    	return "/work.html?" + parametros.toString();
	    }

	    if (obra.id != null) {
	        return "/work.html?id=" + encodeURIComponent(obra.id);
	    }

	    return "/search.html";
	}
 function pintarObras(obras) {

	    const caja = $("resultados");
	    caja.className = "rejilla";

	    if (obras.length === 0) {
	        caja.innerHTML =
	            '<p class="vacio">No hay obras con esos criterios. Prueba con otro título o quita el filtro de tipo.</p>';
	        return;
	    }

	    caja.innerHTML = obras.map(o => `
	        <article class="tarjeta-obra ${Shelfie.claseTipo(o.tipo)}">

	            ${portadaObra(o)}

	            ${Shelfie.chipTipo(o.tipo)}

	            <h3>
	                <a href="${enlaceObra(o)}">
	                    ${Shelfie.esc(o.titulo)}
	                </a>
	            </h3>

	        </article>
	    `).join("");
	}
//Genera la portada de una obra cuando está disponible.
function portadaObra(obra) {

    const imagen = obra.imagenUrl || obra.portada;

    if (!imagen) {
        return "";
    }

    const url = imagen.replace(/^http:/, "https:");

    if (!url.startsWith("https://")) {
        return "";
    }

    return `
        <a href="${enlaceObra(obra)}">
            <img
                class="portada-obra"
                src="${Shelfie.esc(Shelfie.imagenOptimizada(url, 500))}"
                alt="Portada de ${Shelfie.esc(obra.titulo)}"
                loading="lazy">
        </a>
    `;
}

function pintarListas(listas) {
	const caja = $("resultados");
		caja.className = "rejilla";
	if (listas.length === 0) {
		caja.innerHTML = '<p class="vacio">No hay listas públicas con esos criterios.</p>';
		return;
	}
	caja.innerHTML = listas.map(l => `
		<article class="tarjeta-obra">
			<h3><a href="/lista.html?id=${l.id}">${Shelfie.esc(l.nombre)}</a></h3>
			<p>Creada por ${Shelfie.esc(l.creador)}</p>
			<p>${Shelfie.esc(l.descripcion || "")}</p>
		</article>`).join("");
}

function pintarCreadores(lista) {
const caja = $("resultados");
caja.className = "rejilla";
if (lista.length === 0) {
caja.innerHTML = '<p class="vacio">No se han encontrado creadores con ese nombre.</p>';
return;
}
caja.innerHTML = lista.map(c => {
const url = c.fuente === "SHELFIE"
? "/creador.html?id=" + enc(c.id)
: "/creador.html?" + new URLSearchParams({ fuente: c.fuente, id: c.id }).toString();
return `
<article class="tarjeta-obra">
<h3><a href="${Shelfie.esc(url)}">${Shelfie.esc(c.nombre)}</a></h3>
<p>${Shelfie.esc(c.rol)}</p>
</article>`;
}).join("");
}

function pintarUsuarios(usuarios) {
	const caja = $("resultados");
	caja.className = "rejilla";

	if (usuarios.length === 0) {
		caja.innerHTML = '<p class="vacio">No se han encontrado usuarios con ese nombre.</p>';
		return;
	}

	caja.innerHTML = usuarios.map(u => {
		const foto = (u.fotoPerfilUrl || "").replace(/^http:/, "https:");
		const avatar = foto.startsWith("https://")
			? `<img class="avatar-usuario" src="${Shelfie.esc(Shelfie.imagenOptimizada(foto, 160))}" alt="Foto de ${Shelfie.esc(u.nombre)}" loading="lazy">`
			: "";
		const etiqueta = u.privacidadPerfil === "SOLO_AMIGOS" ? "Solo amigos" : "Perfil público";

		return `
			<article class="tarjeta-obra">
				${avatar}
				<h3><a href="/usuario.html?id=${encodeURIComponent(u.id)}">${Shelfie.esc(u.nombre)}</a></h3>
				<p>${etiqueta}</p>
			</article>`;
	}).join("");
}

//Pinta los estantes con obras externas e internas.
function pintarEstantes(estantes) {

    const caja = $("resultados");
    caja.className = "";

    if (estantes.length === 0) {
        caja.innerHTML =
            '<p class="vacio">Todavía no hay obras para descubrir.</p>';
        return;
    }

    caja.innerHTML = estantes.map(e => `
        <section class="estante">

            <h2>${Shelfie.esc(e.titulo)}</h2>

            <p class="subtitulo">
                ${Shelfie.esc(e.subtitulo)}
            </p>

            <div class="fila">

                ${e.obras.map(o => `
                    <article class="tarjeta-obra ${Shelfie.claseTipo(o.tipo)}">

                        ${portadaObra(o)}

                        ${Shelfie.chipTipo(o.tipo)}

                        <h3>
                            <a href="${enlaceObra(o)}">
                                ${Shelfie.esc(o.titulo)}
                            </a>
                        </h3>

                    </article>
                `).join("")}

            </div>

        </section>
    `).join("");
}

// ---------- Sugerencias mientras se escribe ----------
function ocultarSugerencias() {
	$("sugerencias").hidden = true;
	$("sugerencias").innerHTML = "";
}



async function sugerir() {

	if (modo === "creadores") {
	ocultarSugerencias();
	return;
	}

	const texto = $("titulo").value.trim();
	if (controladorSug) {
	    controladorSug.abort();
	}

	if (texto.length < (modo === "obras" ? 3 : 2)) {

	    ocultarSugerencias();
	    return;
	}
	// Cancelamos la petición anterior si seguía en curso.
	if (controladorSug) { controladorSug.abort(); }
	controladorSug = new AbortController();

	const parametrosSug = new URLSearchParams({
	    texto: texto
	});

	if (modo === "obras") {

	    const tipo = $("tipo").value;
	    const idioma = $("idioma").value;

	    if (tipo) {
	        parametrosSug.set("tipo", tipo);
	    }

	    if (idioma) {
	        parametrosSug.set("idioma", idioma);
	    }
	}

	const url = modo === "obras"
	    ? "/sugerencias?" + parametrosSug.toString()
	    : modo === "listas"
	        ? "/api/listas/sugerencias?texto=" + enc(texto)
	        : "/api/perfil/buscar?texto=" + enc(texto);

	try {
		const r = await Shelfie.api(url, { signal: controladorSug.signal });
		if (!r.ok || !Array.isArray(r.datos) || r.datos.length === 0) { ocultarSugerencias(); return; }


		$("sugerencias").innerHTML = r.datos.map(item => {

		    // Las sugerencias de listas mantienen su funcionamiento.
		    if (modo === "listas") {
		        return `<a href="/lista.html?id=${item.id}">
		            ${Shelfie.esc(item.nombre)}
		        </a>`;
		    }

		    if (modo === "usuarios") {
		        return `<a href="/usuario.html?id=${encodeURIComponent(item.id)}">
		            ${Shelfie.esc(item.nombre)}
		        </a>`;
		    }

		    // Las obras guardadas en Neon tienen un ID interno.
		    if (item.id != null) {
		    	return `<a href="${Shelfie.esc(enlaceObra(item))}">
		            ${Shelfie.esc(item.titulo)}
		        </a>`;
		    }

		    // Las obras externas todavía no tienen ficha propia.
		    // Al seleccionarlas, mostramos sus resultados de búsqueda.
		    return `<a href="#" class="sugerencia-externa"
		        data-titulo="${Shelfie.esc(item.titulo)}">
		        ${Shelfie.esc(item.titulo)}
		        (${Shelfie.esc(Shelfie.NOMBRE_TIPO[item.tipo] || item.tipo)})
		    </a>`;

		}).join("");

		$("sugerencias").hidden = false;
	} catch (e) {
		// AbortError: la petición se canceló a propósito; no hay que hacer nada.
	}
}


//Permite seleccionar sugerencias de obras externas.
$("sugerencias").addEventListener("click", e => {

 const enlace = e.target.closest(".sugerencia-externa");

 if (!enlace) return;

 e.preventDefault();

 // Copiamos el título seleccionado al buscador.
 $("titulo").value = enlace.dataset.titulo;

 // Mostramos los resultados de esa búsqueda.
 ejecutar();
});

let numeroPeticionRecomendaciones = 0;

function mostrarRecomendacionesEnGeneral() {

    return modo === "obras"
        && !$("titulo").value.trim()
        && !$("tipo").value
        && !$("idioma").value;
}

async function cargarRecomendaciones() {

    const miPeticion = ++numeroPeticionRecomendaciones;

    const seccion = $("seccionRecomendaciones");
    const caja = $("recomendaciones");

    seccion.hidden = true;

    if (!mostrarRecomendacionesEnGeneral()) {
        return;
    }

    try {

        const respuesta = await Shelfie.api(
            "/api/recomendaciones"
        );

        if (miPeticion !== numeroPeticionRecomendaciones
                || !mostrarRecomendacionesEnGeneral()) {
            return;
        }

        if (!respuesta.ok
                || !Array.isArray(respuesta.datos)
                || respuesta.datos.length === 0) {

            return;
        }

        caja.innerHTML = respuesta.datos.map(o => `

            <article class="tarjeta-obra
                    ${Shelfie.claseTipo(o.tipo)}">

                ${portadaObra(o)}

                ${Shelfie.chipTipo(o.tipo)}

                <h3>
                    <a href="${Shelfie.esc(enlaceObra(o))}">
                        ${Shelfie.esc(o.titulo)}
                    </a>
                </h3>

                <p class="msg">
                    ${Shelfie.esc(
                        (o.generosCompartidos || [])
                            .map(g => g.replace(/_/g, " "))
                            .join(" · ")
                    )}
                </p>

            </article>

        `).join("");

        seccion.hidden = false;

    } catch (error) {

        if (miPeticion === numeroPeticionRecomendaciones) {
            seccion.hidden = true;
        }
    }
}
// ---------- Eventos ----------
$("buscar").addEventListener("click", ejecutar);
$("modoObras").addEventListener("click", () => cambiarModo("obras"));
$("modoListas").addEventListener("click", () => cambiarModo("listas"));
$("modoUsuarios").addEventListener("click", () => cambiarModo("usuarios"));
$("modoCreadores").addEventListener("click", () => cambiarModo("creadores"));
$("tipo").addEventListener("change", ejecutar);                      // filtrar al elegir tipo
$("idioma").addEventListener("change", ejecutar);
const sugerirConRetraso = Shelfie.debounce(sugerir, 700);

$("titulo").addEventListener("input", () => {

    if (controladorSug) {
        controladorSug.abort();
    }

    ocultarSugerencias();

    sugerirConRetraso();
});
$("titulo").addEventListener("keydown", e => {
	if (e.key === "Enter") { e.preventDefault(); ejecutar(); }       // buscar con Intro
	if (e.key === "Escape") { ocultarSugerencias(); }
});

// Cerrar las sugerencias al pulsar fuera del buscador.
document.addEventListener("click", e => {
	if (!e.target.closest(".campo-sug")) { ocultarSugerencias(); }
});
const params = new URLSearchParams(window.location.search);

//Aplicar el tipo de obra seleccionado desde la barra superior.
if (params.get("tipo")) {
 $("tipo").value = params.get("tipo");
}

//Mostrar la búsqueda de usuarios únicamente en General.
if (params.get("tipo")) {
 $("modoUsuarios").style.display = "none";
}

//Aplicar el texto del buscador superior.
if (params.get("q")) {
 $("titulo").value = params.get("q");
}
window.addEventListener("pageshow", evento => {

    if (evento.persisted) {
        cargarRecomendaciones();
    }
});
ejecutar();
