# Requisitos de Sistema (HUs)

## US01. Como empleado del club quiero solicitar permisos y vacaciones
Un empleado dispone de 22 días hábiles de vacaciones y 11 de asuntos propios, empezando el año natural el 1 de febrero y acabando el 31 de enero del año siguiente. Solamente se pueden solicitar permisos dentro del año natural en curso y con fecha de inicio no anterior al día de hoy no exigiéndose una antelación mínima. Una solicitud que queda fuera del año natural en curso se rechaza con un error de validación y no llega a crearse.

Tras enviar la solicitud el empleado, el sistema la valida y la deniega automáticamente en los siguientes casos: (1) solapamiento con otro permiso del mismo empleado (no puede tener dos a la vez), (2) falta de días suficientes del tipo solicitado o  (3) que deje las instalaciones de su equipo descubiertas. Las instalaciones se consideran cubiertas cuando al menos un miembro activo está disponible durante todas las horas que está abierta, de lunes a sábado. La ventana de comprobación abarca 90 días naturales.

Las solicitudes denegadas automáticamente se crean igualmente, figurando en el panel del empleado en estado denegada junto con su motivo. Las solicitudes válidas llegan al administrador, que puede aceptarlas o denegarlas, la denegación conlleva aportar el motivo por el cual se rechaza. Tras la aceptación de cualquier solicitud, el sistema debe recalcular las solicitudes pendientes (del mismo equipo) y denegar automáticamente aquellas que ya no puedan concederse.

El empleado puede cancelar su solicitud siempre que no esté aprobada y consultar el estado de todas ellas en el panel. Si el empleado está desactivado, sus solicitudes pendientes dejan de aparecer al administrador. Una solicitud aprobada figurará en el panel con dicho estado.

## US02. Como administrador quiero ver la disponibilidad de mis empleados
El administrador puede comprobar la disponibilidad de los empleados para un día y una hora concretos. La disponibilidad puede consultarse mediante dos vistas: una por instalaciones, en la que figuran los empleados que las mantienen, y otra por equipos. En ambas vistas se distingue, sin abrir el detalle, si el empleado está trabajando a esa hora, está descansando o se encuentra de vacaciones o permiso. Para cada empleado se puede consultar de forma individual su detalle, que muestra su estado, su equipo y el instante consultado.

Se deben mostrar todos los empleados activos, incluso aquellos cuya jornada no incluye ese día y hora. La vista de equipo solo lista los empleados activos: un empleado desactivado deja de figurar y sus horas no cuentan para la disponibilidad.

## US03. Como administrador quiero crear un empleado añadiéndole una jornada laboral
El administrador debe poder crear empleados indicando su nombre, apellidos, correo, NIF, dirección y jornada. El NIF y el correo del usuario deben tener formatos válidos y no coincidir con los de otro usuario, incluidos los empleados desactivados. La eliminación de un empleado es una desactivación, no un borrado.

Existen dos tipos de jornada: completa (8 horas diarias, 40 semanales) o media (4 horas diarias, 20 semanales); no hay jornada partida. Las jornadas son siempre de cinco días consecutivos, sin incluir el domingo ni días sueltos o intercalados (p. ej., lunes, martes, miércoles, jueves y sábado no es una jornada válida). La jornada laboral tiene la misma hora de entrada y de salida todos los días, queda siempre dentro del horario de apertura del club (8:00-20:00) y comienza y acaba en punto.

Los contratos tienen una fecha de inicio y una fecha de fin. La fecha de inicio puede ser anterior a la actual o futura (el empleado empieza a trabajar en una fecha determinada); el empleado comienza a trabajar cuando tiene un horario efectivo. Un empleado puede no pertenecer temporalmente a ningún equipo.

## US04. Como administrador quiero crear un equipo de trabajo
Los equipos de trabajo están formados por dos o más empleados que tienen exclusividad con ese equipo. Un equipo de trabajo se encarga del mantenimiento y de la limpieza de una o más instalaciones, y cada instalación es atendida por un solo equipo.

