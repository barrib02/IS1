const params = new URLSearchParams(window.location.search);
const creadorId = params.get("id");
const fuente = params.get("fuente");
const SECCIONES = [
{ tipo: "LIBRO", titulo: "Libros" },
{ tipo: "PELICULA", titulo: "Películas" },
{ tipo: "SERIE", titulo: "Series" },
{ tipo: "VIDEOJUEGO", titulo: "Videojuegos" }
];
// Enlace a la ficha de una obra (de Neon o externa).
function enlaceObra(o) {
if (o.fuenteApi && o.idExterno) {
return "/work.html?" + new URLSearchParams({
fuente: o.fuenteApi, tipo: o.tipo, idExterno: o.idExterno
}).toString();
}
return "/work.html?id=" + encodeURIComponent(o.id);
}
function chipsGeneros(lista) {
return (lista || []).map(g =>
`<span class="chip genero">${Shelfie.esc(Shelfie.formatearEnum(g))}</span>`).join("");
}
function filaObra(obra, destacada) {
const portada = obra.imagenUrl
? `<img class="mini" src="${Shelfie.esc(obra.imagenUrl)}" alt="" loading="lazy">` : "";
return `
<div class="obra${destacada ? " destacada" : ""}">
${portada}
<a href="${Shelfie.esc(enlaceObra(obra))}">${Shelfie.esc(obra.titulo)}</a>
${destacada ? "<span class=\"chip\">" + Shelfie.esc(Shelfie.formatearEnum(obra.tipo)) + "</span>" : ""}
${obra.generosCompartidos && obra.generosCompartidos.length
? "<div><small>Géneros:</small> " + chipsGeneros(obra.generosCompartidos) + "</div>" : ""}
</div>`;
}
function bloqueRelacionados(lista, urlCreador) {
if (!lista.length) {
return '<p class="vacio">Todavía no hay creadores relacionados.</p>';
}
return lista.map(c => `
<div class="obra">
<b><a href="${Shelfie.esc(urlCreador(c))}">${Shelfie.esc(c.nombre)}</a></b>
<div><small>Géneros en común:</small> ${chipsGeneros(c.generosCompartidos)}</div>
<small>Proyectos compartidos:</small>
<ul>
${c.proyectosCompartidos.map(o =>
`<li><a href="${Shelfie.esc(enlaceObra(o))}">${Shelfie.esc(o.titulo)}</a></li>`).join("")}
</ul>
</div>`).join("");
}
// ---------- Creadores externos (TMDB, Google Books, RAWG) ----------
async function cargarExterno() {
const caja = document.getElementById("contenido");
caja.innerHTML = '<p class="vacio">Cargando…</p>';
const r = await Shelfie.api("/api/creadores/externos/ficha?" +
new URLSearchParams({ fuente: fuente, id: creadorId }).toString());
if (!r.ok || !r.datos || typeof r.datos !== "object") {
caja.innerHTML = '<div class="tarjeta"><h2>Creador no encontrado</h2><p><a href="/search.html">Volver al buscador</a></p></div>';
return;
}
const c = r.datos;
const origen = { TMDB: "TMDB", GOOGLE_BOOKS: "Google Books", RAWG: "RAWG" }[c.fuente] || c.fuente;
let html = `<article class="tarjeta">
<h1>${Shelfie.esc(c.nombre)}</h1>
${c.foto ? `<img class="foto" src="${Shelfie.esc(c.foto)}" alt="${Shelfie.esc(c.nombre)}">` : ""}
${c.biografia ? `<h2>Biografía</h2><p style="white-space:pre-line">${Shelfie.esc(c.biografia)}</p>` : ""}
<h2>Obras</h2>`;
html += c.obras.length ? c.obras.map(o => filaObra(o, false)).join("") : '<p class="vacio">Sin obras.</p>';
html += `<details><summary class="resumen-desplegable">Creadores relacionados</summary>
${bloqueRelacionados(c.relacionados, x => "/creador.html?" +
new URLSearchParams({ fuente: x.fuente, id: x.id }).toString())}
</details>
<p class="msg" style="margin-top:20px">Información obtenida de ${Shelfie.esc(origen)}.</p>
</article>`;
document.title = c.nombre + " - Shelfie";
caja.innerHTML = html;
}
// ---------- Creadores del catálogo de Shelfie ----------
async function cargarCreador() {
const caja = document.getElementById("contenido");
if (!creadorId) {
caja.innerHTML = '<div class="tarjeta"><h2>Falta el creador</h2><p>Entra desde la ficha de una obra.</p></div>';
return;
}
const r = await Shelfie.api("/creador/" + encodeURIComponent(creadorId));
if (!r.ok || !r.datos || typeof r.datos !== "object") {
caja.innerHTML = '<div class="tarjeta"><h2>Creador no encontrado</h2><p><a href="/search.html">Volver al buscador</a></p></div>';
return;
}
const creador = r.datos;
const destacadas = creador.destacadas || [];
const obras = creador.obras || [];
let html = `<article class="tarjeta">
<h1>${Shelfie.esc(creador.nombre)}</h1>
${creador.foto ? `<img class="foto" src="${Shelfie.esc(creador.foto)}" alt="${Shelfie.esc(creador.nombre)}">` : ""}
<h2>Biografía</h2>
<p>${Shelfie.esc(creador.biografia || "")}</p>
<h2>Obras destacadas</h2>
${destacadas.length ? destacadas.map(o => filaObra(o, true)).join("") : '<p class="vacio">Sin obras destacadas.</p>'}`;
SECCIONES.forEach(seccion => {
const lista = obras.filter(o => o.tipo === seccion.tipo);
html += `<h2>${seccion.titulo}</h2>`;
html += lista.length ? lista.map(o => filaObra(o, false)).join("") : '<p class="vacio">Nada todavía.</p>';
});
html += `<details><summary class="resumen-desplegable">Creadores relacionados</summary>
<div id="creadoresRelacionados"><p class="vacio">Cargando…</p></div></details>`;
html += "</article>";
caja.innerHTML = html;
const rel = await Shelfie.api("/creador/" + encodeURIComponent(creadorId) + "/relacionados");
document.getElementById("creadoresRelacionados").innerHTML =
rel.ok && Array.isArray(rel.datos)
? bloqueRelacionados(rel.datos, x => "/creador.html?id=" + encodeURIComponent(x.id))
: '<p class="msg error">No se han podido cargar los creadores relacionados.</p>';
}
if (fuente) { cargarExterno(); } else { cargarCreador(); }
