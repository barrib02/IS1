# Cómo contribuir

## Ramas

- `main` es la rama estable. Cada funcionalidad se desarrolla en su propia rama (riesgo R3) y se fusiona cuando cumple la Definition of Done de la Wiki.
- Nombre de la rama: `h2.4-obras-similares` (número de la historia y una descripción corta).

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
