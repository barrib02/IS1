const tipo =
    new URLSearchParams(
        window.location.search)
        .get("tipo");

function crearUsuario(usuario) {

    return `
        <div class="lista">
            <span class="titulo">
                <a href="/usuario.html?id=${encodeURIComponent(usuario.id)}">
                    ${Shelfie.esc(usuario.username)}
                </a>
            </span>
        </div>
    `;
}

async function cargar() {

    const perfil =
        await Shelfie.apiSesion(
            "/api/perfil");

    const usuarioId =
        perfil.datos.id;

    const r =
        await Shelfie.apiSesion(
            "/api/usuarios/"
            + usuarioId
            + "/"
            + tipo);

    if(!r.ok) {

        document.getElementById(
            "usuarios")
            .innerHTML =
            "<p>Error al cargar.</p>";

        return;
    }

    document.getElementById(
        "titulo")
        .textContent =
        tipo === "seguidores"
        ? "Seguidores"
        : "Seguidos";

    document.getElementById(
        "usuarios")
        .innerHTML =
        r.datos
         .map(crearUsuario)
         .join("");
}

cargar();
