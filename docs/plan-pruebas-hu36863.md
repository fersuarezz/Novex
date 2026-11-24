## Plan de pruebas – Cancelar reservas (HU 36863)

**Preparación:** arrancar la aplicación con fecha **miércoles 2 de diciembre de 2026 a las 11:00** y cargar
`data-mateo.sql` en Herramientas de desarrollador → Base de datos. Las pruebas son entre las 11:00 y las 13:00.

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