Al igual que los equipos, las instalaciones pueden quedar temporalmente sin equipo (p. ej., al crearlas) y abren en el mismo horario que el centro. Al crear un equipo se debe verificar que cubre todas las instalaciones asignadas: durante los siguientes 90 días naturales se debe comprobar que, a cualquier hora de lunes a sábado, hay al menos un miembro trabajando.

La cobertura se computa por equipo: no hace falta un empleado para cada instalación, basta con que el equipo tenga al menos un empleado trabajando. Los entrenadores no pueden formar parte de los equipos de trabajo.

## US05. Como administrador quiero editar/eliminar un empleado
El administrador debe poder editar los datos personales del empleado (nombre, apellidos, correo, NIF y/o dirección), así como sus jornadas. Se deben realizar las mismas validaciones que en la creación. Un empleado tiene en cada momento una sola jornada, pero puede encadenar varias a lo largo del tiempo con características distintas (horas, tipo, fechas, etc.), siempre que no exista solapamiento entre ellas; puede haber periodos sin jornada entre ellas.

Una jornada nueva puede sustituir a la vigente: si se solapa con una jornada existente, el sistema pide confirmación y la sobrescribe en el sitio (no la cierra el día anterior). La jornada nueva debe cumplir las reglas de creación.

Un permiso solicitado no condiciona la jornada: solo cuentan los permisos aprobados para el cómputo de la disponibilidad. Si el empleado pertenece a un equipo y su jornada cambia, el equipo debe seguir cubriendo las instalaciones: al menos un miembro activo trabajando durante todas las horas que el club esté abierto. Si no se cumple, el cambio se rechaza y se indica el primer día que incumple la cobertura. Los fallos de validación impiden cualquier modificación.

Eliminar un empleado desde la parte de administración es desactivarlo: se mantienen sus jornadas, sus incidencias pasadas y su pertenencia a equipos. Los empleados eliminados no se pueden reactivar. Un empleado eliminado no cuenta para el cómputo de ninguna disponibilidad, a pesar de seguir figurando en el equipo. Su eliminación solo es posible si el equipo mantiene la cobertura; en caso contrario, se rechaza. Las incidencias asignadas al empleado eliminado se reasignan siguiendo la misma estrategia que la asignación automática de incidencias, y sus solicitudes pendientes dejan de figurar al administrador.

## US06. Como empleado del club quiero monitorizar el agua de las piscinas
El empleado debe poder introducir manualmente cinco parámetros, como números decimales, en las instalaciones de tipo piscina que tiene asignadas: pH, cloro libre, alcalinidad, ácido cianúrico y dureza cálcica.
El histórico de una piscina muestra todas sus mediciones, de la más reciente a la más antigua.

Los umbrales para estas mediciones son: pH entre 6.0 y 9.0; cloro mayor que 0 y menor que 5.0 ppm; alcalinidad entre 40 y 200 ppm; ácido cianúrico menor que 75 ppm; y dureza cálcica entre 50 y 899 ppm.

Si alguna medición cruza el umbral, se debe crear una única incidencia que recoja los parámetros fuera de rango, indicando cuáles son, así como la instalación, el empleado y la descripción del problema. Se debe notificar al empleado la creación de la incidencia, y este puede ver en el histórico todas las mediciones de la piscina, de la más reciente a la más antigua.

## US07. Como empleado del club quiero abrir una incidencia
Los empleados (entrenadores inclusive) deben poder crear incidencias indicando la instalación afectada, el tipo y una descripción. Las incidencias se crean en estado ABIERTA y se asignan automáticamente (con la misma fecha y hora) al empleado del equipo que mantiene la instalación que trabaje en las próximas 24 h y tenga el menor número de incidencias asignadas. Las 24 h se computan solo sobre los días en que abre el club (de lunes a sábado): el domingo no cuenta, de modo que una incidencia abierta el sábado por la tarde se asigna a un empleado que trabaje en las siguientes 24 h de apertura del club (el lunes). Si aun así ningún empleado del equipo trabaja en ese plazo, la incidencia no se crea y se informa al usuario de que no hay ningún empleado disponible.

