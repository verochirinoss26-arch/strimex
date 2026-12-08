# Strimex

Recomendador de películas y series. Cada perfil recibe sugerencias según lo que vio, las estrellas que puso, sus comentarios y los géneros que eligió. El recomendador se llama **Arbolito** y junta varias ideas: gente con gustos parecidos, géneros favoritos, un árbol de decisión y factorización de matrices.

**Página en línea:** https://strimex.onrender.com (la primera visita puede tardar un minuto en despertar)

Cuenta para probar: usuario `lucia2026`, contraseña `Rosa2026!`

## Qué tiene

- Cuentas con usuario y contraseña, y hasta 5 perfiles por cuenta, cada uno con foto, fondo y gustos.
- Inicio con recomendaciones, búsqueda y categorías.
- «Mi rincón»: por qué te recomienda cada título y lo que Arbolito sabe de ti.
- «Arbolito»: cómo elige y una prueba en vivo con títulos escondidos.

## Cómo está hecho

- Servidor en Java 17 (sin frameworks), páginas en HTML, CSS y JavaScript.
- Base de datos MySQL 8 en la PC y PostgreSQL (Neon) en la nube.
- Fotos de perfil en Cloudinary cuando corre en la nube.
- Se publica en Render con el `Dockerfile`.

Más detalle en `docs/LEEME.txt`.
