        const $ = id => document.getElementById(id);



        let obraId = null;

        const idInicial = new URLSearchParams(
            window.location.search
        ).get("id");

        if (idInicial !== null && /^[0-9]+$/.test(idInicial)) {
            const idNumerico = Number(idInicial);

            if (Number.isSafeInteger(idNumerico) && idNumerico > 0) {
                obraId = idNumerico;
            }
        }


        console.log("URL actual:", window.location.href);
        console.log("ID de la obra:", obraId);

        const parametrosObra = new URLSearchParams(window.location.search);
        const fuenteExterna = parametrosObra.get("fuente");
        const tipoExterno = parametrosObra.get("tipo");
        const idExterno = parametrosObra.get("idExterno");
        const idiomaFicha =
            parametrosObra.get("idioma") === "en" ? "en" : "es";

        const JSON_HEADERS = {
            "Content-Type": "application/json"
        };

        let usuarioId = null;
        let valoracionId = null;
        let resenaId = null;
        let estrellas = null;
        let tipoObra = null;
        let todasLasResenas = [];
        let visibles = 3;
     // Idioma de la obra externa obtenido desde la API.
        let idiomaExterno = null;
        let generosExternos = [];
        let metadatosExternosEnviados = false;

        // Crea un elemento con texto seguro.
        function crear(etiqueta, texto, clase) {
            const el = document.createElement(etiqueta);

            if (texto !== undefined) {
                el.textContent = texto;
            }

            if (clase) {
                el.className = clase;
            }

            return el;
        }

        // Muestra mensajes bajo los formularios.
        function mostrar(texto, correcto, id) {
            const msg = $(id || "msg");
            msg.textContent = texto;
            msg.className = "msg " + (correcto ? "ok" : "error");
        }

        // Obtiene el mensaje de error del servidor.
        function textoError(r, defecto) {
            return typeof r.datos === "string" && r.datos
                ? r.datos
                : defecto;
        }

        // ======================================================
        // 1) FICHA EXTERNA DE TMDB
        // ======================================================

        /**
         * Consulta TMDB y muestra la ficha de una película o serie.
         * No guarda automáticamente la obra en Neon.
         */
        async function cargarFichaTmdb() {

            // Validamos la referencia externa.
            if (
                fuenteExterna !== "TMDB" ||
                !["PELICULA", "SERIE"].includes(tipoExterno) ||
                !/^[0-9]+$/.test(idExterno || "")
            ) {
                $("contenido").textContent =
                    "La referencia de TMDB no es válida.";
                return;
            }

            // Seleccionamos el endpoint correspondiente.
            const ruta = tipoExterno === "PELICULA"
                ? "/api/tmdb/pelicula/"
                : "/api/tmdb/serie/";

            const respuesta = await Shelfie.api(
            	    ruta + encodeURIComponent(idExterno)
            	    + "?idioma=" + encodeURIComponent(idiomaFicha)
            	);

            if (!respuesta.ok || !respuesta.datos) {
                $("contenido").textContent =
                    "No se ha podido cargar la información de TMDB.";
                return;
            }

            const datos = respuesta.datos;
         // Guardamos el idioma original de la pelicula o serie.
            idiomaExterno = datos.original_language || null;
            generosExternos = (datos.genres || [])
            .map(g => g.name)
            .filter(Boolean);
            // Consultamos las plataformas disponibles en España.
            const rutaPlataformas = tipoExterno === "PELICULA"
                ? "/api/tmdb/pelicula/"
                : "/api/tmdb/serie/";

            const respuestaPlataformas = await Shelfie.api(
                rutaPlataformas +
                encodeURIComponent(idExterno) +
                "/plataformas"
            );

            // Seleccionamos únicamente la disponibilidad española.
            let paisDisponibilidad = "ES";

try {

    const respuestaPais = await Shelfie.api("/api/pais");

    if (respuestaPais.ok && respuestaPais.datos?.pais) {

        paisDisponibilidad = respuestaPais.datos.pais;
    }

} catch (error) {
    // España como país predeterminado.
}

const nombrePais = new Intl.DisplayNames(
    ["es"],
    { type: "region" }
).of(paisDisponibilidad);

const disponibilidadES = respuestaPlataformas.ok
    ? respuestaPlataformas.datos?.results?.[paisDisponibilidad]
    : null;

            // Generamos las etiquetas de cada plataforma.
            function pintarProveedores(proveedores) {
                if (!Array.isArray(proveedores) || proveedores.length === 0) {
                    return '<p class="vacio">Sin información disponible.</p>';
                }

                return proveedores.map(proveedor => `
                    <span class="chip">
                        ${Shelfie.esc(proveedor.provider_name)}
                    </span>
                `).join(" ");
            }

            const plataformasHTML = disponibilidadES
                ? `
                    <h3>Dónde ver en ${Shelfie.esc(nombrePais)}</h3>

                    <p><b>Suscripción:</b></p>
                    <div>${pintarProveedores(disponibilidadES.flatrate)}</div>

                    <p><b>Alquiler:</b></p>
                    <div>${pintarProveedores(disponibilidadES.rent)}</div>

                    <p><b>Compra:</b></p>
                    <div>${pintarProveedores(disponibilidadES.buy)}</div>

                    ${
                        disponibilidadES.link
                            ? `<p>
                                <a href="${Shelfie.esc(disponibilidadES.link)}"
                                   target="_blank"
                                   rel="noopener noreferrer">
                                    Consultar disponibilidad
                                </a>
                               </p>`
                            : ""
                    }
                `
                : `
                    <h3>Dónde ver en ${Shelfie.esc(nombrePais)}</h3>
                    <p class="vacio">
                        No hay información de plataformas disponible
                        para España en TMDB.
                    </p>
                `;


            // Adaptamos los datos recibidos de TMDB.
            const obra = {
                titulo: datos.title || datos.name || "Sin título",
                tipo: tipoExterno,
                autor: "No especificado",
                anio: (
                    datos.release_date ||
                    datos.first_air_date ||
                    ""
                ).slice(0, 4),
                descripcion:
                    datos.overview || "Sin descripción disponible.",
                generos: (datos.genres || []).map(g => g.name)
            };

            document.title = obra.titulo + " - Shelfie";

            // Mostramos los géneros como etiquetas.
            const generos = obra.generos.length
                ? obra.generos.map(g =>
                    `<span class="chip genero">${Shelfie.esc(g)}</span>`
                ).join("")
                : "Sin géneros indicados";

            // Construimos el cartel de la película o serie.
            const poster = datos.poster_path
    ? `<img
        src="https://image.tmdb.org/t/p/w342${encodeURI(datos.poster_path)}"
        alt="Cartel de ${Shelfie.esc(obra.titulo)}"
        class="ficha-tmdb-poster"
       >`
    : "";

            // Cartel a la izquierda.
            // Tipo, año, géneros y sinopsis a la derecha.
            $("contenido").innerHTML = `
                <article class="tarjeta">

            	<div class="titulo-fila">
                <h1>${Shelfie.esc(obra.titulo)}</h1>
                <span id="zona-fav"></span>
            </div>

                    <div class="ficha-tmdb-contenido">

                        <div>
                            ${poster}
                        </div>

                        <div class="ficha-tmdb-datos">

                            <p>
                                <b>Tipo:</b>
                                ${Shelfie.chipTipo(obra.tipo)}
                            </p>

                            <p>
                                <b>Año:</b>
                                ${Shelfie.esc(obra.anio || "Desconocido")}
                            </p>

                            <p>
                                <b>Géneros:</b>
                                ${generos}
                            </p>

                            <h3>Sinopsis</h3>

                            <p>
                                ${Shelfie.esc(obra.descripcion)}
                            </p>

                            <hr style="margin:24px 0;border:0;border-top:1px solid var(--borde)">

                            ${plataformasHTML}


                        </div>

                    </div>

                    <p class="msg" style="margin-top:20px">
                        Información obtenida de TMDB.
                    </p>

                </article>

                `;
								cargarSimilaresExternas();
								cargarCreadoresExternos();
								consultarReferenciaExterna()
								.then(id => { if (id !== null) cargarResenasComunidad(); })
								.catch(() => {});
                // Mostramos las interacciones solo si hay sesión iniciada.
                const perfil = await Shelfie.obtenerPerfil();

                if (!perfil) {
                    const aviso = document.createElement("p");
                    aviso.innerHTML =
                        'Inicia sesión para valorar, reseñar y guardar esta obra. ' +
                        '<a href="/login.html">Iniciar sesión</a>';

                    $("contenido").appendChild(aviso);
                    return;
                }


                usuarioId = perfil.id;
                tipoObra = tipoExterno;

                // Mostramos el formulario de experiencia en TMDB.
                $("contenido").appendChild(obtenerFormularioExperiencia());

                prepararExperiencia();

                if (tipoObra === "SERIE") {
                    await prepararProgresoSerie(datos);
                }

                // Comprobamos si la obra ya tiene una referencia en Neon.
                try {
                    const referenciaExistente = await consultarReferenciaExterna();

                    if (referenciaExistente !== null) {
                        await Promise.all([
                            cargarInteracciones(),
                            cargarProgreso()
                        ]);
                    }

                    // Mostramos favoritos y listas aunque la obra
                    // todavía no tenga una referencia en Neon.
                    await pintarAcciones();
                } catch (error) {
                    console.error("Error al consultar la referencia TMDB:", error);
                    mostrar("No se han podido recuperar las interacciones existentes.", false);
                }

            }


			// Sección "Obras similares" para las fichas externas (TMDB, Google Books, RAWG).
			async function cargarSimilaresExternas() {
			if (document.getElementById("similaresExternas")) {
			return;
			}
			const seccion = document.createElement("details");
			seccion.id = "similaresExternas";
			seccion.className = "tarjeta";
			seccion.innerHTML =
			'<summary class="resumen-desplegable">Obras similares</summary>' +
			'<div id="listaSimilaresExternas"><p class="vacio">Cargando recomendaciones…</p></div>';
			$("contenido").insertAdjacentElement("afterend", seccion);
			const caja = $("listaSimilaresExternas");
			const parametros = new URLSearchParams({
			fuenteApi: fuenteExterna,
			idExterno: idExterno,
			tipo: tipoExterno
			});
			const r = await Shelfie.api("/api/obras/externas/similares?" + parametros.toString());
			if (!r.ok || !Array.isArray(r.datos)) {
			caja.innerHTML = "<p>No hay recomendaciones disponibles.</p>";
			return;
			}
			if (r.datos.length === 0) {
			caja.innerHTML = "<p>No hay obras similares.</p>";
			return;
			}
			caja.innerHTML = r.datos.map(o => {
			const enlace = "/work.html?" + new URLSearchParams({
			fuente: o.fuenteApi,
			tipo: o.tipo,
			idExterno: o.idExterno
			}).toString();
			const portada = o.imagenUrl
			? `<img src="${Shelfie.esc(o.imagenUrl)}" alt="" loading="lazy"
			style="width:48px;height:auto;border-radius:4px;margin-right:10px;vertical-align:middle">`
			: "";
			const generos = (o.generosCompartidos || []).map(g =>
			`<span class="chip genero">${Shelfie.esc(Shelfie.formatearEnum(g))}</span>`
			).join("");
			return `
			<div class="obra">
			${portada}
			${Shelfie.chipTipo(o.tipo)}
			<a href="${Shelfie.esc(enlace)}">${Shelfie.esc(o.titulo)}</a>
			${generos ? "<div><small>Géneros en común:</small> " + generos + "</div>" : ""}
			</div>`;
			}).join("");
			}


			// Muestra director / autor / desarrollador de las fichas externas, con enlace a su página.
			async function cargarCreadoresExternos() {
			const datos = document.querySelector(".ficha-tmdb-datos");
			if (!datos) {
			return;
			}
			const parametros = new URLSearchParams({
			fuenteApi: fuenteExterna,
			idExterno: idExterno,
			tipo: tipoExterno
			});
			const r = await Shelfie.api("/api/creadores/externos/de-obra?" + parametros.toString());
			if (!r.ok || !Array.isArray(r.datos) || r.datos.length === 0) {
			return;
			}
			const enlaces = r.datos.map(c => {
			const url = "/creador.html?" + new URLSearchParams({ fuente: c.fuente, id: c.id }).toString();
			return `<a href="${Shelfie.esc(url)}">${Shelfie.esc(c.nombre)}</a>`;
			}).join(", ");
			datos.insertAdjacentHTML("afterbegin",
			`<p><b>${Shelfie.esc(r.datos[0].rol)}:</b> ${enlaces}</p>`);
			}


        async function consultarReferenciaExterna() {


            // Consultamos referencias de TMDB y Google Books.
            if (!["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                return null;
            }


            const parametros = new URLSearchParams({
            	fuenteApi: fuenteExterna,
                idExterno: idExterno,
                tipo: tipoExterno
            });

            const respuesta = await Shelfie.api(
                "/api/obras/externas?" + parametros.toString()
            );

            // Si todavía no existe, no creamos ninguna obra.
            if (respuesta.status === 404) {
                return null;
            }

            if (!respuesta.ok) {
                throw new Error(
                    "No se ha podido consultar la referencia de TMDB."
                );
            }

            obraId = respuesta.datos.id;

            return obraId;
        }




        // Obtiene o crea la referencia de TMDB en Neon.
        // Solo debe llamarse cuando el usuario guarda una interacción.
        async function asegurarReferenciaExterna() {


            // Las obras internas ya tienen identificador de Neon.
            // TMDB y Google Books utilizan referencias externas.
            if (!["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                return obraId;
            }

            // Si ya hemos obtenido el ID, lo reutilizamos.
            if (Number.isInteger(obraId) && obraId > 0
        && metadatosExternosEnviados) {
    return obraId;
}

            const titulo = document.querySelector(
                "#contenido h1"
            )?.textContent?.trim();

            if (!titulo) {
                throw new Error("No se ha podido identificar la obra.");
            }

            const respuesta = await Shelfie.api(
                "/api/obras/externas",
                {
                    method: "POST",
                    headers: JSON_HEADERS,
                    body: JSON.stringify({
                        fuenteApi: fuenteExterna,
                        idExterno: idExterno,
                        tipo: tipoExterno,
                        titulo: titulo,
                        idioma: idiomaExterno,
                        generos: generosExternos
                    })
                }
            );

            if (
                !respuesta.ok ||
                !Number.isInteger(respuesta.datos?.id)
            ) {
                throw new Error(
                    textoError(
                        respuesta,
                        "No se ha podido registrar la referencia de la obra."
                    )
                );
            }

            obraId = respuesta.datos.id;
            metadatosExternosEnviados = true;

            return obraId;
        }

        async function cargarFichaGoogleBooks() {

            // Comprobamos que el enlace contiene un libro válido.
            if (tipoExterno !== "LIBRO" || !idExterno) {
                $("contenido").textContent =
                    "La referencia de Google Books no es válida.";
                return;
            }

            $("contenido").textContent = "Cargando libro…";

            try {
                const respuesta = await Shelfie.api(
                    "/api/googlebooks/libro/" + encodeURIComponent(idExterno)
                );

                if (!respuesta.ok || !respuesta.datos?.volumeInfo) {
                    $("contenido").textContent =
                        "No se ha podido cargar el libro.";
                    return;
                }

                const datos = respuesta.datos;
                const info = datos.volumeInfo;
             // Guardamos el idioma del libro.
                idiomaExterno = info.language || null;
                generosExternos = (info.categories || [])
                .filter(Boolean);
                const titulo = info.title || "Sin título";
                const autor = (info.authors || []).join(", ") || "Desconocido";
                const anio = (info.publishedDate || "").slice(0, 4);

                // Google Books puede incluir etiquetas HTML y varios idiomas.
                let descripcion = info.description || "Sin descripción disponible.";

                // Conservamos únicamente la parte anterior a "ENGLISH DESCRIPTION".
                if (info.language === "es") {
                    descripcion = descripcion.split(
                        /ENGLISH DESCRIPTION/i
                    )[0];
                }

                // Convertimos el HTML de la API en texto legible.
                const documento = new DOMParser().parseFromString(
                    descripcion,
                    "text/html"
                );

                descripcion = documento.body.textContent
                    .replace(/\s+/g, " ")
                    .trim();

                const paginas = info.pageCount;

				const categorias = [...new Set((info.categories || [])
				.flatMap(c => c.split("/").map(x => x.trim())).filter(Boolean))];

                const portada = info.imageLinks?.thumbnail;

                document.title = titulo + " - Shelfie";

                const portadaHTML = portada
                    ? `<img
                        src="${Shelfie.esc(portada.replace(/^http:/, "https:"))}"
                        alt="Portada de ${Shelfie.esc(titulo)}"
                        class="ficha-tmdb-poster">`
                    : "";

                $("contenido").innerHTML = `
                    <article class="tarjeta">
                        <div class="titulo-fila">
                            <h1>${Shelfie.esc(titulo)}</h1>
                            <span id="zona-fav"></span>
                        </div>

                        <div class="ficha-tmdb-contenido">
                            <div>${portadaHTML}</div>

                            <div class="ficha-tmdb-datos">
                                <p><b>Tipo:</b> ${Shelfie.chipTipo("LIBRO")}</p>
                                <p><b>Autor:</b> ${Shelfie.esc(autor)}</p>
                                <p><b>Año:</b> ${Shelfie.esc(anio || "Desconocido")}</p>
                                <p><b>Páginas:</b> ${paginas ?? "Desconocidas"}</p>

								<p><b>Géneros:</b> ${categorias.length
								? categorias.map(c => `<span class="chip genero">${Shelfie.esc(c)}</span>`).join("")
								: "Sin géneros indicados"}</p>

                                <h3>Sinopsis</h3>
                                <p>${Shelfie.esc(descripcion)}</p>
                            </div>
                        </div>

                        <p class="msg" style="margin-top:20px">
                            Información obtenida de Google Books.
                        </p>
                    </article>
                `;

								cargarSimilaresExternas();
								cargarCreadoresExternos();
								consultarReferenciaExterna()
								.then(id => { if (id !== null) cargarResenasComunidad(); })
								.catch(() => {});
                // Las interacciones requieren iniciar sesión.
                const perfil = await Shelfie.obtenerPerfil();

                if (!perfil) {
                    const aviso = document.createElement("p");
                    aviso.innerHTML =
                        'Inicia sesión para valorar, reseñar y guardar este libro. ' +
                        '<a href="/login.html">Iniciar sesión</a>';

                    $("contenido").appendChild(aviso);
                    return;
                }

                usuarioId = perfil.id;
                tipoObra = "LIBRO";

                // Reutilizamos el formulario de Shelfie.
                $("contenido").appendChild(obtenerFormularioExperiencia());
                prepararExperiencia();

                // Recuperamos las interacciones si el libro ya existe en Neon.
                const referenciaExistente = await consultarReferenciaExterna();


                if (referenciaExistente !== null) {
                    // Recuperamos las interacciones existentes.
                    await Promise.all([
                        cargarInteracciones(),
                        cargarProgreso()
                    ]);
                }

                // Mostramos favoritos y listas incluso si el libro
                // todavía no tiene una referencia guardada en Neon.
                await pintarAcciones();


            } catch (error) {
                console.error("Error al cargar Google Books:", error);
                $("contenido").textContent =
                    "No se ha podido cargar la información del libro.";
            }
        }



        // ======================================================
        // 2) INICIO DE LA PÁGINA
        // ======================================================
async function cargarFichaRawg() {

    // Validamos la referencia externa.
    if (
        fuenteExterna !== "RAWG" ||
        tipoExterno !== "VIDEOJUEGO" ||
        !/^[0-9]+$/.test(idExterno || "")
    ) {
        $("contenido").textContent =
            "La referencia del videojuego no es válida.";
        return;
    }

    $("contenido").textContent = "Cargando videojuego…";

    try {

        const ruta = "/api/rawg/videojuego/"
            + encodeURIComponent(idExterno);

        const respuesta = await Shelfie.api(ruta);

        if (!respuesta.ok || !respuesta.datos?.name) {
            $("contenido").textContent =
                "No se ha podido cargar el videojuego.";
            return;
        }

        const datos = respuesta.datos;
     // RAWG no proporciona un campo fiable de idioma del videojuego.
        idiomaExterno = null;
        generosExternos = (datos.genres || [])
        .map(g => g.name)
        .filter(Boolean);

        const titulo = datos.name;
        const fecha = datos.released || "Desconocida";

        const desarrolladores = (datos.developers || [])
            .map(d => d.name).join(", ");

        const distribuidoras = (datos.publishers || [])
            .map(p => p.name).join(", ");

        const descripcion = datos.description_raw ||
            "Sin descripción disponible.";

        const generos = (datos.genres || [])
            .map(g => g.name);

        const plataformas = (datos.platforms || [])
            .map(p => p.platform?.name)
            .filter(Boolean);

        const tiendas = (datos.stores || [])
            .map(t => t.store?.name)
            .filter(Boolean);

        function pintarChips(elementos) {

            return elementos.length
                ? elementos.map(elemento => `
                    <span class="chip">
                        ${Shelfie.esc(elemento)}
                    </span>
                `).join(" ")
                : "Sin información disponible";
        }

        const imagen = datos.background_image || "";

        const portadaHTML = imagen.startsWith("https://")
            ? `<img
                src="${Shelfie.esc(imagen)}"
                alt="Portada de ${Shelfie.esc(titulo)}"
                class="ficha-tmdb-poster">`
            : "";

        document.title = titulo + " - Shelfie";

        $("contenido").innerHTML = `
            <article class="tarjeta">

                <div class="titulo-fila">
                    <h1>${Shelfie.esc(titulo)}</h1>
                    <span id="zona-fav"></span>
                </div>

                <div class="ficha-tmdb-contenido">

                    <div>${portadaHTML}</div>

                    <div class="ficha-tmdb-datos">

                        <p>
                            <b>Tipo:</b>
                            ${Shelfie.chipTipo("VIDEOJUEGO")}
                        </p>

                        <p>
                            <b>Fecha de lanzamiento:</b>
                            ${Shelfie.esc(fecha)}
                        </p>

                        <p>
                            <b>Desarrolladores:</b>
                            ${Shelfie.esc(
                                desarrolladores || "Desconocidos"
                            )}
                        </p>

                        <p>
                            <b>Distribuidoras:</b>
                            ${Shelfie.esc(
                                distribuidoras || "Desconocidas"
                            )}
                        </p>

                        <p><b>Géneros:</b></p>
                        <div>${pintarChips(generos)}</div>

                        <h3>Descripción</h3>

                        <p style="white-space:pre-line">
                            ${Shelfie.esc(descripcion)}
                        </p>

                        <h3>Plataformas</h3>

                        <div>${pintarChips(plataformas)}</div>

                        <h3>Tiendas</h3>

                        <div>${pintarChips(tiendas)}</div>

                        <p class="msg">
                            La disponibilidad y el precio pueden
                            variar según la tienda y el país.
                        </p>

                    </div>

                </div>

                <p class="msg" style="margin-top:20px">
                    Información obtenida de
                    <a href="https://rawg.io/"
                       target="_blank"
                       rel="noopener noreferrer">
                        RAWG
                    </a>.
                </p>

            </article>
        `;

    } catch (error) {

        $("contenido").textContent =
            "No se ha podido cargar la información del videojuego.";

        return;
    }

		cargarSimilaresExternas();
				cargarCreadoresExternos();
				consultarReferenciaExterna()
				.then(id => { if (id !== null) cargarResenasComunidad(); })
				.catch(() => {});

    // Reutilizamos las interacciones existentes de Shelfie.
    const perfil = await Shelfie.obtenerPerfil();

    if (!perfil) {

        const aviso = document.createElement("p");

        aviso.innerHTML =
            'Inicia sesión para valorar, reseñar y guardar ' +
            'este videojuego. ' +
            '<a href="/login.html">Iniciar sesión</a>';

        $("contenido").appendChild(aviso);

        return;
    }

    usuarioId = perfil.id;
    tipoObra = "VIDEOJUEGO";

    $("contenido").appendChild(
        obtenerFormularioExperiencia()
    );

    prepararExperiencia();

    try {

        const referenciaExistente =
            await consultarReferenciaExterna();

        if (referenciaExistente !== null) {

            await Promise.all([
                cargarInteracciones(),
                cargarProgreso()
            ]);
        }

        await pintarAcciones();

    } catch (error) {

        mostrar(
            "No se han podido recuperar las interacciones.",
            false
        );
    }
}
        async function iniciar() {

            // Las fichas externas se consultan directamente en TMDB.
            if (fuenteExterna === "TMDB") {
                await cargarFichaTmdb();
                return;
            }

            // Las fichas externas de libros se consultan en Google Books.
            if (fuenteExterna === "GOOGLE_BOOKS") {
                await cargarFichaGoogleBooks();
                return;
            }
         // Las fichas externas de videojuegos se consultan en RAWG.
            if (fuenteExterna === "RAWG") {
                await cargarFichaRawg();
                return;
            }


            // Validamos el identificador de las obras de Neon.
            if (!Number.isInteger(obraId) || obraId < 1) {
                $("contenido").innerHTML = `
                    <article class="tarjeta">
                        <h1>Falta la obra</h1>
                        <p>La referencia de la obra no es válida.</p>
                    </article>
                `;
                return;
            }

            // Consultamos la obra y el perfil en paralelo.
            const [respuestaObra, perfil] = await Promise.all([
                Shelfie.api("/work/" + obraId),
                Shelfie.obtenerPerfil()
            ]);

            if (!respuestaObra.ok) {
                $("contenido").innerHTML = `
                    <article class="tarjeta">
                        <h1>Obra no encontrada</h1>
                        <p>No se ha podido cargar la obra.</p>
                    </article>
                `;
                return;
            }


            const obra = respuestaObra.datos;

            if (
                ["GOOGLE_BOOKS", "TMDB", "RAWG"].includes(obra.fuenteApi) &&
                obra.idExterno &&
                ["LIBRO", "PELICULA", "SERIE", "VIDEOJUEGO"].includes(obra.tipo)
            ) {
                const parametros = new URLSearchParams({
                    fuente: obra.fuenteApi,
                    tipo: obra.tipo,
                    idExterno: obra.idExterno
                });

				window.location.replace("/work.html?" + parametros.toString() + window.location.hash);                return;
            }


            pintarObra(respuestaObra.datos);

			// Las recomendaciones son públicas: no necesitan sesión.
			cargarObrasSimilares();
			cargarMismoCreador();
			cargarResenasComunidad();

            // La ficha es pública, pero las interacciones requieren sesión.
            if (!perfil) {
                $("experiencia").innerHTML =
                    '<p>Inicia sesión para valorar, reseñar y guardar esta obra. ' +
                    '<a href="/login.html">Iniciar sesión</a></p>';
                return;
            }

            usuarioId = perfil.id;

            prepararExperiencia();

			await Promise.all([
			cargarInteracciones(),
			pintarAcciones(),
			cargarProgreso()
			]);


        }

        // ======================================================
        // 3) FICHA DE LAS OBRAS GUARDADAS EN NEON
        // ======================================================


        // Obtiene el formulario de experiencia que ya utiliza Shelfie.
        // Permite reutilizarlo en las fichas de TMDB.
        function obtenerFormularioExperiencia() {

            const plantilla = document.createElement("template");

            plantilla.innerHTML = `
                <section
                    id="experiencia"
                    style="margin-top:24px;padding-top:20px;border-top:1px solid var(--borde)"
                >
                    <h3>Mi experiencia</h3>

                    <div class="grupo">
                        <label for="estado">Estado</label>
                        <select id="estado">
                        <option value="">Selecciona un estado…</option>

                        <option value="PENDIENTE">
                            ${EstadosShelfie.texto(tipoObra, "PENDIENTE")}
                        </option>

                        <option value="EN_CURSO">
                            ${EstadosShelfie.texto(tipoObra, "EN_CURSO")}
                        </option>

                        <option value="COMPLETADA">
                            ${EstadosShelfie.texto(tipoObra, "COMPLETADA")}
                        </option>

                        <option value="ABANDONADA">
                            ${EstadosShelfie.texto(tipoObra, "ABANDONADA")}
                        </option>
                        </select>

                        <div class="grupo" id="grupoFecha" hidden>
                        <label for="fechaCompletada">
                        ${{
                            LIBRO: "Fecha en la que terminaste de leerlo",
                            PELICULA: "Fecha en la que la viste",
                            SERIE: "Fecha en la que terminaste de verla",
                            VIDEOJUEGO: "Fecha en la que lo completaste"
                        }[tipoObra] || "Fecha de finalización"}
                    </label>
                            <input type="date" id="fechaCompletada"
                                   style="max-width:220px">
                        </div>
                    </div>

                    <div class="grupo" id="progreso" hidden>
                        <span class="etiqueta">Mi progreso</span>

                        <div id="progreso-libro" hidden>
                            <label for="paginas">Páginas leídas</label>
                            <input type="number" id="paginas" min="0">
                        </div>

                        <div id="progreso-serie" hidden>
                            <label for="temporada">Temporada actual</label>
                            ${fuenteExterna === "TMDB" && tipoObra === "SERIE"
                                ? `<select id="temporada" disabled>
                                       <option value="">Cargando temporadas…</option>
                                   </select>`
                                : `<input type="number" id="temporada" min="1">`
                            }

                            <label for="capitulo" style="margin-top:8px">
                                Capítulo actual
                            </label>
                                ${fuenteExterna === "TMDB" && tipoObra === "SERIE"
                                    ? `<select id="capitulo" disabled>
                                           <option value="">Selecciona una temporada</option>
                                       </select>`
                                    : `<input type="number" id="capitulo" min="1">`
                                }
                        </div>

                        <button type="button" class="btn"
                                id="guardarProgreso" style="margin-top:8px">
                            Guardar progreso
                        </button>

                        <p id="msgProgreso" class="msg" role="status"></p>
                    </div>

                    <div class="grupo">
                        <span class="etiqueta">Mi valoración</span>
                        <div id="estrellas"></div>
                    </div>

                    <div class="grupo">
                        <label for="resena">Reseña</label>
                        <textarea id="resena"
                            placeholder="Escribe tu opinión sobre la obra…"></textarea>
                        <small id="contador">0 / 200 palabras</small>
                    </div>

                    <button type="button" class="btn" id="guardar">
                        Guardar valoración y reseña
                    </button>



                </section>
            `;

            return plantilla.content.firstElementChild;
        }


        function pintarObra(obra) {

            tipoObra = obra.tipo;
            document.title = obra.titulo + " - Shelfie";

            const creador = obra.creador
                ? `<a href="/creador.html?id=${obra.creador.id}">
                    ${Shelfie.esc(obra.creador.nombre)}
                   </a>`
                : Shelfie.esc(obra.autor || "Desconocido");

            const generos = obra.generos && obra.generos.length
                ? obra.generos.map(g =>
                    `<span class="chip genero">
                        ${Shelfie.esc(Shelfie.formatearEnum(g))}
                     </span>`
                ).join("")
                : '<span class="vacio">Sin géneros indicados</span>';

                // Conservamos el formulario para reutilizarlo
                // también en las fichas externas de TMDB.
                const formularioExperiencia = obtenerFormularioExperiencia();

             // Portada de la obra manual (si tiene). Solo aceptamos https.
                const portada = obra.imagenUrl && obra.imagenUrl.startsWith("https://")
                    ? `<img src="${Shelfie.esc(obra.imagenUrl)}"
                            alt="Portada de ${Shelfie.esc(obra.titulo)}"
                            class="ficha-tmdb-poster" loading="lazy">`
                    : "";


            $("contenido").innerHTML = `
                <article class="tarjeta">

                    <div class="titulo-fila">
                        <h1>${Shelfie.esc(obra.titulo)}</h1>
                        <span id="zona-fav"></span>
                    </div>

                    ${portada}

                    <p>
                        <b>Creador:</b> ${creador}
                    </p>

                    <p>
                        <b>Tipo:</b> ${Shelfie.chipTipo(obra.tipo)}
                        ${
                            obra.anio
                                ? " · <b>Año:</b> " + Shelfie.esc(obra.anio)
                                : ""
                        }
                    </p>

                    <div>
                        <b>Géneros:</b>
                        <div style="margin-top:6px">
                            ${generos}
                        </div>
                    </div>

                    <p>${Shelfie.esc(obra.descripcion || "")}</p>

					<details id="obrasSimilares" style="margin-top:30px">
					<summary class="resumen-desplegable">Obras similares</summary>
					<div id="listaSimilares">Cargando recomendaciones...</div>
					</details>
					<details id="obrasMismoCreador" style="margin-top:30px">
					<summary class="resumen-desplegable">Más obras de este creador</summary>
					<div id="listaMismoCreador">Cargando...</div>
					</details>

                    </article>
                `;

                // Insertamos el formulario reutilizable.
                $("contenido")
                    .querySelector("article")
                    .appendChild(formularioExperiencia);
            }


        // ======================================================
        // 4) CONTROLES DE MI EXPERIENCIA
        // ======================================================

        function prepararExperiencia() {

            estrellas = Shelfie.estrellas($("estrellas"), {});

            $("estado").addEventListener(
                "change",
                guardarEstado
            );

            $("guardar").addEventListener(
                "click",
                guardarValoracionYResena
            );

            $("resena").addEventListener(
                "input",
                contarPalabras
            );

            if (tipoObra === "LIBRO") {
                $("progreso").hidden = false;
                $("progreso-libro").hidden = false;
            }

            if (tipoObra === "SERIE") {
                $("progreso").hidden = false;
                $("progreso-serie").hidden = false;
            }

            $("guardarProgreso").addEventListener(
                "click",
                guardarProgreso
            );

            $("fechaCompletada").max = hoyISO();

            $("fechaCompletada").addEventListener(
                "change",
                guardarEstado
            );
        }

        function contarPalabras() {

            const texto = $("resena").value.trim();

            const palabras = texto === ""
                ? 0
                : texto.split(/\s+/).length;

            $("contador").textContent =
                palabras + " / 200 palabras";

            $("contador").style.color = palabras > 200
                ? "var(--error)"
                : "inherit";

            return palabras;
        }

        // ======================================================
        // 5) ESTADO, VALORACIÓN Y RESEÑA
        // ======================================================

        async function cargarInteracciones() {

            const [est, val, res] = await Promise.all([
                Shelfie.api(
                    `/users/${usuarioId}/works/${obraId}/estado`
                ),
                Shelfie.api(
                    `/api/valoraciones/obra/${obraId}/usuario/${usuarioId}`
                ),
                Shelfie.api(
                    `/api/resenas/obra/${obraId}/usuario/${usuarioId}`
                )
            ]);

            if (est.ok && est.datos) {
                $("estado").value = est.datos;
            }

            actualizarGrupoFecha();

            if (val.ok && val.datos) {
                valoracionId = val.datos.id;
                estrellas.set(val.datos.puntuacion);
            }

            if (res.ok && res.datos) {
                resenaId = res.datos.id;
                $("resena").value = res.datos.texto;
                contarPalabras();
            }
        }

        async function guardarEstado() {

            const estado = $("estado").value;

            if (!estado) {
                return;
            }

            actualizarGrupoFecha();


            // Creamos la referencia externa solo cuando el usuario
            // selecciona un estado para guardar.
            if (["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                try {
                    await asegurarReferenciaExterna();
                } catch (error) {
                    mostrar(
                        "No se ha podido guardar el estado: " + error.message,
                        false
                    );
                    return;
                }
            }


            let url =
                `/users/${usuarioId}/works/${obraId}/estado?estado=${encodeURIComponent(estado)}`;

            if (
                estado === "COMPLETADA" &&
                $("fechaCompletada").value
            ) {
                url += "&fecha=" +
                    encodeURIComponent($("fechaCompletada").value);
            }

            const r = await Shelfie.api(url, {
                method: "PUT"
            });

            r.ok
            ? mostrar(
            	    "Estado actualizado: " +
            	    EstadosShelfie.texto(tipoObra, estado) + ".",
            	    true
            	)
                : mostrar(
                    textoError(
                        r,
                        "No se ha podido cambiar el estado."
                    ),
                    false
                );
        }

        // Fecha actual en formato yyyy-MM-dd.
        function hoyISO() {

            const d = new Date();

            return d.getFullYear() +
                "-" +
                String(d.getMonth() + 1).padStart(2, "0") +
                "-" +
                String(d.getDate()).padStart(2, "0");
        }

        function actualizarGrupoFecha() {

            const completada =
                $("estado").value === "COMPLETADA";

            $("grupoFecha").hidden = !completada;

            if (
                completada &&
                !$("fechaCompletada").value
            ) {
                $("fechaCompletada").value = hoyISO();
            }
        }

        async function guardarValoracionYResena() {

            const puntuacion = estrellas.get();
            const texto = $("resena").value.trim();

            if (contarPalabras() > 200) {
                mostrar(
                    "La reseña no puede superar las 200 palabras.",
                    false
                );
                return;
            }


            $("guardar").disabled = true;

            try {

                // Si no hay valoración ni reseña, no creamos
                // una referencia innecesaria en Neon.
                if (puntuacion <= 0 && !texto && valoracionId === null) {
                    mostrar("Selecciona una valoración o escribe una reseña.", false);
                    return;
                }


                // Para TMDB y Google Books, creamos la referencia
                // únicamente al guardar una valoración o reseña.
                if (["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                    await asegurarReferenciaExterna();
                }

                console.log("Fuente:", fuenteExterna);
                console.log("ID externo TMDB:", idExterno);
                console.log("ID de Neon:", obraId);
                console.log("Usuario:", usuarioId);
                console.log("Puntuación:", puntuacion);

                // Guardamos la valoración.

                if (
                    puntuacion > 0 ||
                    valoracionId !== null
                ) {

                    const r = valoracionId === null
                        ? await Shelfie.api(
                            "/api/valoraciones",
                            {
                                method: "POST",
                                headers: JSON_HEADERS,
                                body: JSON.stringify({
                                    usuarioId,
                                    obraId,
                                    puntuacion
                                })
                            }
                        )
                        : await Shelfie.api(
                            "/api/valoraciones/" + valoracionId,
                            {
                                method: "PUT",
                                headers: JSON_HEADERS,
                                body: JSON.stringify({
                                    puntuacion
                                })
                            }
                        );

                    if (!r.ok) {
                        throw new Error(
                            textoError(
                                r,
                                "No se han podido guardar las estrellas."
                            )
                        );
                    }

                    valoracionId = r.datos.id;
                }

                // Guardamos la reseña.
                if (texto) {

                    const r = resenaId === null
                        ? await Shelfie.api(
                            "/api/resenas",
                            {
                                method: "POST",
                                headers: JSON_HEADERS,
                                body: JSON.stringify({
                                    usuarioId,
                                    obraId,
                                    valoracionId,
                                    texto
                                })
                            }
                        )
                        : await Shelfie.api(
                            "/api/resenas/" + resenaId,
                            {
                                method: "PUT",
                                headers: JSON_HEADERS,
                                body: JSON.stringify({
                                    texto
                                })
                            }
                        );

                    if (!r.ok) {
                        throw new Error(
                            textoError(
                                r,
                                "Las estrellas se guardaron, pero la reseña no."
                            )
                        );
                    }

                    resenaId = r.datos.id;
                }

                mostrar("Guardado correctamente.", true);

            } catch (error) {

                mostrar(error.message, false);

            } finally {

                $("guardar").disabled = false;
            }
        }

        // ======================================================
        // 6) PROGRESO DE LECTURA Y SERIES
        // ======================================================
// Carga las temporadas reales de la serie.
async function prepararProgresoSerie(datos) {

    const selector = $("temporada");

    $("guardarProgreso").disabled = true;

    selector.replaceChildren(
        new Option("Selecciona una temporada", "")
    );

    const temporadas = Array.isArray(datos.seasons)
        ? datos.seasons.filter(t =>
            Number.isInteger(t.season_number) &&
            t.season_number > 0 &&
            t.episode_count > 0
        )
        : [];

    temporadas.sort(
        (a, b) => a.season_number - b.season_number
    );

    for (const temporada of temporadas) {

        selector.add(new Option(
            "Temporada " + temporada.season_number,
            temporada.season_number
        ));
    }

    selector.disabled = temporadas.length === 0;

    selector.addEventListener("change", async () => {
        await cargarEpisodiosTmdb();
    });

    $("capitulo").addEventListener("change", () => {
        $("guardarProgreso").disabled =
            !$("capitulo").value;
    });

    if (temporadas.length === 0) {

        mostrar(
            "No hay temporadas disponibles en TMDB.",
            false,
            "msgProgreso"
        );
    }
}


// Carga únicamente los episodios de la temporada elegida.
async function cargarEpisodiosTmdb(capituloGuardado = null) {

    const temporada = $("temporada").value;
    const selector = $("capitulo");

    selector.disabled = true;
    $("guardarProgreso").disabled = true;

    selector.replaceChildren(
        new Option("Selecciona un capítulo", "")
    );

    if (!temporada) {
        return;
    }

    try {

        const r = await Shelfie.api(
            "/api/tmdb/serie/" +
            encodeURIComponent(idExterno) +
            "/temporada/" +
            encodeURIComponent(temporada)
        );

        // Ignoramos respuestas de una temporada anterior.
        if ($("temporada").value !== temporada) {
            return;
        }

        if (!r.ok || !Array.isArray(r.datos?.episodes)) {
            throw new Error(
                "No se han podido cargar los capítulos."
            );
        }

        const episodios = r.datos.episodes
            .filter(e =>
                Number.isInteger(e.episode_number) &&
                e.episode_number > 0
            )
            .sort((a, b) =>
                a.episode_number - b.episode_number
            );

        for (const episodio of episodios) {

            selector.add(new Option(
                "Capítulo " + episodio.episode_number +
                (episodio.name ? " - " + episodio.name : ""),
                episodio.episode_number
            ));
        }

        selector.disabled = episodios.length === 0;

        if (capituloGuardado != null) {
            selector.value = String(capituloGuardado);
        }

        $("guardarProgreso").disabled =
            !selector.value;

        mostrar(
            episodios.length + " capítulos disponibles.",
            true,
            "msgProgreso"
        );

    } catch (error) {

        if ($("temporada").value !== temporada) {
            return;
        }

        mostrar(
            "No se han podido cargar los capítulos.",
            false,
            "msgProgreso"
        );
    }
}



        async function cargarProgreso() {

            const r = await Shelfie.api(
                "/api/progreso/obra/" + obraId
            );

            if (!r.ok || !r.datos) {
                return;
            }

            if (
                tipoObra === "LIBRO" ||
                tipoObra === "SERIE"
            ) {

                if (r.datos.paginasLeidas != null) {
                    $("paginas").value =
                        r.datos.paginasLeidas;
                }

                if (tipoObra === "SERIE") {

                    if (r.datos.temporadaActual != null) {
                        $("temporada").value =
                            r.datos.temporadaActual;
                    }

                    if (fuenteExterna === "TMDB") {

                        await cargarEpisodiosTmdb(
                            r.datos.capituloActual
                        );

                    } else if (r.datos.capituloActual != null) {

                        $("capitulo").value =
                            r.datos.capituloActual;
                    }
                }
            }

            if (r.datos.fechaCompletada) {
                $("fechaCompletada").value =
                    r.datos.fechaCompletada;
            }

            actualizarGrupoFecha();
        }

        async function guardarProgreso() {
        	if (tipoObra === "SERIE" &&
        	        (!$("temporada").value ||
        	         !$("capitulo").value)) {

        	    mostrar(
        	        "Selecciona una temporada y un capítulo.",
        	        false,
        	        "msgProgreso"
        	    );

        	    return;
        	}


        	// Para las obras externas, obtenemos o creamos su
            // referencia en Neon antes de guardar el progreso.
            if (["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                try {
                    await asegurarReferenciaExterna();
                } catch (error) {
                    mostrar(
                        "No se ha podido guardar el progreso: " + error.message,
                        false,
                        "msgProgreso"
                    );
                    return;
                }
            }


            const num = id =>

                $(id).value === ""
                    ? null
                    : Number($(id).value);

            const cuerpo = tipoObra === "LIBRO"
                ? {
                    paginasLeidas: num("paginas")
                }
                : {
                    temporadaActual: num("temporada"),
                    capituloActual: num("capitulo")
                };

            const r = await Shelfie.api(
                "/api/progreso/obra/" + obraId,
                {
                    method: "PUT",
                    headers: JSON_HEADERS,
                    body: JSON.stringify(cuerpo)
                }
            );

            if (r.ok) {

                if (r.datos.estado) {
                    $("estado").value = r.datos.estado;
                    actualizarGrupoFecha();
                }

                mostrar(
                    "Progreso guardado.",
                    true,
                    "msgProgreso"
                );

            } else {

                mostrar(
                    textoError(
                        r,
                        "No se ha podido guardar el progreso."
                    ),
                    false,
                    "msgProgreso"
                );
            }
        }

        async function cargarResenasComunidad() {

            const r =
                await Shelfie.api(
                    "/api/obras/"
                    + obraId
                    + "/resenas"
                );

            if (!r.ok) {
                return;
            }
			//Quizas hay error en el orden de pintarResenas
            todasLasResenas = r.datos;
			irAResenaDelEnlace();

            pintarResenas();

        }

		let resenaEnlaceMostrada = false;

		// Si la URL termina en #resena-ID, desplaza la página hasta esa reseña y la resalta.
		function irAResenaDelEnlace() {
		if (resenaEnlaceMostrada) { return; }
		const m = window.location.hash.match(/^#resena-(\d+)$/);
		if (!m) { return; }
		const id = Number(m[1]);
		const pos = todasLasResenas.findIndex(r => r.resenaId === id);
		if (pos === -1) { return; }
		if (pos >= visibles) { visibles = pos + 1; pintarResenas(); }
		const el = document.getElementById("resena-" + id);
		if (!el) { return; }
		resenaEnlaceMostrada = true;
		el.scrollIntoView({ behavior: "smooth", block: "center" });
		el.style.outline = "3px solid var(--ambar)";
		}

		function tarjetaRecomendada(o) {
		const generos = (o.generosCompartidos || []).map(g =>
		`<span class="chip genero">${Shelfie.esc(Shelfie.formatearEnum(g))}</span>`
		).join("");
		return `
		<div class="obra">
		${Shelfie.chipTipo(o.tipo)}
		<a href="/work.html?id=${encodeURIComponent(o.id)}">
		${Shelfie.esc(o.titulo)}
		</a>
		${generos ? "<div><small>Géneros en común:</small> " + generos + "</div>" : ""}
		</div>`;
		}
		async function cargarObrasSimilares() {
		const contenedor = document.getElementById("listaSimilares");
		if (!contenedor) {
		return;
		}
		const r = await Shelfie.api("/work/" + obraId + "/similares");
		if (!r.ok || !Array.isArray(r.datos)) {
		contenedor.innerHTML = "<p>No hay recomendaciones disponibles.</p>";
		return;
		}
		if (r.datos.length === 0) {
		contenedor.innerHTML = "<p>No hay obras similares.</p>";
		return;
		}
		contenedor.innerHTML = r.datos.map(tarjetaRecomendada).join("");
		}
		async function cargarMismoCreador() {
		const contenedor = document.getElementById("listaMismoCreador");
		if (!contenedor) {
		return;
		}
		const r = await Shelfie.api("/work/" + obraId + "/mismo-creador");
		if (!r.ok || !Array.isArray(r.datos) || r.datos.length === 0) {
		contenedor.innerHTML = "<p>No hay más obras disponibles.</p>";
		return;
		}
		contenedor.innerHTML = r.datos.map(o => `
		<div class="obra">
		${Shelfie.chipTipo(o.tipo)}
		<a href="/work.html?id=${encodeURIComponent(o.id)}">
		${Shelfie.esc(o.titulo)}
		</a>
		</div>
		`).join("");
		}

        function pintarResenas() {

            const contenedor =
                document.getElementById(
                    "listaResenas"
                );

            if (!contenedor) {
                return;
            }

            contenedor.innerHTML = "";

            todasLasResenas
                .slice(0, visibles)
                .forEach(r => {

                    const div =
                        document.createElement("div");

                    div.className =
                        "tarjeta";

                    div.innerHTML =
                        "<h3>"
                        + "★".repeat(r.puntuacion)
                        + "</h3>"
                        + "<b>"
                        + Shelfie.esc(r.autor)                        + "</b>"
                        + "<p>"
                        + Shelfie.esc(r.texto)                        + "</p>"
                        + "<button "
                        + "class='btn-sec like-btn' "
                        + "onclick='darLike(" + r.valoracionId + ")'>"
                        + "❤️ "
                        + r.likes
                        + "</button>"
                        + "<button "
                        + "class='btn' "
                        + "onclick='abrirComentarios("
                        + r.resenaId
                        + ", this)'>"
                        + "Leer comentarios ▼"
                        + "</button>"
                     // ...dentro de div.innerHTML, después del botón "Leer comentarios":
                        + (r.resenaId
                            ? "<button class='btn-sec' onclick='Reportes.abrir(\"RESENA\", " + r.resenaId + ")'>🚩 Reportar</button>"
                            : "")
                        + "<div id='comentarios-"
                        + r.resenaId
                        + "'></div>";

						div.id = "resena-" + r.resenaId;

                    contenedor.appendChild(div);
                });
        }



        async function darLike(valoracionId) {

            try {

                await Shelfie.api(
                    "/api/valoraciones/"
                    + valoracionId
                    + "/like",
                    {
                        method: "POST"
                    }
                );

                await cargarResenasComunidad();

            } catch (error) {

                console.error(error);
            }
        }

        async function abrirComentarios(
        	    resenaId,
        	    boton) {

        	    const contenedor =
        	        document.getElementById(
        	            "comentarios-" + resenaId
        	        );

        	    if (contenedor.innerHTML.trim() !== "") {

        	        contenedor.innerHTML = "";

        	        return;
        	    }

        	    const comentarios =
        	        await Shelfie.api(
        	            "/api/resenas/"
        	            + resenaId
        	            + "/comentarios"
        	        );

        	    if (!comentarios.ok) {
        	        return;
        	    }

        	    contenedor.innerHTML = "";

        	    comentarios.datos
        	        .forEach(c => {

        	            const div =
        	                document.createElement(
        	                    "div"
        	                );

        	            div.className =
        	                "tarjeta";

        	            div.innerHTML =
        	                "<b>"
							+ Shelfie.esc(c.autor)	        	                + "</b>"
        	                + "<p>"
							+ Shelfie.esc(c.texto)        	                + "</p>";
							+ (c.esMio ? "" :
	        	                "<button class='btn-sec' onclick='Reportes.abrir(\"COMENTARIO\", " + c.id + ")'>🚩 Reportar</button>")

        	            contenedor
        	                .appendChild(div);

        	        });

        	    const formulario =
        	        document.createElement("div");

        	    formulario.innerHTML =
        	        "<textarea id='textoComentario"
        	        + resenaId
        	        + "'></textarea>"
        	        + "<br>"
        	        + "<button "
        	        + "class='btn' "
        	        + "onclick='enviarComentario("
        	        + resenaId
        	        + ")'>"
        	        + "Comentar"
        	        + "</button>";

        	    contenedor
        	        .appendChild(formulario);
        	}

        async function enviarComentario(
        	    resenaId) {

        	    const texto =
        	        document
        	            .getElementById(
        	                "textoComentario"
        	                + resenaId
        	            )
        	            .value
        	            .trim();

        	    if (!texto) {
        	        return;
        	    }

        	    const r =
        	        await Shelfie.api(
        	            "/api/resenas/"
        	            + resenaId
        	            + "/comentarios",
        	            {
        	                method: "POST",
        	                headers: {
        	                    "Content-Type":
        	                        "application/json"
        	                },
        	                body: JSON.stringify({
        	                    texto
        	                })
        	            }
        	        );

        	    if (r.ok) {

        	        await abrirComentarios(
        	            resenaId
        	        );

        	        await abrirComentarios(
        	            resenaId
        	        );
        	    }
        	}

        // ======================================================
        // 7) FAVORITOS Y LISTAS
        // ======================================================

        async function pintarAcciones() {


            // Consultamos las listas asociadas a la obra solo
            // cuando ya tiene un identificador válido en Neon.
            const tieneReferencia = Number.isInteger(obraId) && obraId > 0;


            const [fav, listas] = await Promise.all([
                Shelfie.api("/api/favoritos"),
                tieneReferencia
                    ? Shelfie.api("/api/listas/obra/" + obraId)
                    : Shelfie.api("/api/listas")
            ]);



            const caja = $("acciones");

            caja.hidden = false;
            caja.innerHTML = "";

            const mensaje = crear("p", "", "msg");
            mensaje.setAttribute("role", "status");

            function aviso(texto, correcto) {
                mensaje.textContent = texto;
                mensaje.className =
                    "msg " + (correcto ? "ok" : "error");
            }

            // ------------------------------------------
            // FAVORITOS
            // ------------------------------------------

            let esFavorita =
                Array.isArray(fav.datos) &&
                fav.datos.some(f => f.obraId === obraId);

            const botonFav = document.createElement("button");

            botonFav.type = "button";
            botonFav.className = "btn-icono";

            botonFav.innerHTML =
                '<svg viewBox="0 0 24 24" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
                '<path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>' +
                '</svg>';

            function pintarFav() {

                botonFav.classList.toggle(
                    "activo",
                    esFavorita
                );

                botonFav.setAttribute(
                    "aria-pressed",
                    String(esFavorita)
                );

                const texto = esFavorita
                    ? "Quitar de favoritos"
                    : "Fijar como favorita";

                botonFav.title = texto;

                botonFav.setAttribute(
                    "aria-label",
                    texto
                );
            }

            pintarFav();

            botonFav.addEventListener("click", async () => {

                // Creamos la referencia externa únicamente
                // cuando el usuario pulsa el botón de favoritos.
                if (["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                    try {
                        await asegurarReferenciaExterna();
                    } catch (error) {
                        aviso(
                            "No se ha podido guardar el favorito: " + error.message,
                            false
                        );
                        return;
                    }
                }


                const r = await Shelfie.api(
                    "/api/favoritos/" + obraId,
                    {
                        method: esFavorita
                            ? "DELETE"
                            : "POST"
                    }
                );

                if (r.ok) {

                    esFavorita = !esFavorita;

                    pintarFav();

                    aviso(
                        esFavorita
                            ? "Obra fijada como favorita."
                            : "Obra quitada de favoritos.",
                        true
                    );

                } else {

                    aviso(
                        textoError(
                            r,
                            "No se ha podido completar la acción."
                        ),
                        false
                    );
                }
            });

            let zonaFav = $("zona-fav");

            if (!zonaFav) {
                zonaFav = crear("div");
                zonaFav.id = "zona-fav";

                const tarjeta = $("contenido").querySelector("article.tarjeta");
                tarjeta.appendChild(zonaFav);
            }

            zonaFav.appendChild(botonFav);
            // ------------------------------------------
            // LISTAS
            // ------------------------------------------

            caja.appendChild(
    crear("h2", "Guardar en mis listas")
);

            if (
                !listas.ok ||
                !Array.isArray(listas.datos) ||
                listas.datos.length === 0
            ) {

                const vacio = crear(
                    "p",
                    "Todavía no tienes listas. ",
                    "vacio"
                );

                const enlace = crear(
                    "a",
                    "Créalas en tu perfil"
                );

                enlace.href = "/perfil.html";

                vacio.appendChild(enlace);
                caja.appendChild(vacio);

            } else {

                listas.datos.forEach(lista => {

                    let dentro = lista.contieneObra;

                    const fila = crear(
                        "div",
                        undefined,
                        "lista-fila"
                    );

                    fila.appendChild(
                        crear("span", lista.nombre)
                    );

                    const boton = crear(
                        "button",
                        "",
                        "btn-mas"
                    );

                    boton.type = "button";

                    function pintarBoton() {

                        boton.textContent = dentro
                            ? "✓"
                            : "+";

                        boton.classList.toggle(
                            "activo",
                            dentro
                        );

                        boton.setAttribute(
                            "aria-pressed",
                            String(dentro)
                        );

                        boton.setAttribute(
                            "aria-label",
                            (
                                dentro
                                    ? "Quitar de "
                                    : "Añadir a "
                            ) + lista.nombre
                        );
                    }

                    pintarBoton();

                    // Guardamos el cambio al pulsar el botón.

							boton.addEventListener(
    							"click",
   								 async () => {

       							 boton.disabled = true;


                        // Creamos la referencia externa solo
                        // cuando el usuario modifica una lista.
                        if (["TMDB", "GOOGLE_BOOKS", "RAWG"].includes(fuenteExterna)) {
                            try {
                                await asegurarReferenciaExterna();
                            } catch (error) {
                                aviso(
                                    "No se ha podido modificar la lista: " + error.message,
                                    false
                                );
                                boton.disabled = false;
                                return;
                            }
                        }


                            const r = await Shelfie.api(
                                "/api/listas/" +
                                lista.id +
                                "/obras/" +
                                obraId,
                                {
                                    method: dentro
                                        ? "DELETE"
                                        : "POST"
                                }
                            );

                            boton.disabled = false;

                            if (r.ok) {

                                dentro = !dentro;

                                pintarBoton();

                                aviso(
                                    dentro
                                        ? `Añadida a "${lista.nombre}".`
                                        : `Quitada de "${lista.nombre}".`,
                                    true
                                );

                            } else {

                                aviso(
                                    textoError(
                                        r,
                                        "No se ha podido guardar el cambio."
                                    ),
                                    false
                                );
                            }
                        }
                    );

                    fila.appendChild(boton);
                    caja.appendChild(fila);
                });
            }

            caja.appendChild(mensaje);
        }

		document.getElementById("mostrarMasResenas").addEventListener("click", () => {
		    visibles += 3;
		    pintarResenas();
		});

        // Iniciamos la página.
        iniciar();
