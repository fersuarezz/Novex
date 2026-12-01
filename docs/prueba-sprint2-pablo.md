# Prueba sprint 2 (Pablo): recibos y respuesta del banco

Cómo probar por pantalla las historias de **generar recibos**, **exportar lotes** y **cargar la respuesta del banco**.

- Datos: [`src/main/resources/data/data-pablo.sql`](../src/main/resources/data/data-pablo.sql), que se carga encima de `data.sql`.
  Todo lo que contiene se podría haber creado desde las pantallas en su fecha, cumpliendo sus validaciones.
- Ficheros del banco: [`docs/prueba-sprint2-pablo/`](prueba-sprint2-pablo/), separados en `correctos/` y `errores/`.

## 0. Preparación

1. Arranca la aplicación.
2. Ve a **Herramientas de desarrollador → Base de datos → Datos del desarrollador**, elige `pablo` y carga.
3. Con el perfil por defecto, **Laura** (administradora), abre **Recibos**.

> **Fecha:** los recibos se generan con la fecha de hoy y cobran todas las cuotas hasta el mes actual. Lo
> esperado es para **noviembre de 2026**, igual que `data.sql`.
>
> **Orden:** los números de recibo y de lote que se crean dependen del orden. Sigue las secciones en orden
> (1 → 5). Para repetir algo, vuelve a cargar los datos.

### Qué hay al cargar

| Entidad | Socios |
|---|---|
| 2100 | Laura, Sergio (de baja), Hugo Peña, Claudia, Mario, Rosa, Daniel Soto, Alberto y Ana |
| 2085 | Iván y Hugo Menéndez |
| 0049 | Alba, María, Carmen y Lucía Vega |
| 0081 | Lucas |
| 3004 | Paula Iglesias |
| 0182 | Mateo |
| 1465 | Paula Núñez y Daniel Ríos |

| Recibo | Socio | Cuota | Lote | Estado |
|---|---|---|---|---|
| 1 | Laura | Yoga sep | 1 (2100) | Cobrado |
| 2 | Hugo Peña | Spinning sep | 1 (2100) | Devuelto: "Saldo insuficiente" |
| 3 | Alberto | Pilates sep | 1 (2100) | Cobrado |
| 4 | Laura | Yoga oct | — | Generado |
| 5 | Hugo Peña | Spinning oct | — | Generado |
| 6 | Ana | Aquagym oct | — | Generado |
| 7 | Lucas (0081) | Entrenamiento funcional oct | — | Generado |
| 8 | Alba | Natación para adultos oct | 2 (0049) | Emitido |
| 9 | Lucía Vega | Yoga oct | 2 (0049) | Emitido |
| 10 | Iván | Aquagym oct | 3 (2085) | Emitido |
| 11 | Hugo Menéndez | Entrenamiento funcional oct | 3 (2085) | Emitido |
| 12 | Paula Núñez | Escuela de pádel oct | 4 (1465) | Emitido |

El lote 1 ya tiene cargada la respuesta del banco (`respuesta-lote-1.csv`). Los lotes 2, 3 y 4 están en *Pendiente*.

---

## 1. Consultar recibos

| # | Acción | Resultado esperado |
|---|---|---|
| 1.1 | Abrir **Recibos** | Se filtra por el mes actual (noviembre). Aparecen como *No generado* los 15 recibos pendientes de la tabla 2.1. |
| 1.2 | Mes `2026-10`, **Buscar** | Recibos 4 a 12: 4 a 7 *Generado*, 8 a 12 *Emitido* (lotes 2, 3 y 4). |
| 1.3 | Mes `2026-09` | Recibos 1 y 3 *Cobrado* y 2 *Devuelto*, con el motivo "Saldo insuficiente". |
| 1.4 | Mes vacío, cliente **Hugo Peña** | Recibos 2 (*Devuelto*) y 5 (*Generado*) y el de noviembre *No generado*. Septiembre **no** vuelve a salir pendiente. |
| 1.5 | Mes vacío, cliente **Rosa** | Solo el recibo *No generado*, con 5 líneas y 150,00 €. **Ver desglose** muestra las 5 cuotas. |
| 1.6 | Mes vacío, cliente **Daniel Ríos** | "No hay recibos con estos filtros". |
| 1.7 | Mes vacío y "Todos los clientes" | "Elige un mes o un cliente para ver sus recibos". |
| 1.8 | Mes `2026-12` | "No hay recibos con estos filtros": se calculan con la fecha de hoy. |
| 1.9 | Desplegable de clientes | Sale Sergio (de baja), porque se pueden consultar sus recibos antiguos. Con él: "No hay recibos con estos filtros". |
| 1.10 | Cambiar el perfil a **Carlos** (empleado) | No sale *Recibos* en el menú, y abriendo `/receipts` en la barra de direcciones, acceso denegado. Volver a **Laura**. |

