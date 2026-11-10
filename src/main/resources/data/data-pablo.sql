-- =====================================================================
-- Datos de Pablo: generar recibos, exportar lotes y cargar la respuesta del banco (sprint 2).
-- Se cargan encima de data.sql (Herramientas de desarrollador -> Base de datos -> Datos del
-- desarrollador: data-pablo.sql). Las pruebas paso a paso y los ficheros del banco están en
-- docs/prueba-sprint2-pablo.md y docs/prueba-sprint2-pablo/.
--
-- Todo es lo que habrían dejado las pantallas en cada fecha, con sus reglas:
--   * El curso nuevo se crea el 6 nov: empieza después, Tomás tiene turno (L-V 08-16) y no tiene
--     ausencias, no se solapa con sus cursos (Escuela de pádel acaba a las 11 y tenis empieza a las 12),
--     la Piscina de Verano Sur no tiene otro curso a esa hora y no hay reservas que cancelar.
--   * Inscripciones de socios activos en cursos sin terminar, en orden de llegada: plaza mientras quede
--     y no haya nadie esperando; si no, lista de espera. Sergio está de baja y no tiene ninguna.
--   * Recibos generados el 15 sep y el 15 oct: cada uno con todas las cuotas pendientes del socio hasta
--     ese mes, 30 € por cuota, fecha de valor el día 1 y "Cuota retroactiva: " en las de meses anteriores.
--   * Lotes de recibos generados de una misma entidad (dígitos 5 a 8 del IBAN) que pasan a emitidos, y
--     respuesta del banco al lote 1 cargada el 25 sep: devuelve el 2 y cobra el resto.
--
-- Como data.sql, está pensado para el 10-11 de noviembre de 2026: los recibos se generan con la fecha de
-- hoy, así que en diciembre saldrían también las cuotas de diciembre.
--
-- Entidades
--   2100: Laura, Sergio (de baja), Hugo Peña, Claudia, Mario, Rosa, Daniel Soto, Alberto y Ana.
--   2085: Iván y Hugo Menéndez.     0049: Alba, María, Carmen y Lucía Vega.
--   0081: Lucas.  3004: Paula Iglesias.  0182: Mateo.  1465: Paula Núñez y Daniel Ríos.
--
-- Qué hay
--   * Lote 1 (2100, septiembre) con respuesta del banco: recibos 1 (Laura) y 3 (Alberto) cobrados y 2
--     (Hugo Peña) devuelto por "Saldo insuficiente".
--   * Recibos de octubre generados y sin exportar: 4 Laura, 5 Hugo Peña y 6 Ana (2100) y 7 Lucas (0081).
--   * Lotes de octubre emitidos y sin respuesta: 2 (0049: recibos 8 Alba y 9 Lucía Vega), 3 (2085:
--     recibos 10 Iván y 11 Hugo Menéndez) y 4 (1465: recibo 12 Paula Núñez).
--   * Recibos pendientes de generar (noviembre):
--       - Laura, Hugo Peña, Ana, Lucas, Alba, Lucía Vega, Iván, Hugo Menéndez y Paula Núñez: noviembre.
--       - Rosa: 5 cuotas, 150 € (Aquagym sep, oct y nov; Yoga oct y nov): 3 son retroactivas.
--       - Alberto: solo "Cuota retroactiva: Pilates - octubre 2026" (el curso acabó el 31 de octubre).
--       - Claudia (Yoga), Paula Iglesias y Mario (Natación iniciación, llena 2/2): noviembre.
--       - Mateo: Pádel adultos de noviembre, aunque el curso empieza el 17.
--   * Sin nada que generar: Daniel Soto (lista de espera de Natación iniciación), Carmen (se dio de baja
--     de Spinning sin llegar a facturarse), María (curso de diciembre) y Daniel Ríos (sin cursos).
--   * El recibo devuelto de Hugo Peña no se vuelve a cobrar: septiembre no sale como pendiente.
--
-- Ids seguidos a los de data.sql (no tiene recibos ni inscripciones), en orden de creación.
-- =====================================================================

START TRANSACTION;

-- ---------------------------------------------------------------------
-- Curso que empieza en diciembre (creado el 6 nov)
-- ---------------------------------------------------------------------
INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES
(15,'Natación navideña','COURSE','2026-12-14','2026-12-23','11:00:00',60,124,10,3,36);