La creación y la asignación deben quedar registradas como dos eventos; en la asignación, el actor es el Sistema. Para una misma instalación solo puede haber una incidencia abierta del mismo tipo el mismo día natural: las sucesivas se incorporan como comentario y se devuelve al usuario la referencia de la existente, donde podrá comentar y ver los comentarios de los otros usuarios o empleados.

Los usuarios pueden consultar y comentar las incidencias que han creado. Si una incidencia está en estado PENDIENTE_RESPUESTA, al añadir un comentario vuelve automáticamente a ASIGNADA.

## US08. Como empleado del club quiero gestionar el estado de mis incidencias asignadas
Los empleados tienen dos acciones posibles sobre las incidencias que tengan asignadas: (1) cerrarlas definitivamente, aportando de forma obligatoria un comentario de resolución, con lo que pasan a estado CERRADA, o (2) pedir más detalles al autor, con lo que pasan a PENDIENTE_RESPUESTA. Una incidencia en estado CERRADA no debe poder reabrirse ni admitir nuevos comentarios.

Toda transición o cambio de estado, asignación o reasignación debe figurar para su posterior consulta, indicando qué cambió, quién lo hizo y cuándo. Si es automático, el actor es el "Sistema". Cada acción se registrará como un evento separado: al crear, "X creó la incidencia" y "Sistema asignó a Y", aunque ocurran a la vez; al cerrar, "Y comentó 'Solucionado'" y "Y cerró la incidencia". Los eventos del registro deben figurar en una vista global, junto con los comentarios.

## US09. Como socio quiero ver un plano de las instalaciones
Los socios deben tener disponible, como pantalla principal de la aplicación, un plano con la ubicación de las instalaciones, su horario y los eventos del día en curso, como los cursillos.

Un administrador o un empleado pueden ser socios del club. Los horarios de las instalaciones deben mostrarse en cada franja horaria: abierta, cerrada, reservada o con cursillo. Las incidencias no modifican directamente este estado, de modo que una instalación con incidencia puede seguir abierta.

El plano solamente muestra las reservas del día en curso, sin las finalizadas ni las futuras, y destaca las instalaciones en las que el usuario ya tiene reservas. Se debe poder filtrar, con todos los filtros a la vez, por tipo de instalación, por estado y por instalaciones donde el usuario tiene reserva (hoy).

Las instalaciones pertenecen a distintos tipos (p. ej., piscina, cancha de fútbol, cancha de pádel y gimnasio) y tienen distinto tipo de uso: individual y/o colectivo.

## US10. Como socio quiero comprar bonos de las instalaciones
Los socios deben poder comprar bonos, que se pagan al momento. Los bonos son específicos del tipo de instalación (p. ej., piscinas o pistas de pádel) y tienen un determinado número de usos (p. ej., 5, 10, 15, 20...). La compra de varios bonos aplica descuentos por cantidad: 20 % con dos bonos, 25 % con tres y 30 % con cuatro o más. Además, hay descuentos personales del 5 % por cada una de las siguientes condiciones que se cumpla: (1) tener familia en el club, (2) ser menor de edad y/o (3) tener más de 65 años.

Todos los descuentos son acumulables y se aplican de forma sucesiva: cada descuento se calcula sobre el precio ya descontado (p. ej., un 20 % por cantidad y un 5 % personal dejan el precio en el 76 %, no en el 75 %). El descuento familiar depende de las relaciones familiares ya existentes en el club.

## US11. Como socio quiero hacer reservas en las instalaciones
Los socios pueden reservar las instalaciones de forma individual o en grupo, según el tipo de instalación, siempre que tengan al menos un bono con un uso disponible correspondiente a ese tipo. Se permiten reservas de una o dos horas, a elegir por el socio, con una antelación máxima de 72 h (se pueden pedir desde el día de hoy y hasta tres días después, de lunes a sábado y entre las 08:00 y las 22:00) y un máximo de 2 horas de reserva cada 24 horas naturales por tipo de instalación, gastando un uso por reserva (independientemente de si es de una o dos horas). Solamente se permite reservar las instalaciones habilitadas para ello, y cada instalación está asociada a un único deporte.