## 2. Generar recibos

### 2.1 Botón **Generar recibos**

El diálogo muestra todos los socios **activos**. Los que tienen cuotas pendientes llevan el botón **Generar**; el resto, "Sin cuotas pendientes".

| Socio | Líneas | Importe | Por qué |
|---|---|---|---|
| Laura | Yoga - noviembre 2026 | 30 € | Septiembre y octubre ya están facturados, aunque octubre no se haya exportado. |
| Hugo Peña | Spinning - noviembre 2026 | 30 € | El devuelto de septiembre **no** se vuelve a facturar. |
| Claudia | Yoga - noviembre 2026 | 30 € | Se inscribió el 3 de noviembre. |
| Iván | Aquagym - noviembre 2026 | 30 € | Octubre está en el lote 3. |
| Alba | Natación para adultos - noviembre 2026 | 30 € | |
| Mario | Natación iniciación - noviembre 2026 | 30 € | El curso está lleno (2/2) y él tiene plaza. |
| **Rosa** | Cuota retroactiva: Aquagym - septiembre 2026 · Cuota retroactiva: Aquagym - octubre 2026 · Aquagym - noviembre 2026 · Cuota retroactiva: Yoga - octubre 2026 · Yoga - noviembre 2026 | **150 €** | Nunca se le facturó. Tiene dos cursos y tres cuotas retroactivas. |
| **Alberto** | Cuota retroactiva: Pilates - octubre 2026 | 30 € | Pilates acabó el 31 de octubre, así que no hay cuota de noviembre. |
| Hugo Menéndez | Entrenamiento funcional - noviembre 2026 | 30 € | |
| Lucas | Entrenamiento funcional - noviembre 2026 | 30 € | |
| Paula Iglesias | Natación iniciación - noviembre 2026 | 30 € | |
| Lucía Vega | Yoga - noviembre 2026 | 30 € | |
| **Mateo** | Pádel adultos - noviembre 2026 | 30 € | El curso empieza el 17 de noviembre, pero se cobra el mes entero. |
| Paula Núñez | Escuela de pádel - noviembre 2026 | 30 € | |
| Ana | Aquagym - noviembre 2026 | 30 € | |

**Sin cuotas pendientes** (corner cases):

| Socio | Por qué |
|---|---|
| Daniel Soto | Está en **lista de espera** de Natación iniciación: no se le cobra. |
| Carmen | Se dio de **baja** de Spinning el 20 de octubre sin haberse facturado: no se le cobra nada. |
| María | Su curso (Natación navideña) **empieza en diciembre**. |
| Daniel Ríos | No tiene cursos. |
| Sergio | No sale en el diálogo: está **de baja** en el club. |

### 2.2 Generar (en este orden)

