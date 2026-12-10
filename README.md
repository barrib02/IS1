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

Trabajamos con la metodología **Scrum**. Product Owner: [pendiente: nombre del miembro designado]. El profesor actúa como cliente. La documentación de gestión (backlog, riesgos, sprints) está en la Wiki del repositorio.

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
│   │       └── application.properties   # Configuración de la aplicación y la base de datos
│   └── test/
│       └── java/com/example/demo/
│           ├── controller/         # Pruebas de controladores
│           └── service/            # Pruebas de servicios
└── pom.xml                         # Dependencias (Maven)
```

## Tecnología

| Área | Tecnología |
|---|---|
| Backend | Spring Boot 4 |
| Lenguaje | Java 17 |
| Frontend | HTML, CSS y JavaScript |
| Base de datos | PostgreSQL (gestionada con pgAdmin 4) |
| Build tool | Maven |
| IDE | Eclipse |
| Repositorio | GitHub |

### APIs externas

El contenido se obtiene de tres APIs:

| Contenido | API |
|---|---|
| Películas y series | TMDB |
| Libros | Google Books |
| Videojuegos | RAWG |

## Cómo ejecutarlo

Requisitos: **JDK 17**, **PostgreSQL** (con pgAdmin 4) y Maven (o el `mvnw` incluido, si el proyecto lo trae).

1. Clonar el repositorio.
2. Crear la base de datos en PostgreSQL desde pgAdmin 4.
3. Configurar en `src/main/resources/application.properties` la conexión a la base de datos (URL, usuario y contraseña) y las claves de las APIs de TMDB, Google Books y RAWG.
4. Arrancar la aplicación desde Eclipse (ejecutar la clase principal como *Spring Boot App*) o desde la terminal:

```bash
./mvnw spring-boot:run        # en Windows: mvnw.cmd spring-boot:run
```

5. Abrir http://localhost:8080 (puerto por defecto de Spring Boot).


La aplicación se ejecuta en local, no está desplegada en Internet.

## Usuarios de prueba

Hay dos roles: **usuario** y **moderador**.

| Rol | Email | Contraseña |
|---|---|---|
| Usuario | `[pendiente]` | `[pendiente]` |
| Moderador | `[pendiente]` | `[pendiente]` |


