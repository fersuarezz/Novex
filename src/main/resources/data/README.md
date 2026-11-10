# Datos de cada desarrollador

Cada uno puede tener aquí su `data-<nombre>.sql` con lo que necesita para enseñar sus historias de usuario.
En **Herramientas de desarrollador → Base de datos → Datos iniciales** se elige cuál cargar:

1. se recrea el esquema (`schema.sql`),
2. se cargan los datos comunes (`../data.sql`),
3. y encima, los del fichero elegido.

Solo se carga uno a la vez, así que los de distintos desarrolladores no chocan entre sí.