En las instalaciones de uso individual pueden hacerse tantas reservas como permita su aforo. Las reservas colectivas usan la instalación en exclusiva, y el número de participantes debe estar entre el mínimo que fija el deporte (p. ej., 2 en pádel, 14 en fútbol) y el aforo (p. ej., 4 en pádel, 32 en fútbol). En una reserva grupal, el socio añade a los demás participantes y el sistema comprueba que todos cumplen los requisitos de reserva (bono disponible y límite de 24 h) antes de confirmarla.

Una instalación no puede tener cursillos y reservas en el mismo horario: si se crea un cursillo que se solapa con una reserva existente, esta se cancela, se notifica al usuario y aparece en el panel de reservas con el motivo de cancelación.

## US12. Como administrador quiero ver las últimas incidencias
El administrador debe poder ver las incidencias del club en un listado paginado, que permita seleccionar la cantidad de incidencias por página (por defecto, 10) y filtrarlas por fecha, tipo, empleado asignado y creador.
Un listado análogo está también disponible para el empleado, pero mostrando sus incidencias asignadas y también las que ha creado o reportado.

El administrador puede reasignar una incidencia y cambiar su estado manualmente. La reasignación solo es posible a uno de los empleados del mismo equipo que cumplan los mismos requisitos que la asignación automática (instalación asignada y trabajo en las próximas horas), con la diferencia de que, en la reasignación manual, basta con que el empleado trabaje en las próximas 72 horas (la asignación automática usa 24 horas), en ambos casos el cómputo se hace solo sobre los días en que abre el club.
Una incidencia cerrada no se puede reabrir ni cambiar de estado. Cualquier reasignación y/o cambio de estado debe quedar registrado, indicando qué cambió, quién lo hizo y cuándo, y mostrarse tanto al usuario que la creó como al empleado asignado, junto con los comentarios.

