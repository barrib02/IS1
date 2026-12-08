// Avisos del navegador para las notificaciones nuevas (H5.2).
(function () {
  if (!("Notification" in window)) { return; }

  var INTERVALO = 30000; // 30 segundos
  var clave = null;
  var temporizador = null;

  async function pedir(url) {
    var r = await fetch(url, { credentials: "same-origin" });
    if (r.status === 401 || r.status === 403) { throw new Error("sin-sesion"); }
    if (!r.ok) { throw new Error("error"); }
    var texto = await r.text();
    return texto ? JSON.parse(texto) : null;
  }

  // Misma lógica que notificaciones.html para decidir a dónde lleva cada aviso.
  function destino(n) {
    if ((n.tipo === "COMENTARIO_RESENA" || n.tipo === "LIKE_RESENA") && n.obraId) {
      return "/work.html?id=" + n.obraId + (n.resenaId ? "#resena-" + n.resenaId : "");
    }
    if (n.tipo === "NUEVO_SEGUIDOR" || n.tipo === "SOLICITUD_ACEPTADA" || n.tipo === "SOLICITUD_SEGUIMIENTO") {
      return n.emisorId ? "/usuario.html?id=" + n.emisorId : "/perfil.html";
    }
    if (n.tipo === "INSIGNIA") { return "/perfil.html#insignias"; }
    if (n.tipo === "OBRA_VALIDADA" && n.obraId) { return "/work.html?id=" + n.obraId; }
    if (n.tipo === "CONTENIDO_ELIMINADO") { return n.obraId ? "/work.html?id=" + n.obraId : "/perfil.html"; }
    return "/mis-obras.html";
  }

  function ultimoVisto() {
    try {
      var v = localStorage.getItem(clave);
      return v === null ? null : Number(v);
    } catch (e) { return null; }
  }

  function guardar(id) {
    try { localStorage.setItem(clave, String(id)); } catch (e) { /* sin almacenamiento */ }
  }

  function mostrar(n) {
    try {
      var aviso = new Notification("Shelfie", { body: n.mensaje, tag: "shelfie-" + n.id });
      aviso.onclick = async function () {
        window.focus();
        try {
          await fetch("/api/notificaciones/" + n.id + "/leida", { method: "PUT", credentials: "same-origin" });
        } catch (e) { /* seguimos igualmente */ }
        aviso.close();
        window.location.href = destino(n);
      };
    } catch (e) { /* el navegador no permite crear el aviso */ }
  }

  function detener() {
    if (temporizador) { clearInterval(temporizador); temporizador = null; }
  }

  async function comprobar() {
    try {
      var prefs = await pedir("/api/preferencias-notificaciones");
      var lista = await pedir("/api/notificaciones");
      if (!Array.isArray(lista)) { return; }
      var maxId = lista.reduce(function (m, n) { return Math.max(m, n.id); }, 0);
      var visto = ultimoVisto();
      // Primera vez en este navegador: solo marcamos lo que ya existe, sin avisar.
      if (visto === null) { guardar(maxId); return; }
      var nuevas = lista.filter(function (n) { return n.id > visto && !n.leida; })
        .sort(function (a, b) { return a.id - b.id; });
      if (maxId > visto) { guardar(maxId); }
      if (prefs && prefs.avisosNavegador && Notification.permission === "granted") {
        nuevas.slice(-5).forEach(mostrar);
      }
    } catch (e) {
      if (e.message === "sin-sesion") { detener(); }
    }
  }

  async function iniciar() {
    try {
      var perfil = await pedir("/api/perfil");
      clave = "shelfie_ultima_notificacion_" + perfil.id;
    } catch (e) { return; } // sin sesión: no hacemos nada
    comprobar();
    temporizador = setInterval(comprobar, INTERVALO);
  }

  iniciar();
})();