| # | Acción | Resultado esperado |
|---|---|---|
| 2.2.1 | Generar **Rosa** | En su fila sale "Recibo nº 13 generado: 5 líneas, 150,00 €" y la etiqueta *Generado*, en lugar del botón. |
| 2.2.2 | Generar **Alberto** | "Recibo nº 14 generado: 1 línea, 30,00 €". Solo octubre, retroactivo. |
| 2.2.3 | Generar **Mateo** | "Recibo nº 15 generado: 1 línea, 30,00 €". |
| 2.2.4 | Generar **Laura** | "Recibo nº 16 generado: 1 línea, 30,00 €". |
| 2.2.5 | Generar **Hugo Peña** | "Recibo nº 17 generado: 1 línea, 30,00 €". Solo noviembre. |
| 2.2.6 | Recargar la página y abrir otra vez **Generar recibos** | Rosa, Alberto, Mateo, Laura y Hugo Peña salen con "Sin cuotas pendientes". |
| 2.2.7 | Filtrar por mes `2026-11` | Los recibos 13 a 17 salen *Generado*, con la fecha de emisión de hoy y la fecha de valor 01/11/2026. El resto sigue *No generado*. |
| 2.2.8 | **Ver desglose** del 13 | Las 5 líneas de 30 €, con "Cuota retroactiva:" en las de septiembre y octubre. |

## 3. Exportar lote

Botón **Exportar lote**. Los recibos generados aparecen agrupados por entidad:

- **0081:** 7 (Lucas).
- **0182:** 15 (Mateo).
- **2100:** 4, 5, 6, 13, 14, 16 y 17.

Los lotes 1 a 4 no aparecen, porque ya están exportados.

| # | Acción | Resultado esperado |
|---|---|---|
| 3.1 | Abrir el diálogo sin marcar nada | **Exportar lote** está desactivado. |
| 3.2 | Marcar el recibo 4 | Las casillas de 0081 y 0182, y sus "Seleccionar todos", se desactivan: no se pueden mezclar entidades. Contador: "1 seleccionado". |
| 3.3 | Desmarcar el 4 | Todo vuelve a estar activo. |
| 3.4 | "Seleccionar todos los de la entidad 2100" | Se marcan los 7 de 2100: "7 seleccionados". |
| 3.5 | Desmarcar todos menos 4, 5 y 6 y pulsar **Exportar lote** | Se descarga `lote-5.zip` con `lote-5-recibo-4.pdf`, `lote-5-recibo-5.pdf` y `lote-5-recibo-6.pdf`. Aviso: "Lote nº 5 exportado con 3 recibos". |
| 3.6 | Abrir un PDF del ZIP | Orden SEPA con el acreedor (Club Deportivo IPS Oviedo), el deudor, su IBAN, el lote, el recibo y sus líneas. |
| 3.7 | Mirar la lista de recibos y **Lotes exportados** | 4, 5 y 6 pasan a *Emitido*, con "Lote 5" debajo. El lote 5 sale con la entidad 2100 y la respuesta en *Pendiente*. |
| 3.8 | Exportar solo el **7** (Lucas, 0081) | `lote-6.zip` con 1 PDF. Aviso: "Lote nº 6 exportado con 1 recibo". |
| 3.9 | Exportar solo el **15** (Mateo, 0182) | `lote-7.zip` con 1 PDF. Este lote se queda sin respuesta hasta el final. |
| 3.10 | Volver a abrir el diálogo | Solo quedan 13, 14, 16 y 17, todos de 2100. |

## 4. Respuesta del banco: errores

Haz esta sección **antes** de la 5, porque varios casos usan los lotes 2 y 3 sin respuesta. Ninguno de estos ficheros cambia nada: después de cada uno, los lotes y los recibos siguen igual.

Botón **Cargar respuesta del banco**. Elige el fichero de [`errores/`](prueba-sprint2-pablo/errores/) o arrástralo a la zona. Pulsa **Cargar respuesta**. El error sale en rojo dentro del diálogo.

> El selector de ficheros solo enseña `.csv`, `.json` y `.xml`. Para `respuesta.txt` y `respuesta-sin-extension`,
> arrástralos a la zona o elige "Todos los archivos" en el selector.

