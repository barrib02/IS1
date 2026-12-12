package com.example.demo.event;

// Evento que ActividadService publica cada vez que un usuario hace algo relevante.
// Lo escuchan los puntos/niveles (persona 1) y, si quieren, las insignias o las recomendaciones.
// tipo: ESTADO, VALORACION, RESENA, PROGRESO, LISTA...
// referencia: identifica "sobre qué" fue la acción (normalmente el id de la obra; para LISTA, el id de la lista).
public record ActividadRegistrada(Long usuarioId, Long obraId, String tipo, String referencia) {
}
