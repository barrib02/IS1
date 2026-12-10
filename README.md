# Shelfie

*GoodreadsPlus-1 es el nombre interno del proyecto Maven; el nombre del producto es Shelfie.*

Proyecto de **Ingeniería del Software I** (Doble Grado en Ingeniería Informática y Matemáticas).
Profesor: Gonzalo Méndez.

## Equipo

- Alba Rodríguez
- Paula Martínez
- Beatriz de Arriba
- Álvaro Mota
- Iyán Díaz

Trabajamos con la metodología **Scrum**. Product Owner: Álvaro Mota. El profesor actúa como cliente. La documentación de gestión (backlog, riesgos, sprints) está en la Wiki del repositorio.

## ¿Qué es?

Una página web que conecta a personas de todo el mundo a través de sus gustos en **películas, series, libros y videojuegos**. Cada usuario tiene en su cuenta un seguimiento de sus gustos y puede valorarlos. Esas opiniones se comparten en la web para que otros usuarios las lean.

La intención es crear una comunidad en la que se pueda recomendar y recibir recomendaciones, tanto de otros usuarios como de la propia aplicación, que tendrá en cuenta lo visto y lo valorado.

## Características

**Gestión de colecciones**
- Añadir contenido a la biblioteca personal.
- Crear listas personalizadas.
- Marcar contenido como "Pendiente", "En progreso", etc.

**Valoraciones y reseñas**
- Sistema de puntuación.
- Reseñas escritas.
- Comentarios en las reseñas.

**Social**
- Perfiles de usuario.
- Seguimiento entre usuarios.
- Actividad reciente.
- Compartir listas.

## Estructura del repositorio

```
.
├── src/
│   ├── main/
│   │   ├── java/com/example/demo/
│   │   │   ├── config/             # Configuración
│   │   │   ├── controller/         # Controladores
│   │   │   ├── dto/                # Objetos de transferencia de datos
│   │   │   ├── entity/             # Entidades
│   │   │   ├── repository/         # Repositorios
│   │   │   └── service/            # Lógica de negocio
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/            # Estilos
│   │       │   ├── images/         # Imágenes
│   │       │   └── js/             # Scripts
│   │       ├── application.properties       # Configuración de la aplicación y la base de datos
│   │       └── application-dev.properties   # Registros detallados para depurar (opcional)
│   └── test/
│       └── java/com/example/demo/
│           ├── controller/         # Pruebas de controladores
│           └── service/            # Pruebas de servicios
├── docs/                           # Arquitectura, pruebas y cómo contribuir
├── .env.example                    # Plantilla de las variables de entorno
└── pom.xml                         # Dependencias (Maven)
```

## Tecnología

| Área | Tecnología |
|---|---|
| Backend | Spring Boot 4 |
| Lenguaje | Java 17 |
| Frontend | HTML, CSS y JavaScript |
| Base de datos | PostgreSQL alojado en Neon (la base de datos es compartida por todo el equipo) |
| Build tool | Maven (wrapper `mvnw` incluido) |
| IDE | Eclipse |
| Repositorio | GitHub |
| Almacenamiento de imágenes | Cloudinary |
| Correo | SMTP de Gmail (verificación de cuenta y recuperación de contraseña) |

### APIs externas

El contenido se obtiene de tres APIs:

| Contenido | API |
|---|---|
| Películas y series | TMDB |
| Libros | Google Books |
| Videojuegos | RAWG |

## Cómo ejecutarlo

Requisitos: **JDK 17** y acceso a internet. No hace falta instalar Maven (se usa el `mvnw` incluido) ni PostgreSQL en el ordenador: la aplicación se conecta directamente a la base de datos que el equipo tiene alojada en Neon (en internet), por lo que sí hace falta conexión a internet.

1. Clonar el repositorio.
2. Definir las **variables de entorno** de la tabla siguiente. Hay un ejemplo en [`.env.example`](.env.example). El equipo comparte los mismos valores para todos (misma base de datos, mismas claves de las APIs y misma nube de imágenes), así que nadie tiene que crear cuentas ni claves. Los valores se pasan por un canal privado: **nunca se suben al repositorio**.
3. Arrancar la aplicación desde Eclipse (ejecutar la clase `GoodreadsPlus1Application` como *Spring Boot App*, con las variables definidas en la configuración de ejecución) o desde la terminal:

```bash
./mvnw spring-boot:run        # en Windows: mvnw.cmd spring-boot:run
```

4. Abrir http://localhost:8080. La página principal es el buscador (`/search.html`): la ruta `/` redirige a ella.

La aplicación se ejecuta en local, no está desplegada en Internet.

### Variables de entorno

| Variable | Para qué sirve |
|---|---|
| `DB_PASSWORD` | Contraseña de la base de datos de Neon |
| `MAIL_USER` | Cuenta de Gmail que envía los correos de verificación |
| `MAIL_PASSWORD` | Contraseña de aplicación de esa cuenta de Gmail |
| `TMDB_API_KEY` | Clave de la API de películas y series (TMDB) |
| `RAWG_API_KEY` | Clave de la API de videojuegos (RAWG) |
| `CLOUDINARY_CLOUD_NAME` | Nombre de la cuenta de Cloudinary, la nube de imágenes compartida |
| `CLOUDINARY_API_KEY` | Clave de Cloudinary |
| `CLOUDINARY_API_SECRET` | Secreto de Cloudinary |

Google Books se usa sin clave.

### Registro de consultas SQL (opcional)

Por defecto la aplicación escribe poco en la consola. Si queréis ver en la consola las consultas SQL que se lanzan a la base de datos y los mensajes detallados de seguridad (útil para encontrar errores), arrancad la aplicación así:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

En Eclipse, añadid `SPRING_PROFILES_ACTIVE=dev` a las variables de entorno de la configuración de ejecución. Si no se hace nada, la aplicación funciona igual, solo que sin ese detalle.

## Pruebas

```bash
./mvnw test
```

Hay que tener definidas las mismas variables de entorno que para arrancar la aplicación, porque dos clases de prueba (`GoodreadsPlus1ApplicationTests` y `ObraExternaServiceTest`) arrancan la aplicación completa y se conectan a la base de datos. El resto son pruebas unitarias que no necesitan ni la base de datos ni internet. Más detalle en [docs/PRUEBAS.md](docs/PRUEBAS.md).

## Documentación

- [Arquitectura y modelo de datos](docs/ARQUITECTURA.md)
- [Pruebas](docs/PRUEBAS.md)
- [Cómo contribuir](docs/CONTRIBUIR.md)
- Gestión del proyecto (Backlog, riesgos, sprints, daily, estimación): Wiki del repositorio.

## Usuarios de prueba

Hay dos roles: **usuario** y **moderador**. No hay cuentas fijas precargadas: se crean al probar la aplicación.

1. **Usuario:** registrarse en `/registro.html` con un correo real y abrir el enlace de verificación que llega por correo.
2. **Moderador:** registrar un usuario como el anterior y cambiar su campo `rol` a `MODERADOR` en la tabla `usuarios` de la base de datos. A partir de ahí, ese moderador puede nombrar a otros moderadores desde el apartado de moderación.
