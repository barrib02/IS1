const $ = id => document.getElementById(id);
const JSON_HEADERS = { "Content-Type": "application/json" };

// Mismas etiquetas que el diálogo de reporte.
const MOTIVOS = { SPAM: "Spam o publicidad", ACOSO: "Acoso o insultos", ODIO: "Discurso de odio",
                  CONTENIDO_SEXUAL: "Contenido sexual", SPOILERS: "Spoilers sin avisar", OTRO: "Otro motivo" };

let estadoActual = "PENDIENTE";
let reportes = [];

function mostrar(texto, correcto) {
    $("msg").textContent = texto;
    $("msg").className = "msg " + (correcto ? "ok" : "error");
}

async function cargar() {
    mostrar("Cargando…", true);
    $("lista").innerHTML = "";

    const r = await Shelfie.apiSesion("/api/reportes?estado=" + estadoActual);

    // Sin permisos de moderador, el servidor responde 403.
    if (r.status === 403) {
        $("pestanas").hidden = true;
        $("msg").textContent = "";
        $("lista").innerHTML = '<p class="callout error">Solo los moderadores pueden ver los reportes.</p>';
        return;
    }
    if (!r.ok || !Array.isArray(r.datos)) { mostrar("No se han podido cargar los reportes.", false); return; }

    reportes = r.datos;
    $("msg").textContent = "";
    pintar();
}

function pintar() {
    if (reportes.length === 0) {
        $("lista").innerHTML = '<p class="vacio">No hay reportes en esta sección.</p>';
        return;
    }

    $("lista").innerHTML = reportes.map(x => {
        // Solo los pendientes tienen botones de acción.
        const acciones = x.estado === "PENDIENTE" ? `
            <div class="grupo">
                <label for="nota-${x.id}">Nota (opcional)</label>
                <textarea id="nota-${x.id}" rows="2" maxlength="500"></textarea>
            </div>
            <div class="acciones">
                <button type="button" class="btn btn-peligro" data-accion="eliminar-contenido" data-id="${x.id}">Eliminar contenido</button>
                <button type="button" class="btn btn-sec" data-accion="descartar" data-id="${x.id}">Descartar reporte</button>
                ${x.obraId ? `<a class="btn btn-sec" href="/work.html?id=${x.obraId}">Ver obra</a>` : ""}
            </div>`
            : (x.nota ? `<p class="callout"><b>Nota del moderador:</b> ${Shelfie.esc(x.nota)}</p>` : "");

        return `
            <article class="tarjeta">
                <div class="cabecera-obra">
                    <h3 style="margin:0">${x.tipoContenido === "RESENA" ? "Reseña" : "Comentario"} de ${Shelfie.esc(x.autorContenido)}</h3>
                    <span class="chip">${Shelfie.esc(MOTIVOS[x.motivo] || x.motivo)}</span>
                </div>
                <blockquote style="white-space:pre-line">${Shelfie.esc(x.textoContenido)}</blockquote>
                <p>Reportado por <b>${Shelfie.esc(x.reportadoPor)}</b> · ${new Date(x.fecha).toLocaleString("es-ES")}</p>
                ${x.detalle ? `<p><b>Detalle:</b> ${Shelfie.esc(x.detalle)}</p>` : ""}
                ${acciones}
            </article>`;
    }).join("");
}

// Un único listener para todos los botones de las tarjetas.
$("lista").addEventListener("click", async evento => {
    const boton = evento.target.closest("button[data-accion]");
    if (!boton) { return; }

    const id = Number(boton.dataset.id);
    const accion = boton.dataset.accion;

    if (accion === "eliminar-contenido" && !confirm("¿Eliminar este contenido? No se puede deshacer.")) { return; }

    boton.disabled = true;
    const r = await Shelfie.apiSesion("/api/reportes/" + id + "/" + accion, {
        method: "PUT", headers: JSON_HEADERS,
        body: JSON.stringify({ nota: $("nota-" + id).value })
    });

    if (!r.ok) {
        boton.disabled = false;
        mostrar(typeof r.datos === "string" && r.datos ? r.datos : "No se ha podido completar la acción.", false);
        return;
    }

    // El reporte cambia de pestaña: lo quitamos de la lista actual.
    // Recargamos porque al eliminar un contenido se cierran también otros reportes iguales.
    mostrar(accion === "descartar" ? "Reporte descartado." : "Contenido eliminado y autor avisado.", true);
    await cargar();
    mostrar(accion === "descartar" ? "Reporte descartado." : "Contenido eliminado y autor avisado.", true);
});

$("pestanas").addEventListener("click", evento => {
    const pestana = evento.target.closest(".pestana");
    if (!pestana) { return; }
    estadoActual = pestana.dataset.estado;
    document.querySelectorAll("#pestanas .pestana").forEach(p => p.classList.toggle("activa", p === pestana));
    cargar();
});

cargar();