| # | Fichero | Mensaje esperado |
|---|---|---|
| 4.1 | (ninguno) | El botón **Cargar respuesta** está desactivado. |
| 4.2 | `vacio.csv` (0 bytes) | El fichero de respuesta está vacío |
| 4.3 | `respuesta.txt` | Formato de fichero no admitido; se admiten: csv, json, xml |
| 4.4 | `respuesta-sin-extension` | El mismo |
| 4.5 | `cabecera-mala.csv` | El fichero no tiene el formato esperado (batchId;receiptId;reason) |
| 4.6 | `solo-cabecera.csv` | Falta el campo batchId en el fichero |
| 4.7 | `faltan-columnas.csv` | La línea 2 del fichero debe tener 3 columnas |
| 4.8 | `comillas-sin-cerrar.csv` | La línea 2 del fichero debe tener 3 columnas |
| 4.9 | `varios-lotes.csv` (lotes 2 y 3) | El fichero solo puede responder a un lote |
| 4.10 | `recibo-repetido.csv` (el 8 dos veces) | El recibo nº 8 aparece más de una vez en el fichero |
| 4.11 | `lote-negativo.json` | El campo batchId debe ser un número positivo, no «-2» |
| 4.12 | `recibo-cero.json` | El campo receiptId debe ser un número positivo, no «0» |
| 4.13 | `lote-texto.xml` | El campo batchId debe ser un número positivo, no «dos» |
| 4.14 | `json-roto.json` | El fichero no tiene el formato esperado (…detalle del error de lectura…) |
| 4.15 | `sin-lote.json` | Falta el campo batchId en el fichero |
| 4.16 | `rejected-no-lista.json` | El fichero no tiene el formato esperado ("rejected": [...]) |
| 4.17 | `motivo-largo.json` (256 caracteres) | El motivo de rechazo del recibo nº 8 supera los 255 caracteres |
| 4.18 | `sin-motivo.xml` (motivo en blanco) | Falta el motivo de rechazo del recibo nº 10 |
| 4.19 | `xml-con-doctype.xml` (DOCTYPE con entidad externa) | El fichero no tiene el formato esperado (…DOCTYPE…). No se lee ningún fichero del disco. |
| 4.20 | `lote-inexistente.json` (lote 99) | No existe el lote nº 99 |
| 4.21 | `lote-1-ya-respondido.csv` | Ya se ha registrado la respuesta del banco al lote nº 1 |
| 4.22 | `recibo-de-otro-lote.json` (lote 2 con los recibos 8 y 10) | Los recibos 10 no son del lote nº 2 |

## 5. Respuesta del banco: casos correctos

Ficheros de [`correctos/`](prueba-sprint2-pablo/correctos/). Cárgalos en este orden y, después de cada uno, mira la lista de recibos y **Lotes exportados**.

| # | Fichero | Mensaje esperado | Comprobar |
|---|---|---|---|
| 5.1 | `lote-2-todo-cobrado.csv` (`;`, sin devueltos: una fila con el recibo vacío) | Respuesta al lote nº 2 registrada: 2 recibos cobrados y ninguno devuelto | 8 y 9 *Cobrado*. En el lote 2, la fecha de hoy y el nombre del fichero. |
| 5.2 | `lote-3-un-devuelto.json` | … lote nº 3 registrada: 1 recibo cobrado y 1 devuelto | 10 *Cobrado*. 11 *Devuelto*, "Cuenta cancelada". |
| 5.3 | `lote-4-todo-devuelto.xml` | … lote nº 4 registrada: ningún recibo cobrado y 1 devuelto | 12 *Devuelto*, "Titular fallecido". |
| 5.4 | `lote-5-bom-comas.csv`: UTF-8 con BOM (como lo guarda Excel), cabecera en mayúsculas, separado por `,`, con líneas en blanco y un motivo entre comillas con una coma y comillas dobles | … lote nº 5 registrada: 2 recibos cobrados y 1 devuelto | 4 y 6 *Cobrado*. 5 *Devuelto* con el motivo `Orden revocada, el socio dice "no autorizo"`. |
| 5.5 | `lote-6-mayusculas.JSON`: extensión en mayúsculas, `batchId` entre comillas y `"rejected": null` | … lote nº 6 registrada: 1 recibo cobrado y ninguno devuelto | 7 *Cobrado*. |
| 5.6 | `lote-2-todo-cobrado.csv` otra vez | Ya se ha registrado la respuesta del banco al lote nº 2 | No cambia nada. |
| 5.7 | `errores/recibo-de-otro-lote.json` otra vez | Ahora dice "Ya se ha registrado la respuesta del banco al lote nº 2": esto se comprueba antes que los recibos. | No cambia nada. |

