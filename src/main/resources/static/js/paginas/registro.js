const mensaje = document.getElementById("mensaje");

document.getElementById("formRegistro").addEventListener("submit", async function (event) {
	event.preventDefault();

	const usuario = {
		nombre: document.getElementById("nombre").value,
		email: document.getElementById("email").value,
		password: document.getElementById("password").value
	};

	try {
		const respuesta = await fetch("/api/auth/registro", {
			method: "POST",
			headers: { "Content-Type": "application/json" },
			body: JSON.stringify(usuario)
		});

		const texto = await respuesta.text();
		mensaje.textContent = texto;
		mensaje.className = "msg centrado " + (respuesta.ok ? "ok" : "error");

		if (respuesta.ok) {
			document.getElementById("formRegistro").reset();
			ocultarPassword();
		}
	} catch (error) {
		mensaje.className = "msg centrado error";
		mensaje.textContent = "No se pudo conectar con el servidor.";
	}
});

// ---------- Mostrar la contraseña mientras se mantiene pulsado ----------
const passwordInput = document.getElementById("password");
const botonOjo = document.getElementById("mostrarPassword");

function mostrarPassword() {
	passwordInput.type = "text";
	botonOjo.setAttribute("aria-pressed", "true");
}
function ocultarPassword() {
	passwordInput.type = "password";
	botonOjo.setAttribute("aria-pressed", "false");
}

botonOjo.addEventListener("pointerdown", function (event) {
	event.preventDefault();
	botonOjo.setPointerCapture(event.pointerId);
	mostrarPassword();
});
botonOjo.addEventListener("pointerup", ocultarPassword);
botonOjo.addEventListener("pointercancel", ocultarPassword);
botonOjo.addEventListener("lostpointercapture", ocultarPassword);

botonOjo.addEventListener("keydown", function (event) {
	if (event.key === " " || event.key === "Enter") {
		event.preventDefault();
		mostrarPassword();
	}
});
botonOjo.addEventListener("keyup", ocultarPassword);
botonOjo.addEventListener("blur", ocultarPassword);
