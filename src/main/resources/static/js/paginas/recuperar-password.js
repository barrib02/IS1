const mensaje = document.getElementById("mensaje");
const boton = document.getElementById("enviar");

document.getElementById("formRecuperacion")
    .addEventListener("submit", async event => {

        event.preventDefault();

        boton.disabled = true;

        mensaje.textContent = "Enviando solicitud…";
        mensaje.className = "msg centrado";

        try {

            const respuesta = await fetch(
                "/api/auth/recuperar-password",
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify({
                        email: document.getElementById("email")
                            .value.trim()
                    })
                }
            );

            mensaje.textContent = respuesta.ok
                ? await respuesta.text()
                : "No se ha podido procesar la solicitud.";

            mensaje.className = respuesta.ok
                ? "msg centrado ok"
                : "msg centrado error";

        } catch (error) {

            mensaje.textContent =
                "No se ha podido conectar con el servidor.";

            mensaje.className = "msg centrado error";

        } finally {

            boton.disabled = false;
        }
    });