### 5.8 Después de cargar las respuestas

| # | Acción | Resultado esperado |
|---|---|---|
| 5.8.1 | **Lotes exportados**: descargar la respuesta del lote 1 | Se descarga `respuesta-lote-1.csv`, con la fecha 25/09/2026. |
| 5.8.2 | Descargar la respuesta del lote 5 | Se descarga `lote-5-bom-comas.csv`, idéntico al original (con el BOM). |
| 5.8.3 | Mirar el lote 7 | Sigue en *Pendiente*, sin fichero que descargar. |
| 5.8.4 | **Generar recibos** | Hugo Menéndez y Paula Núñez, devueltos en octubre, **no** tienen octubre otra vez pendiente: solo noviembre. |

## 6. Reclamar recibos devueltos (Recibos incorrientes)

Se reclama desde el botón **Recibos incorrientes**, en la cabecera de la lista de recibos. El diálogo lista **todos** los recibos devueltos del sistema, de cualquier entidad, **ya marcados**, con su casilla, su cliente y entidad, el motivo de la devolución y el importe. Arriba, **Marcar todos** y **Reclamar los marcados**. Al cerrar el diálogo, si se ha reclamado algo, se recarga la lista.

Al reclamar un recibo:

- **El devuelto pasa a *Reclamado*.** Su fila queda con la marca *Reclamado* y ya no se puede marcar.
- **Su reemisión queda *No generada*.** Se calcula como el resto de recibos pendientes, no se guarda. Lleva las mismas cuotas, la misma fecha de valor, la fecha de emisión de hoy y una línea "Recargo por devolución" del 5 % (se configura en `invoice.return-surcharge`).
- **La reemisión no se genera en Generar recibos, sino al crear un lote.** En el diálogo **Exportar lote** hay una casilla **Incluir los recibos reclamados (N)**. Al exportar con ella marcada, se genera la reemisión de **todos** los recibos reclamados y va en el lote, sea cual sea su entidad bancaria. Su orden SEPA lleva el nombre y el IBAN de su cliente, la línea del recargo y la fecha de valor original. La entidad del lote es la de los demás recibos marcados o, si solo van reemisiones, la menor de las suyas.
- **La reemisión se destaca como reclamación.** En la lista de recibos, en el lote y en el diálogo de exportar lleva la etiqueta "Reclamación" y debajo "Reemite el nº X". No se cuenta cuántas veces se ha reclamado; no hay máximo.
- **En la lista de recibos no hay botones de reclamar.** Las reemisiones sin generar sí salen en la lista, como *No generado*.

Haz esta sección después de la 5. En ese punto están devueltos el 2 (Hugo Peña), el 5 (Hugo Peña), el 11 (Hugo Menéndez) y el 12 (Paula Núñez).

### 6.1 Reclamar

| # | Acción | Resultado esperado |
|---|---|---|
| 6.1.1 | Lista de recibos, mes vacío y cliente **Hugo Peña** | El 2 y el 5 salen *Devueltos*, sin ningún botón de reclamar: solo el de ver el desglose. |
| 6.1.2 | Botón **Recibos incorrientes** | Se abre un diálogo. Salen el 2, el 5, el 11 y el 12, todos marcados, con su cliente, su entidad, el motivo y el importe. **Marcar todos** está marcado. |
| 6.1.3 | **Exportar lote** | No hay casilla de reclamados: todavía no hay ninguno. Cerrar el diálogo. |
| 6.1.4 | En Recibos incorrientes, desmarcar el 12 y pulsar **Reclamar los marcados** → **Cancelar** | "¿Reclamar los recibos devueltos marcados (3)? Pasarán a reclamados y sus reemisiones, con las mismas cuotas, la misma fecha de valor y un recargo del 5 %, quedarán sin generar hasta que las incluyas en un lote." Al cancelar no cambia nada. |
| 6.1.5 | Repetir y **Confirmar** | En cada fila (2, 5 y 11), la marca *Reclamado*, sin ningún texto más. Las tres casillas se desactivan. El 12 sigue sin reclamar. |
| 6.1.6 | Cerrar el diálogo y mirar la lista (mes vacío, cliente **Hugo Peña**) | El 2 está *Reclamado* y conserva "Saldo insuficiente" y el lote 1. Hay una fila nueva **sin número** y *No generado*: Hugo Peña, emisión hoy, fecha de valor **01/09/2026** (la del 2), 31,50 €, con la etiqueta azul "Reclamación" y debajo "Reemite el nº 2". **Ver desglose**: "Spinning - septiembre 2026" 30,00 € y "Recargo por devolución" 1,50 €. |
| 6.1.7 | **Generar recibos** | Las reemisiones no salen: solo las cuotas de los socios. Reclamar no genera nada. |

