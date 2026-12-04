// /js/reportes.js — Diálogo para reportar contenido. Uso: Reportes.abrir("RESENA", 12)
const Reportes = (() => {

    // Las claves deben coincidir con el enum MotivoReporte del servidor.
    const MOTIVOS = {
        SPAM: "Spam o publicidad",
        ACOSO: "Acoso o insultos",
        ODIO: "Discurso de odio",
        CONTENIDO_SEXUAL: "Contenido sexual",
        SPOILERS: "Spoilers sin avisar",
        OTRO: "Otro motivo"
    };

    let dialogo = null;   // se crea una sola vez, la primera vez que se usa

    function crearDialogo() {
        const d = document.createElement("dialog");
        d.className = "tarjeta";
        d.innerHTML = `
            <form id="formReporte">
                <h2>Reportar contenido</h2>
                <div class="grupo">
                    <label for="motivoReporte">Motivo</label>
                    <select id="motivoReporte" required>
                        ${Object.entries(MOTIVOS).map(([k, v]) => `<option value="${k}">${v}</option>`).join("")}
                    </select>
                </div>
                <div class="grupo">
                    <label for="detalleReporte">Detalles (opcional)</label>
                    <textarea id="detalleReporte" maxlength="500"></textarea>
                </div>
                <p id="msgReporte" class="msg" role="status" aria-live="polite"></p>
                <div class="acciones">
                    <button type="submit" class="btn">Enviar reporte</button>
                    <button type="button" class="btn btn-sec" id="cancelarReporte">Cancelar</button>
                </div>
            </form>`;
        document.body.appendChild(d);
        d.querySelector("#cancelarReporte").addEventListener("click", () => d.close());
        return d;
    }

    // Abre el diálogo para un contenido concreto.
    function abrir(tipoContenido, contenidoId) {
        if (!dialogo) { dialogo = crearDialogo(); }

        const form = dialogo.querySelector("#formReporte");
        const msg = dialogo.querySelector("#msgReporte");
        form.reset();
        msg.textContent = "";

        // onsubmit (no addEventListener) para reemplazar el manejador anterior
        // y no enviar el reporte del contenido anterior.
        form.onsubmit = async evento => {
            evento.preventDefault();

            const r = await Shelfie.api("/api/reportes", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    tipoContenido,
                    contenidoId,
                    motivo: dialogo.querySelector("#motivoReporte").value,
                    detalle: dialogo.querySelector("#detalleReporte").value
                })
            });

            if (r.status === 401) { window.location.href = "/login.html"; return; }

            if (r.ok) {
                msg.className = "msg ok";
                msg.textContent = "Gracias. Un moderador revisará el reporte.";
                setTimeout(() => dialogo.close(), 1500);
            } else {
                // El servidor devuelve texto claro: "Ya has reportado este contenido", etc.
                msg.className = "msg error";
                msg.textContent = typeof r.datos === "string" && r.datos
                    ? r.datos : "No se ha podido enviar el reporte.";
            }
        };

        dialogo.showModal();   // abre el diálogo como ventana modal
    }

    return { abrir };
})();