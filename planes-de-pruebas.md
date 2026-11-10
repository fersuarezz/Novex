**Plan de pruebas**

Usuarios: Hugo 91919191T, Claudia 92929292G, Iván 93939393M, Alba 94949494F, Laura 12345678Z (admin y socia), Ana 88888888Y (empleada y socia), Carlos 11111111H (empleado), Sergio 77777777B (de baja). D = jueves 12, H = 11:00.

- [ ] Hugo ve 14 instalaciones, sin Recepción. Funcionan el filtro por tipo y el buscador ("pabellon"). Pabellón, fútbol, tenis, Polideportiva y Baloncesto ponen "Sin bono".
- [ ] Carlos no tiene Reservas y `/my-bookings` da error de permisos. Laura y Ana sí. `/my-bookings/new?facilityId=7` vuelve a la lista.
- [ ] Se ofrecen hoy y los tres días siguientes, y el último sin horas posteriores a la actual. Una fecha lejana en `&date=` se queda en hoy. Domingo desactivado (visible desde el jueves).
- [ ] Alba reserva Piscina Municipal Centro en D a H: sale en Próximas reservas, le quedan 4 usos, H pone "Reservada" y aparece en "Ese día tienes".
- [ ] A Ana, H le pone "59 disponibles de 60". Reserva y a otro socio le pone 58.
- [ ] Con una piscina nueva de aforo 1, Hugo la reserva en D a H y a Ana ya no le sale.
- [ ] Alba en el Gimnasio: "Sin bono", enlace para comprar y botón desactivado.
- [ ] Iván reserva el Gimnasio en D de 11 a 13: gasta un uso, le quedan 4.
- [ ] Laura reserva el Gimnasio el viernes a las 11 y a las 12: el resto del viernes sale con "Límite de 24 h". En Pistas de Pádel no; en otro gimnasio creado en Herramientas sí.
- [ ] Laura en el Gimnasio el jueves: 11 y 12 libres, 13 con límite. Iván el viernes: 10 con límite, 11 libre.
- [ ] Hugo reserva Pistas de Pádel en D a H con Claudia: gastan un uso cada uno, Claudia la ve reservada por Hugo y a Laura ya no le sale H.
- [ ] Laura no puede reservar la pista sola ni con cuatro acompañantes (2 a 4), ni el Campo de Fútbol 7 con uno aunque compre bono (mínimo 14).
- [ ] Laura no puede reservar la pista en D de 12 a 14 con Iván (sin bono) y Claudia (sumaría 3 h). No reserva nadie y el fallo sale junto a cada uno.
- [ ] 00000000T, tu DNI o el de Sergio dan error bajo el campo. "Quitar del grupo" quita sin reservar.
- [ ] Calendario de la piscina, franja D a H: a Hugo "2 reservas" y "Quedan 58 plazas", a Laura "Alba, Ana". En la pista, "Grupo de 2".
- [ ] Laura crea un curso en esa piscina solo en D a H con Tomás: avisa de 2 reservas canceladas, Alba la ve "Cancelada" y recupera el uso, y a Hugo ya no le sale H. Uno en el Gimnasio el viernes a las 10 solo pisa la de Hugo: aviso en singular.
- [ ] Al comprar bonos no sale Servicios (Recepción) y sí Otra. El aforo mínimo solo aparece con tipos en grupo y da error si supera el aforo.

---

**Plan de pruebas**

Usuarios: Alberto 70707070R (socio, hoy Tenis 1 13-14 y Baloncesto 14-15), Laura 12345678Z (admin y socia, hoy Tenis 1 13-14 y Piscina de Verano Sur a las 18), Carlos 11111111H (empleado).

- [ ] Los tres entran directos al mapa. Salen las 15 instalaciones con su icono y nombre, el horario del club y la leyenda.
- [ ] Color según el estado actual. A las 13: Curso en Piscina Municipal Centro, Reservada por otro socio en Pádel 3 y Fútbol Sala, resto Abierta. A las 14: Curso en Gimnasio, también reservadas Tenis 2 y Baloncesto, y Tenis 1 vuelve a Abierta. Cerrada antes de las 08, después de las 22 y en domingo. Las incidencias no cambian el estado.
- [ ] Alberto a las 13 ve Tenis 1 como Reservada por ti y Baloncesto con borde discontinuo; a las 14, Baloncesto como Reservada por ti. Laura ve Tenis 1 como suya y la Piscina de Verano Sur con borde discontinuo.
- [ ] Funcionan y se combinan los filtros de tipo, estado y "Solo donde tengo reservas hoy". Sin resultados sale un aviso.
- [ ] Alberto y Laura tienen el filtro de sus reservas y Carlos no.
- [ ] La ficha muestra estado, tipo, tipo de reserva, horario, cursillos de hoy (Pabellón: Clase abierta de yoga "Solo hoy" y Yoga) y reservas que no han acabado.
- [ ] No salen competiciones (no hay en los datos), cursillos ni reservas de otros días (Spinning, Pilates, Pádel adultos, la de Hugo del viernes).
- [ ] Reservar lleva al formulario y Más información a su página. A Carlos y en Recepción no sale Reservar.
- [ ] Laura ve quién ha reservado (María y Carmen en Pádel 3, Alberto en Tenis 1). Alberto y Carlos no.
