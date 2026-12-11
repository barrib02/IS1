const token = new URLSearchParams(
    window.location.search
).get("token");

// Retiramos el token de la barra de direcciones.
history.replaceState(
    null, "", "/restablecer-password.html"
);

const formulario = document.getElementById("formPassword");
const mensaje = document.getElementById("mensaje");
const boton = document.getElementById("guardar");

function mostrar(texto, correcto) {

    mensaje.textContent = texto;

    mensaje.className = correcto
        ? "msg centrado ok"
        : "msg centrado error";
}

if (!token || !/^[A-Za-z0-9_-]{43}$/.test(token)) {

    formulario.hidden = true;

    mostrar("El enlace de recuperación no es válido.", false);
}

formulario.addEventListener("submit", async event => {

    event.preventDefault();

    const password = document.getElementById("password").value;

    const confirmar = document.getElementById("confirmar").value;

    if (password !== confirmar) {

        mostrar("Las contraseñas no coinciden.", false);
        return;
    }

    if (new TextEncoder().encode(password).length > 72) {

        mostrar("La contraseña es demasiado larga.", false);
        return;
    }

    boton.disabled = true;

    try {

        const respuesta = await fetch(
            "/api/auth/restablecer-password",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    token: token,
                    password: password
                })
            }
        );

        if (respuesta.ok) {

            formulario.reset();
            formulario.hidden = true;

            mostrar(await respuesta.text(), true);

        } else {

            const texto = await respuesta.text();

            mostrar(
                respuesta.status === 400 &&
                !texto.startsWith("{")
                    ? texto
                    : "No se ha podido restablecer la contraseña.",
                false
            );
        }

    } catch (error) {

        mostrar(
            "No se ha podido conectar con el servidor.",
            false
        );

    } finally {

        boton.disabled = false;
    }
});
