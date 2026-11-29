## Plan de pruebas – Compensar cuando el club cancela (HU 36879)

**Preparación:** arrancar la aplicación con fecha **miércoles 2 de diciembre de 2026 a las 11:00** y cargar
`data-mateo.sql` en Herramientas de desarrollador → Base de datos. Las pruebas son entre las 11:00 y las 13:00.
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
- [ ] En el dashboard, los ingresos por alquileres del 25 de noviembre bajan **480 €**.
- [ ] **Elisa** (auditora) ve en el registro el alquiler cancelado por una reparación, con el importe devuelto.

### Comprobaciones generales
- [ ] Las cancelaciones del club no bloquean a ningún socio ni le suman penalización (salvo la petición previa de
  Carmen).
- [ ] Crear un ticket de mantenimiento, sin abrir orden de reparación, no cancela ningún alquiler.
