
	let usuarios = [];
	let pestañaActual = "ACTIVOS";



	async function cargar() {

	    const r =
	        await Shelfie.apiSesion(
	            "/api/moderacion/usuarios"
	        );

	    if (!r.ok) {
	        return;
	    }

	    usuarios = r.datos;

	    pintar();
	}


	function pintar() {

	    const contenedor =
	        document.getElementById(
	            "usuarios"
	        );

	    if (pestañaActual === "HISTORIAL") {

	        cargarHistorialGeneral();

	        return;
	    }

	    let visibles = usuarios;

	    if (
	        pestañaActual
	        ===
	        "ACTIVOS"
	    ) {

	        visibles =
	            usuarios.filter(
	                u => !u.suspendido
	            );
	    }

	    if (
	        pestañaActual
	        ===
	        "SUSPENDIDOS"
	    ) {

	        visibles =
	            usuarios.filter(
	                u => u.suspendido
	            );
	    }

	    contenedor.innerHTML =
	        visibles
	        .map(u => `

	            <div class="persona">

	                <span class="titulo">

	                    ${u.nombre}

	                </span>

	                <span class="chip">

	                    ${
	                        u.suspendido
	                        ? "Suspendido"
	                        : "Activo"
	                    }

	                </span>

	                <div class="acciones acciones-derecha">

	                    ${
	                        u.suspendido

	                        ?

	                        `<button
	                            class="btn"
	                            onclick="restaurar(${u.id})">

	                            Restaurar

	                         </button>`

	                        :

	                        `<button
	                            class="btn btn-peligro"
	                            onclick="suspender(${u.id})">

	                            Suspender

	                         </button>`
	                    }

	                </div>

	            </div>

	        `)
	        .join("");
	}

	async function cargarHistorialGeneral() {

	    const r =
	        await Shelfie.apiSesion(
	            "/api/moderacion/usuarios/historial"
	        );

	    const contenedor =
	        document.getElementById(
	            "usuarios"
	        );

	    if (!r.ok) {

	        contenedor.innerHTML =
	            "<p>Error al cargar</p>";

	        return;
	    }

	    if (r.datos.length === 0) {

	        contenedor.innerHTML =
	            "<p class='vacio'>No hay sanciones</p>";

	        return;
	    }

	    contenedor.innerHTML =
	        r.datos
	        .map(s => `

	            <div class="callout">

	                <b>

	                    ${
	                        s.suspension
	                        ? "Suspensión"
	                        : "Restauración"
	                    }

	                </b>

	                <br>

	                ${s.motivo}

	                <br>

	                <small>
	                    ${s.fecha}
	                </small>

	            </div>

	        `)
	        .join("");
	}

async function suspender(id) {

    await Shelfie.apiSesion(
        "/api/moderacion/usuarios/"
        + id
        + "/suspender",
        {
            method:"PUT"
        }
    );

    cargar();
}

async function restaurar(id) {

    await Shelfie.apiSesion(
        "/api/moderacion/usuarios/"
        + id
        + "/restaurar",
        {
            method:"PUT"
        }
    );

    cargar();
}

document
.getElementById(
    "tabActivos"
)
.addEventListener(
    "click",
    () => {

        pestañaActual =
            "ACTIVOS";

        pintar();
    });

document
.getElementById(
    "tabSuspendidos"
)
.addEventListener(
    "click",
    () => {

        pestañaActual =
            "SUSPENDIDOS";

        pintar();
    });

document
.getElementById(
    "tabHistorial"
)
.addEventListener(
    "click",
    () => {

        pestañaActual =
            "HISTORIAL";

        pintar();
    });

cargar();