### 6.2 Generar la reemisión al exportar un lote

| # | Acción | Resultado esperado |
|---|---|---|
| 6.2.1 | **Exportar lote** | Arriba sale la casilla **Incluir los recibos reclamados (3)** con su ayuda: "Se genera la reemisión de cada recibo reclamado, con su recargo del 5 %, y se envía en este lote, sea cual sea su entidad bancaria…". **Exportar lote** sigue desactivado y el contador, a 0. |
| 6.2.2 | Marcar la casilla | **Exportar lote** se activa, aunque no haya ningún recibo marcado, y el contador pone "3 seleccionados". |
| 6.2.3 | Marcar además un recibo de una entidad y mirar las demás | Las casillas de las otras entidades se desactivan, pero la casilla de reclamados sigue activa: las reemisiones van sea cual sea la entidad. Desmarcar ese recibo. |
| 6.2.4 | **Exportar lote** | Se descarga `lote-8.zip` con tres PDF, uno por cada reemisión, aunque sean de entidades distintas. Aviso: "Lote nº 8 exportado con 3 recibos". |
| 6.2.5 | Abrir los PDF | Cada orden SEPA lleva el nombre y el IBAN de **su** cliente, la fecha de valor 01/09/2026 (la del recibo reclamado), la línea "Recargo por devolución" de 1,50 € y el total de 31,50 €. |
| 6.2.6 | Mirar la lista | Las tres reemisiones tienen número (18, 19 y 20), están *Emitidas* con "Lote 8", llevan la etiqueta "Reclamación" con "Reemite el nº 2 / 5 / 11" y ya no sale ninguna fila *No generado* de reclamación. El lote 8 sale en **Lotes exportados** con la entidad correspondiente y la respuesta en *Pendiente*. |
| 6.2.7 | Abrir de nuevo **Exportar lote** | Ya no sale la casilla de reclamados. |
| 6.2.8 | Cargar `correctos/lote-8-devuelve-18.csv` | "… lote nº 8 registrada: 2 recibos cobrados y 1 devuelto". El 18 pasa a *Devuelto* y sale en **Recibos incorrientes**, marcado y con su etiqueta "Reclamación". |

### 6.3 Reclamar un recibo que ya era una reclamación

| # | Acción | Resultado esperado |
|---|---|---|
| 6.3.1 | **Recibos incorrientes** | Salen el 18 y el 12, marcados. El 18 lleva la etiqueta "Reclamación" y debajo "Reemite el nº 2". Como no hay máximo, se puede reclamar igual. |
| 6.3.2 | Desmarcar el 12 y **Reclamar los marcados** → **Confirmar** | El 18 pasa a *Reclamado*; su reemisión será de 33,08 €, con un recargo de 3,08 €. Al recargo de 1,50 € se suma el 5 % de los 31,50 € devueltos (1,575, que se redondea a 1,58). |
| 6.3.3 | Cerrar, **Exportar lote**, marcar **Incluir los recibos reclamados (1)** y exportar | `lote-9.zip` con el recibo 21 (33,08 €). Tiene la fecha de valor 01/09/2026, la etiqueta "Reclamación" y debajo "Reemite el nº 18". |

### 6.4 Otros casos

Carga otra vez los datos (`pablo`) para empezar con los cuatro devueltos y sin nada generado en noviembre.

