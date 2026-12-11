# Arquitectura y modelo de datos

## 1. Visión general

Shelfie es una aplicación web monolítica hecha con Spring Boot 4 y Java 17. El navegador carga páginas HTML estáticas (en `src/main/resources/static`) que llaman por JavaScript a una API REST. La API consulta una base de datos PostgreSQL alojada en Neon y a tres APIs externas.

```mermaid
flowchart TB
    N["Navegador (HTML, CSS y JS)"]
    C["Controller"]
    S["Service"]
    R["Repository"]
    DB[("PostgreSQL en Neon")]
    N -->|"API REST"| C
    C --> S
    S --> R
    R --> DB
    S --> E1["TMDB"]
    S --> E2["Google Books"]
    S --> E3["RAWG"]
    S --> E4["Cloudinary"]
    S --> E5["Gmail SMTP"]
```

## 2. Capas

Todo el código está en el paquete `com.example.demo`.

| Paquete | Responsabilidad |
|---|---|
| `controller` | Recibe las peticiones REST, comprueba el usuario autenticado y llama a un servicio. No tiene lógica de negocio. |
| `service` | Lógica de negocio: búsqueda unificada, recomendaciones, estados, progreso, estadísticas, moderación, notificaciones, insignias, etc. |
| `repository` | Acceso a la base de datos con Spring Data JPA. |
| `entity` | Clases que se guardan en la base de datos. |
| `dto` | Objetos que se envían y reciben por la API, para no exponer las entidades directamente. |
| `config` | Seguridad (`SecurityConfig`), Cloudinary, cliente HTTP para las APIs externas y filtro de insignias. |

## 3. Modelo de datos

Las entidades se relacionan casi siempre por identificador (`usuarioId`, `obraId`…) y no con relaciones JPA. Los datos personales de cada usuario sobre una obra (estado, valoración, progreso) se guardan en tablas propias que unen a un usuario con una obra. Es la decisión que tomamos en el Sprint 1 tras ver que el estado de una obra no podía ser único para todos los usuarios (riesgo R5).

**Datos personales de cada usuario sobre una obra.** Estado y valoración guardan una fila por cada pareja usuario-obra, y la reseña cuelga de la valoración:

```mermaid
flowchart LR
    U["USUARIOS"]
    O["OBRAS"]
    EST["ESTADO_USUARIO_OBRA<br/>(estado de cada usuario<br/>en cada obra)"]
    V["VALORACIONES<br/>(puntuación de cada usuario<br/>a cada obra)"]
    R["RESENAS"]
    U --> EST
    O --> EST
    U --> V
    O --> V
    V --> R
```

**Listas y funcionalidades sociales.** Un usuario puede tener muchas listas, seguimientos, notificaciones y reportes:

```mermaid
erDiagram
    USUARIOS ||--o{ LISTAS : "crea"
    LISTAS ||--o{ LISTA_OBRAS : "contiene"
    OBRAS ||--o{ LISTA_OBRAS : "aparece en"
    USUARIOS ||--o{ SEGUIMIENTOS : "sigue"
    USUARIOS ||--o{ NOTIFICACIONES : "recibe"
    USUARIOS ||--o{ REPORTES : "envia"
```

Otras entidades: `Creador`, `GeneroObra`, `Favorito`, `ComentarioResena`, `LikeValoracion`, `Actividad`, `InsigniaUsuario`, `PreferenciasNotificacion`, `SolicitudSeguimiento`, `SancionUsuario`.

Los valores fijos (`TipoObra`, `EstadoObra`, `EstadoValidacion`, `RolUsuario`, `PrivacidadPerfil`, `MotivoReporte`, `EstadoReporte`, `TipoInsignia`, `PeriodoEstadistica`) son enumerados guardados como texto.

## 4. Roles y seguridad

- **Roles:** `USUARIO` y `MODERADOR` (`RolUsuario`). Solo el moderador valida obras, revisa reportes y suspende usuarios.
- **Contraseñas:** se guardan con BCrypt.
- **Sesión:** cookie de sesión de Spring Security. Las rutas públicas están listadas en `SecurityConfig`; el resto devuelve 401 si no hay sesión.
- **Verificación de correo:** la cuenta se crea sin verificar y se activa con un enlace que llega por correo.
- **Privacidad:** el perfil puede ser público, privado o solo para amigos (H5.3), y cada lista es pública o privada (H5.4).

### Decisión sobre CSRF

La protección CSRF de Spring Security está **desactivada** (`csrf.disable()`). Lo hacemos porque el frontend es de páginas estáticas que llaman a la API con `fetch` y no envían el token CSRF. Activarla obligaría a reescribir todas las llamadas. Es aceptable para un proyecto académico que solo se ejecuta en local, y es una limitación conocida: en un despliegue real habría que activarla y enviar el token en cada petición que modifica datos.

## 5. Configuración

- Las claves y contraseñas se leen de variables de entorno (ver el [README](../README.md)).
- `ddl-auto=update`: Hibernate crea o amplía las tablas de la base de datos de Neon al arrancar. Lo mantenemos porque la base de datos es compartida y el esquema cambia entre sprints. En un despliegue real se usaría `validate` con scripts de migración.
- Para depurar, el archivo `application-dev.properties` activa los mensajes detallados de seguridad y muestra las consultas SQL en la consola. Se usa arrancando con `-Dspring-boot.run.profiles=dev` (ver el README).

## 6. Optimización y accesibilidad

- **Tendencias:** los totales de valoraciones, reseñas y comentarios se piden a la base de datos en tres consultas agrupadas (`contarPorObra`), en lugar de varias consultas por obra.
- **Índices** en las columnas más consultadas (`obras.tipo`, `valoraciones.obra_id`, `resenas.obra_id`, `estado_usuario_obra`, `notificaciones.usuario_id`...), declarados en las entidades con `@Index`.
- **Configuración:** compresión de respuestas y pool de conexiones acotado.
- **Frontend:** el JavaScript de cada página está en `static/js/paginas/`, no dentro del HTML; hay un enlace "Saltar al contenido" en todas las páginas, y la búsqueda avisa del número de resultados a los lectores de pantalla.

## 7. Mejoras futuras

- **Dividir los servicios más grandes.** `BusquedaUnificadaService` (559 líneas), `ObraService` (499), `EstanteService` (473), `CreadoresExternosService` (439) y `RecomendacionService` (396) concentran varias responsabilidades. La división más clara sería separar `ObraService` en consulta, envío y edición, y moderación. No la hemos hecho para no tocar código que funciona y está probado a pocos días de la entrega.
- Activar CSRF y sustituir `ddl-auto=update` por migraciones (ver los apartados 4 y 5).
- Añadir pruebas de integración con una base de datos de pruebas.
