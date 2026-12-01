# Plan de pruebas – Reservas (HU 36863 y HU 36879)

**Preparación (común a las dos historias):** arrancar la aplicación con fecha **miércoles 2 de diciembre de 2026 a las
11:00** y cargar `data-mateo.sql` en Herramientas de desarrollador → Base de datos. Las pruebas son entre las 11:00 y
las 13:00. Cada historia usa instalaciones y tipos de bono distintos, así que no se estorban.

## Cancelar reservas (HU 36863)

### Cancelación individual
- [ ] **Laura** cancela la piscina del jue 3 a las 18:00 → se cancela y se devuelve el uso.
- [ ] **Laura** cancela el gimnasio del mié 2 a las 20:00 → se cancela pero no se devuelve el uso (menos de 12 h).
- [ ] **Laura**: la piscina que empieza en menos de 1 h no tiene "Cancelar" y avisa de que ya no se puede.
- [ ] **Ana**: su gimnasio de 11:00 a 13:00 sale "En curso" y no se puede cancelar.

### Cancelación en grupo
- [ ] **Lucas** cancela el pádel del jue 3 (grupo de 3, mínimo 2) → solo se cancela la suya.
- [ ] **Mateo Rubio** cancela el pádel del vie 4 (grupo de 2) → queda en "Cancelación pedida".
- [ ] **Paula Núñez** ve en esa reserva que Mateo Rubio ha pedido cancelar; al cancelar ella, se cancela la de los dos.
- [ ] **Mario** ve que Alba ha pedido cancelar; al cancelar él se cancela el grupo: a Alba se le devuelve el uso y a Mario no.
- [ ] **Hugo Menéndez** ve que Daniel Ríos ha pedido cancelar y la reserva sigue en curso.

### Penalización
- [ ] **Hugo Peña** lleva 2 de 3; al cancelar la del vie 4 se le avisa y ya no puede cancelar durante 7 días.
- [ ] **Daniel Soto** pide cancelar el tenis del jue 3 → la solicitud también le penaliza.
- [ ] **Claudia** (penalizada hasta el lun 7) no puede cancelar, pero sí reservar y entrar como acompañante.
- [ ] **Iván** (penalización acabada) tiene 0 de 3 y puede cancelar.
- [ ] **Alberto** tiene una reserva cancelada por un curso, que no cuenta para la penalización.

## Compensar cuando el club cancela (HU 36879)

Antes de cada acción, mirar los usos de bono de los socios que se van a comprobar. Los apartados usan
instalaciones distintas, así que se pueden hacer en cualquier orden.

### Cancelación por un curso
- [ ] **Laura** (administradora) crea un curso en la **Pista Polideportiva**, del mié 2 al vie 4, miércoles y viernes
  de 11:00 a 12:00, 10 plazas, entrenador **Tomás Herrero** → avisa de 4 reservas canceladas.
- [ ] **Alberto** (dos reservas) pasa de 3 a **7** usos de pista (OTHER): recupera 2 y recibe 2 extra.
- [ ] **Carmen** (reserva en curso) y **María** (reserva del viernes) pasan de 4 a **6** usos.
- [ ] **Alberto** ve en sus reservas la cancelada por el curso, con el uso devuelto y el extra.
- [ ] **Iván** y **Rosa**: la reserva ya terminada (9:00) y la de las 17:00 siguen igual, con **3** usos.

### Cancelación por una orden de reparación
- [ ] **Raúl Gómez** (empleado) abre en la incidencia de la **Pista de Baloncesto** una orden desde ahora, de 2 horas
  → pide confirmar **2** cancelaciones.
- [ ] **Carmen** pasa de 8 a **10** usos de baloncesto y **Lucía Vega** de 4 a **6**: cada miembro del grupo recibe
  lo suyo.
- [ ] **Carmen** ve la reserva cancelada por una reparación. Había pedido cancelarla, y esa petición le sigue contando
  para la penalización: **1 de 3**.
- [ ] **Lucas** y **Paula Iglesias** mantienen su reserva de las 18:00, fuera del periodo.

### Cancelación por un alquiler a terceros
- [ ] **Laura** alquila la **Pista de Baloncesto** el jue 3 a **Torneos del Norte** → el presupuesto avisa de 2 reservas:
  480 € + 6 € de indemnizaciones + 500 € de fianza = **986 €**.
- [ ] **Rosa** y **Mario** pasan de 4 a **6** usos de baloncesto.
- [ ] **Rosa** ve la reserva cancelada porque la instalación se ha alquilado, con el uso devuelto y el extra.

### Alquiler cancelado por una reparación
- [ ] En alquileres, el **Campo de Fútbol Sala** tiene uno de hoy y otro del lun 7, los dos activos.
- [ ] **Elena Torres** (empleada) abre en la incidencia del **Campo de Fútbol Sala** una orden desde ahora, de 2 horas
  → pide confirmar **1** cancelación.
- [ ] El alquiler de hoy, aunque está en curso, queda cancelado y con **980 €** devueltos a la empresa (íntegro).
- [ ] El alquiler del lun 7 sigue activo.
- [ ] En el dashboard (periodo **Año**), mirando la tarjeta **Alquileres a empresas** justo antes y después de abrir la
  orden: **Fianzas cobradas** y **Fianzas sin revisar** bajan **500 €**; **Alquileres confirmados** no cambia.
- [ ] **Elisa** (auditora) ve en el registro el alquiler cancelado por una reparación, con el importe devuelto.

### Comprobaciones generales
- [ ] Las cancelaciones del club no bloquean a ningún socio ni le suman penalización (salvo la petición previa de
  Carmen).
- [ ] Crear un ticket de mantenimiento, sin abrir orden de reparación, no cancela ningún alquiler.