## US13. Como administrador quiero generar recibos
El administrador debe poder generar los recibos mensuales correspondientes a los cursos en los que el socio está inscrito. Cada socio tiene un único recibo por mes, con todos los cursos en los que está apuntado, sin incluir los cursos en lista de espera. El recibo lleva un identificador numérico (#id), el importe de las cuotas, el nombre y apellidos del socio, la fecha de valor (el día 1 del mes en que se emite), la fecha de emisión (el día en que se emite el recibo), la cuenta bancaria del cargo y el concepto (por defecto, "Cuota Curso YY mes X"). Cada socio tiene una única cuenta bancaria, que se solicita durante su registro.

Solamente se pueden emitir recibos actuales o pasados que no se hayan emitido ya, y la fecha de generación debe ser igual o posterior a la de valor. Solamente se puede añadir un recibo por socio, mes y año, y se impide añadir al lote un recibo ya generado.

Si un socio se inscribe en un curso después de que se haya emitido su recibo de dicho mes, el mes siguiente se crea una cuota retroactiva por el mes completo anterior de ese curso, con el concepto "Cuota retroactiva del Curso YY mes XX-1".

Los recibos se exportan en lotes formados por recibos de la misma entidad bancaria (mismos cuatro dígitos de entidad del IBAN). La generación de un lote produce siempre ficheros SEPA de pago único, nunca recurrente (uno por recibo), cada uno de un único deudor. Cada fichero se genera y se descarga una única vez, en XML o en texto plano.

Los recibos siguen el siguiente flujo de estados: NO GENERADO (no marcado para generar), GENERADO (marcado para generar en un lote), EMITIDO (generado y adscrito a un lote), COBRADO (el banco ha respondido el lote y el recibo no figura como devuelto) y DEVUELTO (figura en la respuesta del banco como devuelto, con su motivo).

## US14. Como administrador quiero procesar los ficheros que devuelva el banco
El administrador sube a la plataforma el fichero con la respuesta del banco para un lote determinado, que contiene los recibos que no se han podido cobrar, con el motivo de cada devolución. El fichero, en un formato legible tanto por humanos como por máquinas, permite marcar los recibos como devueltos y como cobrados, guardando la trazabilidad de cuándo se cobraron y/o devolvieron y por qué.

## US15. Como administrador quiero tener un dashboard del club
El administrador debe poder acceder a un dashboard que le ofrecerá tres vistas: semana, mes y año en curso. La semana incluirá los días transcurridos (p. ej., si estamos a lunes, solamente ese día; si estamos a sábado, lunes, martes, miércoles, jueves, viernes y sábado).

En el dashboard se deben mostrar KPIs y gráficas interactivas que, al hacer clic, naveguen hasta el detalle que resumen; por ejemplo, al pulsar las incidencias cerradas se llevará al listado de incidencias con dicho filtro.

El dashboard debe presentar como mínimo lo siguiente: la recaudación por bonos y cursillos, la cantidad de bonos y de qué tipo, el uso de las instalaciones (KPI de uso medio por socio), la cantidad de incidencias por estado y el tiempo medio de resolución (KPI). Para las incidencias se deben mostrar sus diferentes estados agrupados por día, semana o mes. La recaudación cuenta solo los recibos marcados como cobrados; los recibos pendientes de cobro o devueltos no figuran. Se debe poder discriminar por tipo de instalación y por bonos o cursillos.

## US16. Como administrador quiero crear cursos
Los administradores pueden crear cursos ligados a instalaciones, con una fecha de inicio y de fin, y asignados a un entrenador. Los cursos se imparten varias veces por semana (en los días de apertura que elija el administrador), siempre los mismos días y a las mismas horas, con una duración de una o dos horas y comenzando siempre en punto. El administrador estipula las plazas al crear el curso, que pueden no ocupar todo el aforo, y puede disponer de varios cursos simultáneos siempre que las plazas nunca superen el aforo de la instalación. Los cursos anulan las reservas que pudiesen existir en la instalación, notificando a los socios la cancelación y su causa.

Los entrenadores son un tipo de empleado con idéntica restricción en cuanto al tipo de jornada. No resuelven incidencias (aunque pueden abrirlas) ni cuentan para la cobertura del mantenimiento de las instalaciones; únicamente pueden dar cursos en cualquier instalación, siempre que no se solapen sus horarios.

Los socios pueden inscribirse en un curso en cualquier momento y pertenecen a él hasta que solicitan la baja. Si el curso está completo, pasan a una lista de espera y entran automáticamente cuando exista una plaza libre.

## US17. Como auditor externo quiero poder ver la situación del club
El sistema puede disponer de uno o varios auditores que acceden únicamente a la parte de auditoría para consultar los datos del sistema. Las cuentas de auditor las da de alta el administrador, indicando nombre, apellidos, NIF, correo y una fecha de caducidad posterior a la fecha actual. La aplicación genera la contraseña y la muestra una única vez para que el administrador pueda copiarla y enviársela al auditor por un medio externo. El administrador puede ver las distintas cuentas y su estado, así como volver a emitir una cuenta caducada con el mismo NIF y correo, pero con una contraseña nueva.

La parte de auditoría contiene el registro de las acciones que causan algún cambio en la aplicación, incluidas las del propio sistema y sus consecuencias sobre otros usuarios. No registra consultas ni intentos que no produzcan una modificación. Para cada acción se guarda cuándo se hizo, quién y con qué rol, a qué parte de la aplicación pertenece, sobre qué elemento y sus datos relevantes.

Esta sección es de consulta (no permite modificar ni borrar) y permite filtrar de forma interactiva: ordenando por columnas y filtrando por fechas, usuarios, roles, módulos y acciones, con sus detalles. Los datos pueden exportarse, seudoanonimizando a las personas que aparecen en ellos con un identificador que solo el club conoce. Los DNI, NIE, IBAN, correos y teléfonos se muestran parcialmente ocultos.

La sección presenta cuatro resúmenes en pestañas, partiendo de un filtrado del mes en curso, modificable a cualquier otro periodo. El resumen económico muestra los ingresos percibidos (bonos vendidos y cuotas cobradas), su evolución por mes y las cuotas según el estado del recibo. El resumen de incidencias muestra las incidencias abiertas, cerradas y sin resolver, así como el tiempo medio de resolución desglosado por tipo, instalación y empleado. El resumen de uso de instalaciones muestra las reservas no canceladas, las horas ocupadas y la ocupación, entendida como las horas con reserva respecto a las horas que abre el club. El resumen de reparaciones muestra la cantidad de órdenes de reparación, sus horas estimadas y las reservas que se han cancelado.

Los datos se pueden exportar seleccionando el periodo, la información a incluir y el formato: el formato por defecto es un Excel con la información en hojas separadas, y los resúmenes se pueden descargar también en PDF y CSV.

## US18. Como administrador quiero mejorar el dashboard
El administrador quiere poder realizar comparaciones en el dashboard del sistema. Para un periodo dado, debe poder elegir cualquier rango de fechas con tres modos: (1) original, que se extiende al rango elegido; (2) comparativa, donde se pueden seleccionar distintos filtros para comparar gráficas; y (3) comparar datos y gráficas en varias dimensiones y rangos de fechas.

El dashboard permite comparar instalaciones entre sí (del mismo o de distinto tipo), bonos frente a cursillos, tipos de cursillo (por tipo de instalación) y tipos de bono, entre otros. También se puede comparar la misma instalación en distintos periodos de tiempo (p. ej., septiembre de 2025 frente a septiembre de 2026).

Cuando se filtra por una instalación concreta, el recuento de bonos se hace por uso, contando los bonos que se han empleado en esa instalación; la comparación de instalaciones de distinto tipo se aplica de idéntica forma.

## US19. Como administrador quiero reclamar un recibo devuelto
El administrador debe poder reclamar un recibo en estado DEVUELTO. La reclamación es una acción independiente sobre el recibo devuelto: este pasa a estado RECLAMADO y se crea un nuevo recibo de tipo INCORRIENTE con la misma fecha de valor, pero con la fecha de emisión del mes que lo genera y un recargo del 5 % sobre su importe. No se pueden reclamar recibos que no estén devueltos ni recibos ya reclamados.

Después, al generar un lote desde la generación de recibos, el administrador puede seleccionar la opción de incluir los recibos reclamados, que añadirá al lote los recibos INCORRIENTE pendientes de emitir.

No hay número máximo de reclamaciones ni motivo que las impida; el recargo se aplicaría en cada una y es acumulativo.

## US20. Como empleado quiero abrir órdenes de reparación
El empleado asignado a la incidencia debe poder abrir una orden de reparación, para la que indicará la fecha y hora de inicio, el tiempo estimado de ejecución y las acciones a realizar. El tiempo estimado se contabiliza en tiempo hábil del club: se calculará la indisponibilidad de la instalación y su fecha y hora estimadas de fin atendiendo al horario de apertura.

Mientras dure la orden de reparación, la instalación quedará bloqueada y se cancelarán las reservas, los alquileres y las sesiones de los cursos que coincidan con dicho periodo. La creación de una orden de reparación bloquea el resto de acciones sobre la incidencia (comentar, cambiar de estado, etc.) hasta que se cierre la orden. El estado de la incidencia no cambia: el listado de incidencias muestra la etiqueta "En reparación" mientras la orden esté abierta, derivada de la propia orden.

La orden de reparación puede: (1) cerrarla el empleado antes de tiempo, con una simple confirmación (no se pide motivo); (2) cerrarse al llegar al tiempo estimado; o (3) extenderse (editarse) el tiempo estimado por el empleado. Al cerrarse la orden, la incidencia recupera sus acciones y la etiqueta "En reparación" desaparece.

## US21. Como socio quiero cancelar reservas
Un socio debe poder cancelar una reserva activa hasta una hora antes de que comience, y se le devuelve el uso del bono si realiza la cancelación al menos 12 horas antes de que empiece. Las reservas en grupo permiten su cancelación con reglas adicionales: si, al cancelar uno de los usuarios, el resto de participantes alcanza el mínimo del deporte, se cancela y se reembolsa de igual manera que la individual. Si no se alcanza el mínimo, la reserva pasa a "solicitud de cancelación" y se cancela si el resto de integrantes piden también la cancelación. Para el reintegro de los bonos, se toma como referencia la hora en la que se pidió cancelar, no la de la cancelación efectiva (cuando canceló el último integrante).

Para evitar abusos, un socio que realice 3 cancelaciones en los últimos siete días naturales queda penalizado: no podrá cancelar durante los 7 días siguientes, contados desde la hora de la cancelación que dispara la penalización. Este bloqueo aplica a cualquier reserva del socio, independientemente del tipo de instalación. Las cancelaciones debidas a mantenimiento y/o cursillos no cuentan para el cómputo de penalizaciones del socio.

## US22. Como empresa externa quiero alquilar instalaciones
Las empresas externas deben poder alquilar las instalaciones durante jornadas completas. La reserva la realizará de forma manual el administrador a nombre del tercero, seleccionado entre dos opciones: (1) elegir un cliente habitual (con alquileres previos), sin volver a introducir sus datos, o (2) hacer una reserva para un cliente nuevo. De cada empresa externa (tercero) se debe guardar el nombre, el correo y el CIF.

Las reservas deben hacerse a partir del día siguiente al actual y no hay límite de reservas. Tienen un coste de 480 €, más una fianza de 500 €, más las indemnizaciones a socios. La fianza se devuelve al tercero con la conformidad del administrador si no hubiese desperfectos; en caso contrario, el administrador introducirá el coste de la reparación, que se descontará de la fianza.

El alquiler de terceros se permite incluso existiendo reservas de socios. Estas reservas se cancelarían con el tratamiento de 12 horas del club, incluyendo una compensación de un uso de bono extra por las molestias causadas. El precio de estos usos de compensación se repercute en el coste de la instalación, a razón de 3,00 € por cada reserva cancelada; p. ej., un día con 25 reservas repercute 75 € y el coste de alquiler para el tercero es de 555 € (480 € + 75 €).

## US23. Como socio quiero poder controlar mis datos
El socio del club debe poder ejercer sus derechos sobre sus datos personales en el apartado "Mi perfil": (1) rechazar el uso de sus datos para fines concretos, como publicidad o fines comerciales; (2) ver qué datos posee el club sobre él, cómo los obtuvo y para qué se usan; (3) solicitar su corrección o actualización; y (4) pedir su eliminación cuando ya no sean necesarios para la finalidad con la que se recogieron.
Los socios deben registrarse en la plataforma aceptando los términos y condiciones, así como el tratamiento de datos.

Ante una solicitud de eliminación de los datos, se borrarán los datos que la aplicación ya no necesita y se conservarán solo los necesarios, como los recibos, durante seis años (plazo del Código de Comercio, el más restrictivo). Pasado ese plazo, se eliminará por completo la información del cliente asociada a los recibos. La protección de datos aplica únicamente a socios; empleados y administradores pueden pedir igualmente sus datos, aunque su derecho de supresión queda fuera de este sprint.

## US24. Como administrador quiero compensar cuando el club cancele una reserva
Cuando el club cancele una reserva por un cursillo, una orden de reparación o el alquiler de la instalación, se debe compensar al socio con un uso de bono extra, además del que gastó.
La compensación se aplica por cada reserva cancelada y, en las reservas en grupo, cada miembro recibe su uso además del uso extra de compensación. Las reservas de cursos no aplican esta compensación.
La cancelación por parte del club no cuenta en el cómputo de las penalizaciones del socio, aunque, si este había solicitado cancelar, sigue contando como intento de cancelación, pero se le devolverían los dos usos independientemente del momento en que lo solicitase.

El socio debe poder ver que su reserva se ha cancelado, el motivo y la compensación recibida, así como el usuario que provoca la cancelación debe informar de las reservas canceladas. A las empresas (terceros) cuyo alquiler se cancele se les devuelve el importe íntegro sin compensación adicional, y ese importe deja de contar como ingreso para el club. Todas las cancelaciones y devoluciones deben quedar registradas a efectos de auditoría.
