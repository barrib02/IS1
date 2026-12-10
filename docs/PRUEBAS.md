# Pruebas

## 1. Qué hay

- **74 clases de prueba** en `src/test/java/com/example/demo` y **795 casos** (`@Test`).
- Organización: la misma estructura de paquetes que el código, para que cada clase de prueba esté junto a la que prueba (como pide el tema de teoría).

| Paquete | Qué prueba |
|---|---|
| `service` | Lógica de negocio: usuarios, búsqueda, valoraciones, reseñas, estados, progreso, estadísticas, recomendaciones, notificaciones, insignias, moderación, exportación, mapeo de las APIs externas. |
| `controller` | Que cada controlador llama al servicio correcto y devuelve la respuesta esperada. |
| `dto`, `entity`, `config` | Casos concretos de popularidad, tipos de insignia y filtro de insignias. |

## 2. Técnica

- **Pruebas unitarias con JUnit 5 y Mockito.** Cada clase se prueba aislada: las dependencias (repositorios, otros servicios) se sustituyen por simulaciones (`mock`), así se prueba solo el código de la clase.
- **Caja blanca:** se escriben casos a partir del código para recorrer sus ramas (por ejemplo, correo duplicado, contraseña incorrecta, usuario sin permiso, datos vacíos).
- **Caja negra:** los casos de los controladores se escriben a partir de los criterios de aceptación de cada historia del [Backlog](https://github.com/barrib02/IS1/wiki/Backlog), sin mirar cómo está hecho por dentro.
- **Pruebas de integración:** solo hay dos clases que arrancan la aplicación completa: `GoodreadsPlus1ApplicationTests` y `ObraExternaServiceTest`. Para ellas hay que tener las variables de entorno y acceso a la base de datos.

## 3. Cómo se ejecutan

```bash
./mvnw test                                   # todas
./mvnw test -Dtest=UsuarioServiceTest         # una clase
```

## 4. Limitaciones conocidas

- Las pruebas de integración son pocas: la comunicación real entre el frontend, la API y la base de datos se comprueba sobre todo a mano (riesgos R2 y R6 de [Gestión de riesgos](https://github.com/barrib02/IS1/wiki/Gesti%C3%B3n-de-riesgos)).
- No hay pruebas automáticas del frontend.
- La cobertura se mide con JaCoCo: tras `mvnw clean test` el informe queda en `target/site/jacoco/index.html`. Medición del 11/12/2026 con las primeras 677 pruebas (antes de añadir las de `ObraService`, `CreadorService`, `ExportacionService`, `NotificacionService`, `TmdbService`, `EstadisticasService`, `ProgresoService` y `UsuarioService`; habrá que volver a medir): **68 % de instrucciones, 72 % de líneas, 69 % de métodos y 56 % de ramas**.

| Paquete | Instrucciones | Ramas |
|---|---|---|
| `config` | 98 % | 66 % |
| `entity` | 84 % | 50 % |
| `dto` | 71 % | 100 % |
| `service` | 66 % | 55 % |
| `controller` | 65 % | 70 % |

  La parte menos cubierta es la de los servicios y controladores que llaman a APIs externas (ver la decisión del equipo más abajo) y los métodos auxiliares de entidades y DTO (getters y setters).
- **Decisión del equipo:** `CloudinaryService`, `EmailService`, `SimilaresExternasService`, `CreadoresExternosService` y `BuscadorCreadoresService` no tienen prueba automática propia. Dependen de servicios externos (Cloudinary, Gmail, TMDB, Google Books, RAWG): probarlos contra el servicio real haría las pruebas poco repetibles y con efectos reales (correos, imágenes en la nube compartida), y probarlos con servidores simulados solo comprobaría el propio simulador. Se verifican a mano con las claves del equipo. Los repositorios, las entidades y algunos controladores muy finos tampoco tienen prueba propia: no contienen lógica, y su comportamiento queda cubierto por las pruebas de los servicios.