-- ---------------------------------------------------------------------
-- Inscripciones
-- ---------------------------------------------------------------------
INSERT INTO `event_subscription` (`id`, `status`, `created_at`, `cancelled_at`, `event_id`, `client_id`) VALUES
(1,'ACTIVE','2026-09-01 10:00:00',NULL,2,1),      -- Laura, Yoga
(2,'ACTIVE','2026-09-01 10:30:00',NULL,3,3),      -- Hugo Peña, Spinning
(3,'ACTIVE','2026-09-02 09:00:00',NULL,9,8),      -- Rosa, Aquagym (nunca facturada)
(4,'ACTIVE','2026-09-03 12:00:00',NULL,1,10),     -- Alberto, Pilates (acabó el 31 oct)
(5,'CANCELLED','2026-09-10 18:00:00','2026-10-20 09:00:00',3,13), -- Carmen, Spinning
(6,'ACTIVE','2026-10-01 09:00:00',NULL,9,33),     -- Ana, Aquagym
(7,'ACTIVE','2026-10-01 09:30:00',NULL,6,6),      -- Alba, Natación para adultos
(8,'ACTIVE','2026-10-01 10:00:00',NULL,9,5),      -- Iván, Aquagym
(9,'ACTIVE','2026-10-01 10:30:00',NULL,7,18),     -- Paula Núñez, Escuela de pádel
(10,'ACTIVE','2026-10-02 17:00:00',NULL,10,14),   -- Lucas, Entrenamiento funcional
(11,'ACTIVE','2026-10-05 12:00:00',NULL,2,16),    -- Lucía Vega, Yoga
(12,'ACTIVE','2026-10-06 19:00:00',NULL,10,12),   -- Hugo Menéndez, Entrenamiento funcional
(13,'ACTIVE','2026-10-15 11:00:00',NULL,2,8),     -- Rosa, Yoga (nunca facturada)
(14,'ACTIVE','2026-11-02 10:00:00',NULL,4,15),    -- Paula Iglesias, Natación iniciación (1/2)
(15,'ACTIVE','2026-11-02 10:05:00',NULL,4,7),     -- Mario, Natación iniciación (2/2, llena)
(16,'ACTIVE','2026-11-03 16:00:00',NULL,2,4),     -- Claudia, Yoga
(17,'WAITLIST','2026-11-04 09:00:00',NULL,4,9),   -- Daniel Soto, Natación iniciación (lista de espera)
(18,'ACTIVE','2026-11-05 13:00:00',NULL,13,17),   -- Mateo, Pádel adultos (empieza el 17)
(19,'ACTIVE','2026-11-06 12:00:00',NULL,15,11);   -- María, Natación navideña (diciembre)

-- ---------------------------------------------------------------------
-- Lotes exportados
-- ---------------------------------------------------------------------
INSERT INTO `receipt_batch` (`id`, `created_at`, `bank_code`) VALUES
(1,'2026-09-16 09:00:00','2100'),
(2,'2026-10-16 09:00:00','0049'),
(3,'2026-10-16 09:05:00','2085'),
(4,'2026-10-16 09:10:00','1465');

-- ---------------------------------------------------------------------
-- Recibos
-- ---------------------------------------------------------------------
INSERT INTO `receipt` (`id`, `created_at`, `client_id`, `receipt_batch_id`, `status`, `return_reason`) VALUES
(1,'2026-09-15 10:00:00',1,1,'COLLECTED',NULL),
(2,'2026-09-15 10:01:00',3,1,'RETURNED','Saldo insuficiente'),
(3,'2026-09-15 10:02:00',10,1,'COLLECTED',NULL),
(4,'2026-10-15 10:00:00',1,NULL,'GENERATED',NULL),
(5,'2026-10-15 10:01:00',3,NULL,'GENERATED',NULL),
(6,'2026-10-15 10:02:00',33,NULL,'GENERATED',NULL),
(7,'2026-10-15 10:03:00',14,NULL,'GENERATED',NULL),
(8,'2026-10-15 10:04:00',6,2,'ISSUED',NULL),
(9,'2026-10-15 10:05:00',16,2,'ISSUED',NULL),
(10,'2026-10-15 10:06:00',5,3,'ISSUED',NULL),
(11,'2026-10-15 10:07:00',12,3,'ISSUED',NULL),
(12,'2026-10-15 10:08:00',18,4,'ISSUED',NULL);

-- ---------------------------------------------------------------------
-- Respuesta del banco al lote 1
-- ---------------------------------------------------------------------
INSERT INTO `intake` (`id`, `date`, `bank`, `receipt_batch_id`, `file_name`, `file_content`) VALUES
(1,'2026-09-25','2100',1,'respuesta-lote-1.csv','batchId;receiptId;reason\n1;2;Saldo insuficiente\n');

-- ---------------------------------------------------------------------
-- Facturas (una por cuota)
-- ---------------------------------------------------------------------
INSERT INTO `invoice` (`id`, `issue_date`, `value_date`, `period`, `concept`, `amount`, `activeDays`, `client_id`, `event_id`, `receipt_id`, `rejected_intake_id`) VALUES
(1,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,1,2,1,NULL),
(2,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,3,3,2,1),
(3,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,10,1,3,NULL),
(4,'2026-10-15','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,1,2,4,NULL),
(5,'2026-10-15','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,3,3,5,NULL),
(6,'2026-10-15','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,33,9,6,NULL),
(7,'2026-10-15','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,14,10,7,NULL),
(8,'2026-10-15','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,6,6,8,NULL),
(9,'2026-10-15','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,16,2,9,NULL),
(10,'2026-10-15','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,5,9,10,NULL),
(11,'2026-10-15','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,12,10,11,NULL),
(12,'2026-10-15','2026-10-01','2026-10-01','Escuela de pádel - octubre 2026',30.00,80,18,7,12,NULL);

COMMIT;
