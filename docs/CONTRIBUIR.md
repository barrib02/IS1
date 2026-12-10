# Cómo contribuir

## Cómo trabajamos con Git

Todo el equipo trabaja directamente sobre `main`, sin ramas por funcionalidad. Para que eso funcione sin perder trabajo (riesgo R3):

- Hacer `git pull` antes de empezar a trabajar y antes de cada `git push`.
- Subir cambios pequeños y con frecuencia, para que los conflictos sean pequeños.
- Avisar en el daily o por el canal del equipo cuando se vaya a tocar un archivo compartido (por ejemplo `shelfie.css`, `SecurityConfig` o `application.properties`).
- Si hay un conflicto, lo resuelven juntas las dos personas implicadas.

## Mensajes de commit

Cada commit empieza por el número de la historia a la que pertenece, para poder seguir cada historia del Backlog hasta su código:

```
H2.4: mostrar obras similares en la ficha
H6.1: no guardar el correo si falla el envío de verificación
Docs: actualizar el README
Fix: corregir el orden de las estrellas en las valoraciones
```

Para cambios que no son de una historia concreta se usa `Docs:`, `Fix:` o `Refactor:`.

## Antes de subir cambios

1. Ejecutar `./mvnw test`.
2. Comprobar que la aplicación arranca.
3. Que otro miembro del equipo revise el cambio (Definition of Done).
4. No subir nunca claves ni contraseñas: usar las variables de entorno del [README](../README.md).
