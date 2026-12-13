const mensaje = document.getElementById("mensaje");

document.getElementById("formLogin").addEventListener("submit", async function (event) {
	event.preventDefault();

	const credenciales = {
		email: document.getElementById("email").value,
		password: document.getElementById("password").value,
		recordar: document.getElementById("recordar").checked
	};

	try {
		const respuesta = await fetch("/api/auth/login", {
			method: "POST",
			headers: { "Content-Type": "application/json" },
			credentials: "same-origin",
			body: JSON.stringify(credenciales)
		});

		const texto = await respuesta.text();
		mensaje.textContent = texto;

		if (respuesta.ok) {
			mensaje.className = "msg centrado ok";
			// La sesión se conserva con la cookie gestionada por Spring Security.
			window.location.href = "/search.html";
		} else {
			mensaje.className = "msg centrado error";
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
