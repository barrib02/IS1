async function cargar() {
	const r = await Shelfie.api("/api/listas/publicas");
	const caja = document.getElementById("listas");

	if (!r.ok || !Array.isArray(r.datos)) {
		caja.innerHTML = '<p class="vacio">No se han podido cargar las listas. ¿Has iniciado sesión?</p>';
		return;
	}
	if (r.datos.length === 0) {
		caja.innerHTML = '<p class="vacio">Todavía no hay listas públicas.</p>';
		return;
	}

	// Cada lista es una tarjeta; Shelfie.esc evita inyección de HTML.
	caja.innerHTML = r.datos.map(l => `
		<article class="tarjeta-obra">
			<h3><a href="/lista.html?id=${l.id}">${Shelfie.esc(l.nombre)}</a></h3>
			<p>Creada por ${Shelfie.esc(l.creador)}</p>
			<p>${Shelfie.esc(l.descripcion || "")}</p>
		</article>`).join("");
}
cargar();