| # | Acción | Resultado esperado |
|---|---|---|
| 6.4.1 | Reclamar el **11** (Hugo Menéndez) y el **5** (Hugo Peña) y cerrar | La lista se recarga. |
| 6.4.2 | Lista, mes vacío y cliente **Hugo Menéndez** | Dos filas *No generado* distintas, cada una con su desglose: su cuota de noviembre (Entrenamiento funcional, 30,00 €) y la reclamación del 11 (31,50 €, "Reclamación", "Reemite el nº 11"). En **Generar recibos** solo sale la cuota, con su botón **Generar**. |
| 6.4.3 | **Generar recibos** → **Generar** la cuota de Hugo Menéndez, y **Exportar lote** | La cuota sale como recibo generado en su entidad, y la casilla **Incluir los recibos reclamados (2)** sigue activa. |
| 6.4.4 | Marcar ese recibo y la casilla de reclamados, y exportar | Un solo lote con el recibo de la cuota y las dos reemisiones, aunque las reemisiones sean de otra entidad. La entidad del lote es la del recibo marcado. |
| 6.4.5 | Cambiar a **Carlos** | No puede entrar en Recibos, así que no puede reclamar ni exportar. |
| 6.4.6 | Reclamar todos, sin que quede ninguno devuelto, y cerrar el diálogo | La lista se recarga. Al volver a abrir **Recibos incorrientes** sale "No hay recibos devueltos". |

### 6.5 Marcar todos y solo reemisiones

Carga otra vez los datos (`pablo`) para empezar con los cuatro devueltos y sin nada generado en noviembre.

| # | Acción | Resultado esperado |
|---|---|---|
| 6.5.1 | Botón **Recibos incorrientes** | Los cuatro salen marcados y **Reclamar los marcados** está activo. |
| 6.5.2 | Desmarcar dos | **Reclamar los marcados** sigue activo y **Marcar todos** queda a medias (guion). |
| 6.5.3 | Desmarcar todos con **Marcar todos** | **Reclamar los marcados** se desactiva. |
| 6.5.4 | **Marcar todos** y **Reclamar los marcados** → **Cancelar** | "¿Reclamar los recibos devueltos marcados (4)? …". No se reclama ninguno. |
| 6.5.5 | Repetir y **Confirmar** | Cada fila muestra la marca *Reclamado*. **Marcar todos** y el botón se desactivan porque no queda nada. |
| 6.5.6 | Cerrar, **Exportar lote**, marcar solo **Incluir los recibos reclamados (4)** y exportar | Un lote con las cuatro reemisiones, solo por la casilla, sin marcar ningún recibo. Aviso: "Lote nº … exportado con 4 recibos". La entidad del lote es la menor de las de sus clientes. |

## Comportamientos a comentar

- **Un recibo devuelto no se vuelve a facturar solo.** Sus cuotas cuentan como ya facturadas (casos 1.4, 2.2.5 y 5.8.4). Para volver a cobrarlas, el administrador lo reclama en Recibos incorrientes y después envía su reemisión con la casilla "Incluir los recibos reclamados" al exportar un lote (sección 6).
- **Reclamar no guarda nada nuevo:** la reemisión se calcula, como los recibos no generados, hasta que se genera. Se genera al exportar un lote con la casilla de los reclamados, nunca desde Generar recibos, y entra en el lote sea cual sea su entidad.
- **El recargo se acumula.** Si una reemisión vuelve a devolverse y se reclama, la nueva lleva el recargo anterior más el 5 % del importe devuelto. La reemisión solo se destaca como "Reclamación", sin contar las veces: no hay máximo (casos 6.1.7 y 6.3.3).
- **Una baja de un curso pierde las cuotas sin facturar.** Carmen estuvo inscrita en Spinning de septiembre al 20 de octubre y no se le cobra nada.
- **Un curso que empieza a mitad de mes cobra el mes entero.** Mateo paga noviembre aunque Pádel adultos empiece el 17.
- La **fecha de la respuesta** es el día en que se carga el fichero, no una fecha que venga en él.
