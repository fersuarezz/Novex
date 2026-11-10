-- =====================================================================
-- Datos de Diego: historias de usuario del dashboard del club, crear cursos e inscribirse (#31) y
-- aviso al sobrescribir la jornada (#24). Se cargan encima de data.sql (Herramientas de desarrollador
-- -> Base de datos -> Datos del desarrollador: data-diego.sql).
--
-- Generado con un script que simula las reglas de la aplicación (plazas y lista de espera, facturación
-- mensual, precios y descuentos de los bonos y límites de las reservas), así
-- que todo es lo que habrían dejado sus pantallas. Si se toca a mano, hay que mantener esas reglas.
--
-- Qué hay
--   * Cursos: 93 inscripciones de septiembre a hoy. Llenos: Natación iniciación (2/2 y 2 en espera:
--     Iván 1.º y Laura 2.º), Escuela de pádel (4/4) e Iniciación al tenis (4/4 y Paula Núñez en espera).
--     Pádel adultos (empieza el 17) tiene 3/4: el siguiente entra y el otro va a la lista de espera.
--     Bajas que subieron a alguien de la lista: Daniel Ríos en tenis (5 oct, entra Hugo Menéndez) y
--     Carmen en Escuela de pádel (28 oct, entra Mateo).
--   * Cuotas (30 €/mes): generadas el 15 sep, el 1 oct y el 2 nov, con un lote por entidad. Septiembre
--     y octubre cobradas salvo un recibo devuelto cada mes (Hugo Menéndez y Daniel Ríos). De noviembre
--     solo se han exportado y cobrado las entidades 2100 y 0049; el resto está GENERATED sin lote. Las
--     altas posteriores al 2 nov están sin facturar (salen en los recibos pendientes de generar).
--   * Bonos: 9 compras de Lucía Vega, Mateo, Paula Núñez y Daniel Ríos (socios que data.sql no usa en
--     sus demos; Mario y Daniel Soto siguen sin bonos) y 58 usos ya disfrutados del 9 sep al 10 nov.
--   * Incidencias: 19 más que las 22 de data.sql (la 1000 a la 1018), para que en la gráfica haya días
--     con incidencias sin resolver y resueltas a la vez: el 2, 13, 22 y 30 de octubre y el 4, 6, 7, 9 y
--     10 de noviembre. 3 siguen sin resolver (la 1011, 1014 y 1016, de Mantenimiento Sur); el resto se
--     cerraron en horas o al día siguiente. Las abre alguien del equipo que estaba de turno, las asigna la
--     regla de la aplicación (menos abiertas, de turno en las 24 h siguientes y sin permiso) y las cierra
--     el asignado durante su turno; a las de data.sql les siguen tocando los mismos empleados.
--     Cambian las demos del listado de incidencias de data.sql (número de páginas, filtros...).
--
-- Como data.sql, está pensado para el miércoles 11 de noviembre de 2026 y nada pasa después del
-- martes 10 a las 18:00. No hay reservas nuevas a partir del día 11, para no cambiar la demo del mapa.
-- Ids desde 1000.
-- =====================================================================

START TRANSACTION;

-- ---------------------------------------------------------------------
-- Inscripciones a cursos
-- ---------------------------------------------------------------------
INSERT INTO `event_subscription` (`id`, `status`, `created_at`, `cancelled_at`, `event_id`, `client_id`) VALUES
(1000,'ACTIVE','2026-09-01 08:30:00',NULL,3,3), -- Spinning
(1001,'ACTIVE','2026-09-01 08:45:00',NULL,10,3), -- Entrenamiento funcional
(1002,'ACTIVE','2026-09-01 08:50:00',NULL,6,5), -- Natación para adultos
(1003,'ACTIVE','2026-09-01 08:55:00',NULL,9,5), -- Aquagym
(1004,'ACTIVE','2026-09-01 09:10:00',NULL,2,1), -- Yoga
(1005,'ACTIVE','2026-09-01 09:15:00',NULL,9,1), -- Aquagym
(1006,'ACTIVE','2026-09-01 10:05:00',NULL,1,6), -- Pilates
(1007,'ACTIVE','2026-09-01 10:10:00',NULL,2,6), -- Yoga
(1008,'ACTIVE','2026-09-01 11:20:00',NULL,1,8), -- Pilates
(1009,'ACTIVE','2026-09-01 11:25:00',NULL,2,8), -- Yoga
(1010,'ACTIVE','2026-09-01 11:30:00',NULL,6,8), -- Natación para adultos
(1011,'ACTIVE','2026-09-01 11:35:00',NULL,9,8), -- Aquagym
(1012,'ACTIVE','2026-09-01 12:00:00',NULL,3,10), -- Spinning
(1013,'ACTIVE','2026-09-01 12:05:00',NULL,6,10), -- Natación para adultos
(1014,'ACTIVE','2026-09-01 12:10:00',NULL,8,10), -- Iniciación al tenis
(1015,'ACTIVE','2026-09-01 12:15:00',NULL,10,10), -- Entrenamiento funcional
(1016,'ACTIVE','2026-09-01 13:20:00',NULL,8,14), -- Iniciación al tenis
(1017,'ACTIVE','2026-09-01 18:00:00',NULL,7,11), -- Escuela de pádel
(1018,'CANCELLED','2026-09-02 09:15:00','2026-10-05 10:00:00',8,19), -- Iniciación al tenis
(1019,'CANCELLED','2026-09-02 09:40:00','2026-10-02 18:00:00',1,13), -- Pilates
(1020,'ACTIVE','2026-09-02 09:45:00',NULL,2,13), -- Yoga
(1021,'ACTIVE','2026-09-02 09:50:00',NULL,6,13), -- Natación para adultos
(1022,'CANCELLED','2026-09-02 10:00:00','2026-10-28 12:00:00',7,13), -- Escuela de pádel
(1023,'ACTIVE','2026-09-02 17:00:00',NULL,5,4), -- Natación infantil
(1024,'ACTIVE','2026-09-02 17:05:00',NULL,5,7), -- Natación infantil
(1025,'ACTIVE','2026-09-02 17:10:00',NULL,11,4), -- Baloncesto infantil
(1026,'ACTIVE','2026-09-02 17:15:00',NULL,11,7), -- Baloncesto infantil
(1027,'ACTIVE','2026-09-02 17:45:00',NULL,2,11), -- Yoga
(1028,'ACTIVE','2026-09-02 20:10:00',NULL,8,15), -- Iniciación al tenis
(1029,'ACTIVE','2026-09-02 21:00:00',NULL,3,12), -- Spinning
(1030,'ACTIVE','2026-09-02 21:05:00',NULL,6,12), -- Natación para adultos
(1031,'ACTIVE','2026-09-02 21:10:00',NULL,10,12), -- Entrenamiento funcional
(1032,'ACTIVE','2026-09-03 08:35:00',NULL,4,3), -- Natación iniciación
(1033,'ACTIVE','2026-09-03 13:10:00',NULL,3,14), -- Spinning
(1034,'CANCELLED','2026-09-03 13:15:00','2026-10-15 09:00:00',6,14), -- Natación para adultos
(1035,'ACTIVE','2026-09-03 13:20:00',NULL,10,14), -- Entrenamiento funcional
(1036,'ACTIVE','2026-09-03 18:40:00',NULL,3,17), -- Spinning
(1037,'ACTIVE','2026-09-03 18:45:00',NULL,6,17), -- Natación para adultos
(1038,'ACTIVE','2026-09-03 18:50:00',NULL,10,17), -- Entrenamiento funcional
(1039,'ACTIVE','2026-09-03 19:15:00',NULL,1,16), -- Pilates
(1040,'ACTIVE','2026-09-03 19:20:00',NULL,2,16), -- Yoga
(1041,'ACTIVE','2026-09-03 19:25:00',NULL,6,16), -- Natación para adultos
(1042,'ACTIVE','2026-09-03 20:00:00',NULL,2,15), -- Yoga
(1043,'ACTIVE','2026-09-03 20:05:00',NULL,7,15), -- Escuela de pádel
(1044,'ACTIVE','2026-09-04 08:40:00',NULL,7,3), -- Escuela de pádel
(1045,'ACTIVE','2026-09-04 10:00:00',NULL,4,6), -- Natación iniciación
(1046,'ACTIVE','2026-09-04 12:00:00',NULL,1,18), -- Pilates
(1047,'ACTIVE','2026-09-04 12:05:00',NULL,2,18), -- Yoga
(1048,'ACTIVE','2026-09-05 10:30:00',NULL,1,33), -- Pilates
(1049,'ACTIVE','2026-09-05 11:00:00',NULL,11,9), -- Baloncesto infantil
(1050,'ACTIVE','2026-09-07 09:00:00',NULL,3,19), -- Spinning
(1051,'ACTIVE','2026-09-07 09:05:00',NULL,6,19), -- Natación para adultos
(1052,'ACTIVE','2026-09-07 09:10:00',NULL,10,19), -- Entrenamiento funcional
(1053,'ACTIVE','2026-09-07 14:30:00',NULL,10,1), -- Entrenamiento funcional
(1054,'ACTIVE','2026-09-07 16:30:00',NULL,5,9), -- Natación infantil
(1055,'ACTIVE','2026-09-08 15:00:00',NULL,2,33), -- Yoga
(1056,'ACTIVE','2026-09-08 15:05:00',NULL,6,33), -- Natación para adultos
(1057,'ACTIVE','2026-09-08 15:10:00',NULL,9,33), -- Aquagym
(1058,'ACTIVE','2026-09-09 10:20:00',NULL,9,6), -- Aquagym
(1059,'ACTIVE','2026-09-10 09:55:00',NULL,9,13), -- Aquagym
(1060,'ACTIVE','2026-09-10 17:50:00',NULL,3,11), -- Spinning
(1061,'ACTIVE','2026-09-10 17:55:00',NULL,10,11), -- Entrenamiento funcional
(1062,'ACTIVE','2026-09-15 20:15:00',NULL,3,15), -- Spinning
(1063,'ACTIVE','2026-09-15 20:20:00',NULL,10,15), -- Entrenamiento funcional
(1064,'ACTIVE','2026-09-20 11:00:00',NULL,8,12), -- Iniciación al tenis · entró de la lista de espera el 05/10
(1065,'ACTIVE','2026-09-21 12:15:00',NULL,10,18), -- Entrenamiento funcional
(1066,'ACTIVE','2026-10-08 19:00:00',NULL,7,17), -- Escuela de pádel · entró de la lista de espera el 28/10
(1067,'ACTIVE','2026-10-13 19:35:00',NULL,10,16), -- Entrenamiento funcional
(1068,'ACTIVE','2026-10-14 12:10:00',NULL,9,18), -- Aquagym
(1069,'ACTIVE','2026-10-19 15:15:00',NULL,10,33), -- Entrenamiento funcional
(1070,'WAITLIST','2026-10-20 11:00:00',NULL,4,5), -- Natación iniciación
(1071,'WAITLIST','2026-11-02 09:30:00',NULL,4,1), -- Natación iniciación
(1072,'ACTIVE','2026-11-02 18:10:00',NULL,9,11), -- Aquagym
(1073,'ACTIVE','2026-11-03 10:00:00',NULL,10,13), -- Entrenamiento funcional
(1074,'ACTIVE','2026-11-03 19:30:00',NULL,3,16), -- Spinning
(1075,'WAITLIST','2026-11-04 12:30:00',NULL,8,18), -- Iniciación al tenis
(1076,'ACTIVE','2026-11-04 18:20:00',NULL,13,11), -- Pádel adultos
(1077,'ACTIVE','2026-11-04 18:30:00',NULL,2,17), -- Yoga
(1078,'ACTIVE','2026-11-05 08:15:00',NULL,6,18), -- Natación para adultos
(1079,'ACTIVE','2026-11-05 13:30:00',NULL,13,14), -- Pádel adultos
(1080,'ACTIVE','2026-11-06 10:00:00',NULL,2,19), -- Yoga
(1081,'ACTIVE','2026-11-06 20:30:00',NULL,13,15), -- Pádel adultos
(1082,'ACTIVE','2026-11-09 09:00:00',NULL,14,1), -- Clase abierta de yoga
(1083,'ACTIVE','2026-11-09 10:25:00',NULL,10,6), -- Entrenamiento funcional
(1084,'ACTIVE','2026-11-09 10:30:00',NULL,14,6), -- Clase abierta de yoga
(1085,'ACTIVE','2026-11-09 18:30:00',NULL,12,8), -- Natación terapéutica
(1086,'ACTIVE','2026-11-09 19:00:00',NULL,12,5), -- Natación terapéutica
(1087,'ACTIVE','2026-11-09 19:40:00',NULL,9,16), -- Aquagym
(1088,'ACTIVE','2026-11-09 19:45:00',NULL,14,16), -- Clase abierta de yoga
(1089,'ACTIVE','2026-11-10 08:30:00',NULL,14,18), -- Clase abierta de yoga
(1090,'ACTIVE','2026-11-10 10:00:00',NULL,12,13), -- Natación terapéutica
(1091,'ACTIVE','2026-11-10 15:20:00',NULL,14,33), -- Clase abierta de yoga
(1092,'ACTIVE','2026-11-10 17:30:00',NULL,14,11); -- Clase abierta de yoga

-- ---------------------------------------------------------------------
-- Cuotas de cursos: lotes, recibos y facturas
-- ---------------------------------------------------------------------
INSERT INTO `receipt_batch` (`id`, `created_at`, `bank_code`) VALUES
(1000,'2026-09-16 09:00:00','0049'),
(1001,'2026-09-16 09:00:00','0081'),
(1002,'2026-09-16 09:00:00','0182'),
(1003,'2026-09-16 09:00:00','1465'),
(1004,'2026-09-16 09:00:00','2085'),
(1005,'2026-09-16 09:00:00','2100'),
(1006,'2026-09-16 09:00:00','3004'),
(1007,'2026-10-02 09:00:00','0049'),
(1008,'2026-10-02 09:00:00','0081'),
(1009,'2026-10-02 09:00:00','0182'),
(1010,'2026-10-02 09:00:00','1465'),
(1011,'2026-10-02 09:00:00','2085'),
(1012,'2026-10-02 09:00:00','2100'),
(1013,'2026-10-02 09:00:00','3004'),
(1014,'2026-11-03 09:00:00','0049'),
(1015,'2026-11-03 09:00:00','2100');

INSERT INTO `receipt` (`id`, `created_at`, `client_id`, `receipt_batch_id`, `status`, `return_reason`) VALUES
(1000,'2026-09-15 10:00:00',1,1005,'COLLECTED',NULL),
(1001,'2026-09-15 10:00:00',3,1005,'COLLECTED',NULL),
(1002,'2026-09-15 10:00:00',4,1005,'COLLECTED',NULL),
(1003,'2026-09-15 10:00:00',5,1004,'COLLECTED',NULL),
(1004,'2026-09-15 10:00:00',6,1000,'COLLECTED',NULL),
(1005,'2026-09-15 10:00:00',7,1005,'COLLECTED',NULL),
(1006,'2026-09-15 10:00:00',8,1005,'COLLECTED',NULL),
(1007,'2026-09-15 10:00:00',9,1005,'COLLECTED',NULL),
(1008,'2026-09-15 10:00:00',10,1005,'COLLECTED',NULL),
(1009,'2026-09-15 10:00:00',11,1000,'COLLECTED',NULL),
(1010,'2026-09-15 10:00:00',12,1004,'RETURNED','Saldo insuficiente'),
(1011,'2026-09-15 10:00:00',13,1000,'COLLECTED',NULL),
(1012,'2026-09-15 10:00:00',14,1001,'COLLECTED',NULL),
(1013,'2026-09-15 10:00:00',15,1006,'COLLECTED',NULL),
(1014,'2026-09-15 10:00:00',16,1000,'COLLECTED',NULL),
(1015,'2026-09-15 10:00:00',17,1002,'COLLECTED',NULL),
(1016,'2026-09-15 10:00:00',18,1003,'COLLECTED',NULL),
(1017,'2026-09-15 10:00:00',19,1003,'COLLECTED',NULL),
(1018,'2026-09-15 10:00:00',33,1005,'COLLECTED',NULL),
(1019,'2026-10-01 09:30:00',1,1012,'COLLECTED',NULL),
(1020,'2026-10-01 09:30:00',3,1012,'COLLECTED',NULL),
(1021,'2026-10-01 09:30:00',4,1012,'COLLECTED',NULL),
(1022,'2026-10-01 09:30:00',5,1011,'COLLECTED',NULL),
(1023,'2026-10-01 09:30:00',6,1007,'COLLECTED',NULL),
(1024,'2026-10-01 09:30:00',7,1012,'COLLECTED',NULL),
(1025,'2026-10-01 09:30:00',8,1012,'COLLECTED',NULL),
(1026,'2026-10-01 09:30:00',9,1012,'COLLECTED',NULL),
(1027,'2026-10-01 09:30:00',10,1012,'COLLECTED',NULL),
(1028,'2026-10-01 09:30:00',11,1007,'COLLECTED',NULL),
(1029,'2026-10-01 09:30:00',12,1011,'COLLECTED',NULL),
(1030,'2026-10-01 09:30:00',13,1007,'COLLECTED',NULL),
(1031,'2026-10-01 09:30:00',14,1008,'COLLECTED',NULL),
(1032,'2026-10-01 09:30:00',15,1013,'COLLECTED',NULL),
(1033,'2026-10-01 09:30:00',16,1007,'COLLECTED',NULL),
(1034,'2026-10-01 09:30:00',17,1009,'COLLECTED',NULL),
(1035,'2026-10-01 09:30:00',18,1010,'COLLECTED',NULL),
(1036,'2026-10-01 09:30:00',19,1010,'RETURNED','Orden de domiciliación revocada por el titular'),
(1037,'2026-10-01 09:30:00',33,1012,'COLLECTED',NULL),
(1038,'2026-11-02 09:30:00',1,1015,'COLLECTED',NULL),
(1039,'2026-11-02 09:30:00',3,1015,'COLLECTED',NULL),
(1040,'2026-11-02 09:30:00',4,1015,'COLLECTED',NULL),
(1041,'2026-11-02 09:30:00',5,NULL,'GENERATED',NULL),
(1042,'2026-11-02 09:30:00',6,1014,'COLLECTED',NULL),
(1043,'2026-11-02 09:30:00',7,1015,'COLLECTED',NULL),
(1044,'2026-11-02 09:30:00',8,1015,'COLLECTED',NULL),
(1045,'2026-11-02 09:30:00',9,1015,'COLLECTED',NULL),
(1046,'2026-11-02 09:30:00',10,1015,'COLLECTED',NULL),
(1047,'2026-11-02 09:30:00',11,1014,'COLLECTED',NULL),
(1048,'2026-11-02 09:30:00',12,NULL,'GENERATED',NULL),
(1049,'2026-11-02 09:30:00',13,1014,'COLLECTED',NULL),
(1050,'2026-11-02 09:30:00',14,NULL,'GENERATED',NULL),
(1051,'2026-11-02 09:30:00',15,NULL,'GENERATED',NULL),
(1052,'2026-11-02 09:30:00',16,1014,'COLLECTED',NULL),
(1053,'2026-11-02 09:30:00',17,NULL,'GENERATED',NULL),
(1054,'2026-11-02 09:30:00',18,NULL,'GENERATED',NULL),
(1055,'2026-11-02 09:30:00',19,NULL,'GENERATED',NULL),
(1056,'2026-11-02 09:30:00',33,1015,'COLLECTED',NULL);

INSERT INTO `invoice` (`id`, `issue_date`, `value_date`, `period`, `concept`, `amount`, `activeDays`, `client_id`, `event_id`, `receipt_id`, `rejected_intake_id`) VALUES
(1000,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,1,2,1000,NULL),
(1001,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,1,9,1000,NULL),
(1002,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,1,10,1000,NULL),
(1003,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,3,3,1001,NULL),
(1004,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,3,10,1001,NULL),
(1005,'2026-09-15','2026-09-01','2026-09-01','Natación iniciación - septiembre 2026',30.00,84,3,4,1001,NULL),
(1006,'2026-09-15','2026-09-01','2026-09-01','Escuela de pádel - septiembre 2026',30.00,80,3,7,1001,NULL),
(1007,'2026-09-15','2026-09-01','2026-09-01','Natación infantil - septiembre 2026',30.00,84,4,5,1002,NULL),
(1008,'2026-09-15','2026-09-01','2026-09-01','Baloncesto infantil - septiembre 2026',30.00,2,4,11,1002,NULL),
(1009,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,5,6,1003,NULL),
(1010,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,5,9,1003,NULL),
(1011,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,6,1,1004,NULL),
(1012,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,6,2,1004,NULL),
(1013,'2026-09-15','2026-09-01','2026-09-01','Natación iniciación - septiembre 2026',30.00,84,6,4,1004,NULL),
(1014,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,6,9,1004,NULL),
(1015,'2026-09-15','2026-09-01','2026-09-01','Natación infantil - septiembre 2026',30.00,84,7,5,1005,NULL),
(1016,'2026-09-15','2026-09-01','2026-09-01','Baloncesto infantil - septiembre 2026',30.00,2,7,11,1005,NULL),
(1017,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,8,1,1006,NULL),
(1018,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,8,2,1006,NULL),
(1019,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,8,6,1006,NULL),
(1020,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,8,9,1006,NULL),
(1021,'2026-09-15','2026-09-01','2026-09-01','Baloncesto infantil - septiembre 2026',30.00,2,9,11,1007,NULL),
(1022,'2026-09-15','2026-09-01','2026-09-01','Natación infantil - septiembre 2026',30.00,84,9,5,1007,NULL),
(1023,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,10,3,1008,NULL),
(1024,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,10,6,1008,NULL),
(1025,'2026-09-15','2026-09-01','2026-09-01','Iniciación al tenis - septiembre 2026',30.00,40,10,8,1008,NULL),
(1026,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,10,10,1008,NULL),
(1027,'2026-09-15','2026-09-01','2026-09-01','Escuela de pádel - septiembre 2026',30.00,80,11,7,1009,NULL),
(1028,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,11,2,1009,NULL),
(1029,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,11,3,1009,NULL),
(1030,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,11,10,1009,NULL),
(1031,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,12,3,1010,NULL),
(1032,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,12,6,1010,NULL),
(1033,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,12,10,1010,NULL),
(1034,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,13,1,1011,NULL),
(1035,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,13,2,1011,NULL),
(1036,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,13,6,1011,NULL),
(1037,'2026-09-15','2026-09-01','2026-09-01','Escuela de pádel - septiembre 2026',30.00,80,13,7,1011,NULL),
(1038,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,13,9,1011,NULL),
(1039,'2026-09-15','2026-09-01','2026-09-01','Iniciación al tenis - septiembre 2026',30.00,40,14,8,1012,NULL),
(1040,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,14,3,1012,NULL),
(1041,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,14,6,1012,NULL),
(1042,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,14,10,1012,NULL),
(1043,'2026-09-15','2026-09-01','2026-09-01','Iniciación al tenis - septiembre 2026',30.00,40,15,8,1013,NULL),
(1044,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,15,2,1013,NULL),
(1045,'2026-09-15','2026-09-01','2026-09-01','Escuela de pádel - septiembre 2026',30.00,80,15,7,1013,NULL),
(1046,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,16,1,1014,NULL),
(1047,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,16,2,1014,NULL),
(1048,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,16,6,1014,NULL),
(1049,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,17,3,1015,NULL),
(1050,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,17,6,1015,NULL),
(1051,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,17,10,1015,NULL),
(1052,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,18,1,1016,NULL),
(1053,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,18,2,1016,NULL),
(1054,'2026-09-15','2026-09-01','2026-09-01','Iniciación al tenis - septiembre 2026',30.00,40,19,8,1017,NULL),
(1055,'2026-09-15','2026-09-01','2026-09-01','Spinning - septiembre 2026',30.00,40,19,3,1017,NULL),
(1056,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,19,6,1017,NULL),
(1057,'2026-09-15','2026-09-01','2026-09-01','Entrenamiento funcional - septiembre 2026',30.00,124,19,10,1017,NULL),
(1058,'2026-09-15','2026-09-01','2026-09-01','Pilates - septiembre 2026',30.00,2,33,1,1018,NULL),
(1059,'2026-09-15','2026-09-01','2026-09-01','Yoga - septiembre 2026',30.00,20,33,2,1018,NULL),
(1060,'2026-09-15','2026-09-01','2026-09-01','Natación para adultos - septiembre 2026',30.00,124,33,6,1018,NULL),
(1061,'2026-09-15','2026-09-01','2026-09-01','Aquagym - septiembre 2026',30.00,16,33,9,1018,NULL),
(1062,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,1,2,1019,NULL),
(1063,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,1,9,1019,NULL),
(1064,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,1,10,1019,NULL),
(1065,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,3,3,1020,NULL),
(1066,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,3,10,1020,NULL),
(1067,'2026-10-01','2026-10-01','2026-10-01','Natación iniciación - octubre 2026',30.00,84,3,4,1020,NULL),
(1068,'2026-10-01','2026-10-01','2026-10-01','Escuela de pádel - octubre 2026',30.00,80,3,7,1020,NULL),
(1069,'2026-10-01','2026-10-01','2026-10-01','Natación infantil - octubre 2026',30.00,84,4,5,1021,NULL),
(1070,'2026-10-01','2026-10-01','2026-10-01','Baloncesto infantil - octubre 2026',30.00,2,4,11,1021,NULL),
(1071,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,5,6,1022,NULL),
(1072,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,5,9,1022,NULL),
(1073,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,6,1,1023,NULL),
(1074,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,6,2,1023,NULL),
(1075,'2026-10-01','2026-10-01','2026-10-01','Natación iniciación - octubre 2026',30.00,84,6,4,1023,NULL),
(1076,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,6,9,1023,NULL),
(1077,'2026-10-01','2026-10-01','2026-10-01','Natación infantil - octubre 2026',30.00,84,7,5,1024,NULL),
(1078,'2026-10-01','2026-10-01','2026-10-01','Baloncesto infantil - octubre 2026',30.00,2,7,11,1024,NULL),
(1079,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,8,1,1025,NULL),
(1080,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,8,2,1025,NULL),
(1081,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,8,6,1025,NULL),
(1082,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,8,9,1025,NULL),
(1083,'2026-10-01','2026-10-01','2026-10-01','Baloncesto infantil - octubre 2026',30.00,2,9,11,1026,NULL),
(1084,'2026-10-01','2026-10-01','2026-10-01','Natación infantil - octubre 2026',30.00,84,9,5,1026,NULL),
(1085,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,10,3,1027,NULL),
(1086,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,10,6,1027,NULL),
(1087,'2026-10-01','2026-10-01','2026-10-01','Iniciación al tenis - octubre 2026',30.00,40,10,8,1027,NULL),
(1088,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,10,10,1027,NULL),
(1089,'2026-10-01','2026-10-01','2026-10-01','Escuela de pádel - octubre 2026',30.00,80,11,7,1028,NULL),
(1090,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,11,2,1028,NULL),
(1091,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,11,3,1028,NULL),
(1092,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,11,10,1028,NULL),
(1093,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,12,3,1029,NULL),
(1094,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,12,6,1029,NULL),
(1095,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,12,10,1029,NULL),
(1096,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,13,1,1030,NULL),
(1097,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,13,2,1030,NULL),
(1098,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,13,6,1030,NULL),
(1099,'2026-10-01','2026-10-01','2026-10-01','Escuela de pádel - octubre 2026',30.00,80,13,7,1030,NULL),
(1100,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,13,9,1030,NULL),
(1101,'2026-10-01','2026-10-01','2026-10-01','Iniciación al tenis - octubre 2026',30.00,40,14,8,1031,NULL),
(1102,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,14,3,1031,NULL),
(1103,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,14,6,1031,NULL),
(1104,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,14,10,1031,NULL),
(1105,'2026-10-01','2026-10-01','2026-10-01','Iniciación al tenis - octubre 2026',30.00,40,15,8,1032,NULL),
(1106,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,15,2,1032,NULL),
(1107,'2026-10-01','2026-10-01','2026-10-01','Escuela de pádel - octubre 2026',30.00,80,15,7,1032,NULL),
(1108,'2026-10-01','2026-10-01','2026-09-01','Cuota retroactiva: Spinning - septiembre 2026',30.00,40,15,3,1032,NULL),
(1109,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,15,3,1032,NULL),
(1110,'2026-10-01','2026-10-01','2026-09-01','Cuota retroactiva: Entrenamiento funcional - septiembre 2026',30.00,124,15,10,1032,NULL),
(1111,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,15,10,1032,NULL),
(1112,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,16,1,1033,NULL),
(1113,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,16,2,1033,NULL),
(1114,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,16,6,1033,NULL),
(1115,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,17,3,1034,NULL),
(1116,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,17,6,1034,NULL),
(1117,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,17,10,1034,NULL),
(1118,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,18,1,1035,NULL),
(1119,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,18,2,1035,NULL),
(1120,'2026-10-01','2026-10-01','2026-09-01','Cuota retroactiva: Entrenamiento funcional - septiembre 2026',30.00,124,18,10,1035,NULL),
(1121,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,18,10,1035,NULL),
(1122,'2026-10-01','2026-10-01','2026-10-01','Iniciación al tenis - octubre 2026',30.00,40,19,8,1036,NULL),
(1123,'2026-10-01','2026-10-01','2026-10-01','Spinning - octubre 2026',30.00,40,19,3,1036,NULL),
(1124,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,19,6,1036,NULL),
(1125,'2026-10-01','2026-10-01','2026-10-01','Entrenamiento funcional - octubre 2026',30.00,124,19,10,1036,NULL),
(1126,'2026-10-01','2026-10-01','2026-10-01','Pilates - octubre 2026',30.00,2,33,1,1037,NULL),
(1127,'2026-10-01','2026-10-01','2026-10-01','Yoga - octubre 2026',30.00,20,33,2,1037,NULL),
(1128,'2026-10-01','2026-10-01','2026-10-01','Natación para adultos - octubre 2026',30.00,124,33,6,1037,NULL),
(1129,'2026-10-01','2026-10-01','2026-10-01','Aquagym - octubre 2026',30.00,16,33,9,1037,NULL),
(1130,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,1,2,1038,NULL),
(1131,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,1,9,1038,NULL),
(1132,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,1,10,1038,NULL),
(1133,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,3,3,1039,NULL),
(1134,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,3,10,1039,NULL),
(1135,'2026-11-02','2026-11-01','2026-11-01','Natación iniciación - noviembre 2026',30.00,84,3,4,1039,NULL),
(1136,'2026-11-02','2026-11-01','2026-11-01','Escuela de pádel - noviembre 2026',30.00,80,3,7,1039,NULL),
(1137,'2026-11-02','2026-11-01','2026-11-01','Natación infantil - noviembre 2026',30.00,84,4,5,1040,NULL),
(1138,'2026-11-02','2026-11-01','2026-11-01','Baloncesto infantil - noviembre 2026',30.00,2,4,11,1040,NULL),
(1139,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,5,6,1041,NULL),
(1140,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,5,9,1041,NULL),
(1141,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,6,2,1042,NULL),
(1142,'2026-11-02','2026-11-01','2026-11-01','Natación iniciación - noviembre 2026',30.00,84,6,4,1042,NULL),
(1143,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,6,9,1042,NULL),
(1144,'2026-11-02','2026-11-01','2026-11-01','Natación infantil - noviembre 2026',30.00,84,7,5,1043,NULL),
(1145,'2026-11-02','2026-11-01','2026-11-01','Baloncesto infantil - noviembre 2026',30.00,2,7,11,1043,NULL),
(1146,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,8,2,1044,NULL),
(1147,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,8,6,1044,NULL),
(1148,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,8,9,1044,NULL),
(1149,'2026-11-02','2026-11-01','2026-11-01','Baloncesto infantil - noviembre 2026',30.00,2,9,11,1045,NULL),
(1150,'2026-11-02','2026-11-01','2026-11-01','Natación infantil - noviembre 2026',30.00,84,9,5,1045,NULL),
(1151,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,10,3,1046,NULL),
(1152,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,10,6,1046,NULL),
(1153,'2026-11-02','2026-11-01','2026-11-01','Iniciación al tenis - noviembre 2026',30.00,40,10,8,1046,NULL),
(1154,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,10,10,1046,NULL),
(1155,'2026-11-02','2026-11-01','2026-11-01','Escuela de pádel - noviembre 2026',30.00,80,11,7,1047,NULL),
(1156,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,11,2,1047,NULL),
(1157,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,11,3,1047,NULL),
(1158,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,11,10,1047,NULL),
(1159,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,12,3,1048,NULL),
(1160,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,12,6,1048,NULL),
(1161,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,12,10,1048,NULL),
(1162,'2026-11-02','2026-11-01','2026-09-01','Cuota retroactiva: Iniciación al tenis - septiembre 2026',30.00,40,12,8,1048,NULL),
(1163,'2026-11-02','2026-11-01','2026-10-01','Cuota retroactiva: Iniciación al tenis - octubre 2026',30.00,40,12,8,1048,NULL),
(1164,'2026-11-02','2026-11-01','2026-11-01','Iniciación al tenis - noviembre 2026',30.00,40,12,8,1048,NULL),
(1165,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,13,2,1049,NULL),
(1166,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,13,6,1049,NULL),
(1167,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,13,9,1049,NULL),
(1168,'2026-11-02','2026-11-01','2026-11-01','Iniciación al tenis - noviembre 2026',30.00,40,14,8,1050,NULL),
(1169,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,14,3,1050,NULL),
(1170,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,14,10,1050,NULL),
(1171,'2026-11-02','2026-11-01','2026-11-01','Iniciación al tenis - noviembre 2026',30.00,40,15,8,1051,NULL),
(1172,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,15,2,1051,NULL),
(1173,'2026-11-02','2026-11-01','2026-11-01','Escuela de pádel - noviembre 2026',30.00,80,15,7,1051,NULL),
(1174,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,15,3,1051,NULL),
(1175,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,15,10,1051,NULL),
(1176,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,16,2,1052,NULL),
(1177,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,16,6,1052,NULL),
(1178,'2026-11-02','2026-11-01','2026-10-01','Cuota retroactiva: Entrenamiento funcional - octubre 2026',30.00,124,16,10,1052,NULL),
(1179,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,16,10,1052,NULL),
(1180,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,17,3,1053,NULL),
(1181,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,17,6,1053,NULL),
(1182,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,17,10,1053,NULL),
(1183,'2026-11-02','2026-11-01','2026-10-01','Cuota retroactiva: Escuela de pádel - octubre 2026',30.00,80,17,7,1053,NULL),
(1184,'2026-11-02','2026-11-01','2026-11-01','Escuela de pádel - noviembre 2026',30.00,80,17,7,1053,NULL),
(1185,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,18,2,1054,NULL),
(1186,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,18,10,1054,NULL),
(1187,'2026-11-02','2026-11-01','2026-10-01','Cuota retroactiva: Aquagym - octubre 2026',30.00,16,18,9,1054,NULL),
(1188,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,18,9,1054,NULL),
(1189,'2026-11-02','2026-11-01','2026-11-01','Spinning - noviembre 2026',30.00,40,19,3,1055,NULL),
(1190,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,19,6,1055,NULL),
(1191,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,19,10,1055,NULL),
(1192,'2026-11-02','2026-11-01','2026-11-01','Yoga - noviembre 2026',30.00,20,33,2,1056,NULL),
(1193,'2026-11-02','2026-11-01','2026-11-01','Natación para adultos - noviembre 2026',30.00,124,33,6,1056,NULL),
(1194,'2026-11-02','2026-11-01','2026-11-01','Aquagym - noviembre 2026',30.00,16,33,9,1056,NULL),
(1195,'2026-11-02','2026-11-01','2026-10-01','Cuota retroactiva: Entrenamiento funcional - octubre 2026',30.00,124,33,10,1056,NULL),
(1196,'2026-11-02','2026-11-01','2026-11-01','Entrenamiento funcional - noviembre 2026',30.00,124,33,10,1056,NULL);

-- ---------------------------------------------------------------------
-- Compras de bonos y reservas ya disfrutadas
-- ---------------------------------------------------------------------
INSERT INTO `payment` (`id`, `amount`, `created_at`) VALUES
(1000,18.00,'2026-09-07 18:30:00'),
(1001,22.40,'2026-09-14 19:00:00'),
(1002,10.00,'2026-09-21 10:00:00'),
(1003,16.00,'2026-09-28 17:00:00'),
(1006,32.00,'2026-10-13 19:30:00'),
(1007,22.50,'2026-10-19 09:30:00'),
(1008,18.00,'2026-10-26 20:00:00'),
(1009,39.20,'2026-11-02 18:00:00'),
(1010,10.00,'2026-11-05 12:00:00');

INSERT INTO `pass` (`id`, `remaining_uses`, `price`, `bought_at`, `facility_type`, `client_id`, `payment_id`) VALUES
(1000,0,18.00,'2026-09-07 18:30:00','POOL',16,1000),
(1001,1,18.00,'2026-09-14 19:00:00','GYM',17,1001),
(1002,2,10.00,'2026-09-14 19:00:00','COURT',17,1001),
(1003,2,10.00,'2026-09-21 10:00:00','TENNIS',18,1002),
(1004,1,10.00,'2026-09-28 17:00:00','TENNIS',19,1003),
(1005,1,10.00,'2026-09-28 17:00:00','COURT',19,1003),
(1009,13,32.00,'2026-10-13 19:30:00','GYM',16,1006),
(1010,2,10.00,'2026-10-19 09:30:00','POOL',18,1007),
(1011,1,10.00,'2026-10-19 09:30:00','GYM',18,1007),
(1012,3,10.00,'2026-10-19 09:30:00','COURT',18,1007),
(1013,8,18.00,'2026-10-26 20:00:00','TENNIS',17,1008),
(1014,6,18.00,'2026-11-02 18:00:00','GYM',19,1009),
(1015,8,18.00,'2026-11-02 18:00:00','POOL',19,1009),
(1016,5,10.00,'2026-11-02 18:00:00','COURT',19,1009),
(1017,5,10.00,'2026-11-02 18:00:00','TENNIS',19,1009),
(1018,4,10.00,'2026-11-05 12:00:00','COURT',16,1010);

INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`, `status`, `cancelled_at`, `cancel_event_id`) VALUES
(1000,'2026-09-09 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1001,'2026-09-16 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1002,'2026-09-23 10:00:00',1,1000,2,16,'ACTIVE',NULL,NULL),
(1003,'2026-09-30 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1004,'2026-10-07 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1005,'2026-10-14 10:00:00',1,1000,2,16,'ACTIVE',NULL,NULL),
(1006,'2026-10-21 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1007,'2026-10-28 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1008,'2026-11-04 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1009,'2026-11-10 10:00:00',1,1000,1,16,'ACTIVE',NULL,NULL),
(1010,'2026-10-15 19:00:00',2,1009,5,16,'ACTIVE',NULL,NULL),
(1011,'2026-10-20 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1012,'2026-10-22 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1013,'2026-10-27 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1014,'2026-10-29 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1015,'2026-11-03 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1016,'2026-11-05 19:00:00',1,1009,5,16,'ACTIVE',NULL,NULL),
(1017,'2026-09-15 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1018,'2026-09-17 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1019,'2026-09-22 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1020,'2026-09-24 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1021,'2026-10-06 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1022,'2026-10-08 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1023,'2026-10-20 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1024,'2026-10-22 18:00:00',1,1001,5,17,'ACTIVE',NULL,NULL),
(1025,'2026-11-03 18:00:00',2,1001,5,17,'ACTIVE',NULL,NULL),
(1026,'2026-10-21 09:00:00',1,1010,3,18,'ACTIVE',NULL,NULL),
(1027,'2026-10-28 09:00:00',1,1010,3,18,'ACTIVE',NULL,NULL),
(1028,'2026-11-04 09:00:00',1,1010,3,18,'ACTIVE',NULL,NULL),
(1029,'2026-10-24 11:00:00',1,1011,5,18,'ACTIVE',NULL,NULL),
(1030,'2026-10-31 11:00:00',1,1011,5,18,'ACTIVE',NULL,NULL),
(1031,'2026-11-07 11:00:00',1,1011,5,18,'ACTIVE',NULL,NULL),
(1032,'2026-11-10 11:00:00',1,1011,5,18,'ACTIVE',NULL,NULL),
(1033,'2026-11-03 08:00:00',1,1014,5,19,'ACTIVE',NULL,NULL),
(1034,'2026-11-05 08:00:00',1,1014,5,19,'ACTIVE',NULL,NULL),
(1035,'2026-11-07 10:00:00',2,1014,5,19,'ACTIVE',NULL,NULL),
(1036,'2026-11-09 08:00:00',1,1014,5,19,'ACTIVE',NULL,NULL),
(1037,'2026-11-04 20:00:00',1,1015,1,19,'ACTIVE',NULL,NULL),
(1038,'2026-11-06 20:00:00',1,1015,2,19,'ACTIVE',NULL,NULL),
(1043,'2026-10-01 19:00:00',1,1002,9,17,'ACTIVE',NULL,NULL),
(1044,'2026-10-01 19:00:00',1,1005,9,17,'ACTIVE',NULL,NULL),
(1045,'2026-10-15 20:00:00',2,1005,6,19,'ACTIVE',NULL,NULL),
(1046,'2026-10-15 20:00:00',2,1002,6,19,'ACTIVE',NULL,NULL),
(1047,'2026-10-24 10:00:00',1,1012,15,18,'ACTIVE',NULL,NULL),
(1048,'2026-10-24 10:00:00',1,1002,15,18,'ACTIVE',NULL,NULL),
(1049,'2026-10-24 10:00:00',1,1005,15,18,'ACTIVE',NULL,NULL),
(1050,'2026-11-06 19:00:00',1,1018,9,16,'ACTIVE',NULL,NULL),
(1051,'2026-11-06 19:00:00',1,1012,9,16,'ACTIVE',NULL,NULL),
(1052,'2026-11-06 19:00:00',1,1005,9,16,'ACTIVE',NULL,NULL),
(1053,'2026-09-30 18:00:00',1,1003,11,18,'ACTIVE',NULL,NULL),
(1054,'2026-09-30 18:00:00',1,1004,11,18,'ACTIVE',NULL,NULL),
(1055,'2026-10-10 12:00:00',2,1004,10,19,'ACTIVE',NULL,NULL),
(1056,'2026-10-10 12:00:00',2,1003,10,19,'ACTIVE',NULL,NULL),
(1057,'2026-10-28 17:00:00',1,1013,11,17,'ACTIVE',NULL,NULL),
(1058,'2026-10-28 17:00:00',1,1003,11,17,'ACTIVE',NULL,NULL),
(1059,'2026-10-28 17:00:00',1,1004,11,17,'ACTIVE',NULL,NULL),
(1060,'2026-11-04 18:00:00',1,1013,10,17,'ACTIVE',NULL,NULL),
(1061,'2026-11-04 18:00:00',1,1004,10,17,'ACTIVE',NULL,NULL);

-- ---------------------------------------------------------------------
-- Incidencias (las asigna la regla de la aplicación y las cierra el asignado en su turno)
-- ---------------------------------------------------------------------
INSERT INTO `ticket` (`id`, `type`, `status`, `opened_on`, `closed_at`, `facility_id`, `assignee_id`) VALUES
(1000,'INCIDENT','CLOSED','2026-10-02','2026-10-02 13:30:00',8,26),
(1001,'INCIDENT','CLOSED','2026-10-13','2026-10-13 12:30:00',5,21),
(1002,'MAINTENANCE','CLOSED','2026-10-22','2026-10-23 09:00:00',11,26),
(1003,'INCIDENT','CLOSED','2026-10-30','2026-10-30 13:00:00',7,31),
(1004,'INCIDENT','CLOSED','2026-11-02','2026-11-03 09:00:00',5,22),
(1005,'INCIDENT','CLOSED','2026-11-03','2026-11-03 11:30:00',1,22),
(1006,'INCIDENT','CLOSED','2026-11-04','2026-11-04 12:30:00',7,31),
(1007,'INCIDENT','CLOSED','2026-11-04','2026-11-05 09:00:00',9,22),
(1008,'INCIDENT','CLOSED','2026-11-05','2026-11-05 15:00:00',3,27),
(1009,'INCIDENT','CLOSED','2026-11-06','2026-11-06 15:00:00',8,28),
(1010,'INCIDENT','CLOSED','2026-11-07','2026-11-07 15:00:00',11,28),
(1011,'MAINTENANCE','ASSIGNED','2026-11-07',NULL,11,26),
(1012,'INCIDENT','CLOSED','2026-11-09','2026-11-09 15:00:00',5,23),
(1013,'INCIDENT','CLOSED','2026-11-09','2026-11-09 19:00:00',4,29),
(1014,'MAINTENANCE','ASSIGNED','2026-11-09',NULL,13,28),
(1015,'INCIDENT','CLOSED','2026-11-10','2026-11-10 15:00:00',1,23),
(1016,'INCIDENT','ASSIGNED','2026-11-10',NULL,10,29),
(1017,'INCIDENT','CLOSED','2026-11-10','2026-11-10 13:30:00',9,20),
(1018,'MAINTENANCE','CLOSED','2026-11-10','2026-11-10 15:30:00',2,20);

INSERT INTO `ticket_event` (`id`, `type`, `from_status`, `to_status`, `comment`, `created_at`, `ticket_id`, `actor_id`, `previous_assignee_id`, `new_assignee_id`, `pool_measurement_id`) VALUES
(1000,'CREATED',NULL,'OPEN','Falta la red de una de las porterías.','2026-10-02 11:30:00',1000,25,NULL,NULL,NULL),
(1001,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-02 11:30:00',1000,NULL,NULL,26,NULL),
(1002,'COMMENTED','ASSIGNED','ASSIGNED','Red puesta.','2026-10-02 13:30:00',1000,26,NULL,NULL,NULL),
(1003,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-02 13:30:00',1000,26,NULL,NULL,NULL),
(1004,'CREATED',NULL,'OPEN','La cinta de correr 2 se para a los pocos minutos.','2026-10-13 09:30:00',1001,20,NULL,NULL,NULL),
(1005,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-13 09:30:00',1001,NULL,NULL,21,NULL),
(1006,'COMMENTED','ASSIGNED','ASSIGNED','Cambiada la llave de seguridad; ya funciona.','2026-10-13 12:30:00',1001,21,NULL,NULL,NULL),
(1007,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-13 12:30:00',1001,21,NULL,NULL,NULL),
(1008,'CREATED',NULL,'OPEN','Hay que repintar la línea de fondo, casi no se ve.','2026-10-22 16:00:00',1002,27,NULL,NULL,NULL),
(1009,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-22 16:00:00',1002,NULL,NULL,26,NULL),
(1010,'COMMENTED','ASSIGNED','ASSIGNED','Línea repintada.','2026-10-23 09:00:00',1002,26,NULL,NULL,NULL),
(1011,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-23 09:00:00',1002,26,NULL,NULL,NULL),
(1012,'CREATED',NULL,'OPEN','El torno de la entrada no lee algunas tarjetas.','2026-10-30 10:00:00',1003,30,NULL,NULL,NULL),
(1013,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-30 10:00:00',1003,NULL,NULL,31,NULL),
(1014,'COMMENTED','ASSIGNED','ASSIGNED','Limpiado el lector y actualizado el firmware.','2026-10-30 13:00:00',1003,31,NULL,NULL,NULL),
(1015,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-30 13:00:00',1003,31,NULL,NULL,NULL),
(1016,'CREATED',NULL,'OPEN','Una de las bicicletas de spinning tiene el pedal suelto.','2026-11-02 09:15:00',1004,21,NULL,NULL,NULL),
(1017,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-02 09:15:00',1004,NULL,NULL,22,NULL),
(1018,'COMMENTED','ASSIGNED','ASSIGNED','Pedal apretado.','2026-11-03 09:00:00',1004,22,NULL,NULL,NULL),
(1019,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-03 09:00:00',1004,22,NULL,NULL,NULL),
(1020,'CREATED',NULL,'OPEN','Se ha soltado una corchera de la calle 4.','2026-11-03 10:00:00',1005,22,NULL,NULL,NULL),
(1021,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-03 10:00:00',1005,NULL,NULL,22,NULL),
(1022,'COMMENTED','ASSIGNED','ASSIGNED','Corchera enganchada de nuevo.','2026-11-03 11:30:00',1005,22,NULL,NULL,NULL),
(1023,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-03 11:30:00',1005,22,NULL,NULL,NULL),
(1024,'CREATED',NULL,'OPEN','La impresora de tarjetas saca las fotos movidas.','2026-11-04 09:30:00',1006,31,NULL,NULL,NULL),
(1025,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-04 09:30:00',1006,NULL,NULL,31,NULL),
(1026,'COMMENTED','ASSIGNED','ASSIGNED','Limpiado el cabezal.','2026-11-04 12:30:00',1006,31,NULL,NULL,NULL),
(1027,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-04 12:30:00',1006,31,NULL,NULL,NULL),
(1028,'CREATED',NULL,'OPEN','No se enciende uno de los focos del fondo.','2026-11-04 17:00:00',1007,23,NULL,NULL,NULL),
(1029,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-04 17:00:00',1007,NULL,NULL,22,NULL),
(1030,'COMMENTED','ASSIGNED','ASSIGNED','Cambiada la lámpara.','2026-11-05 09:00:00',1007,22,NULL,NULL,NULL),
(1031,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-05 09:00:00',1007,22,NULL,NULL,NULL),
(1032,'CREATED',NULL,'OPEN','La escalera de la zona infantil tiene un peldaño flojo.','2026-11-05 11:00:00',1008,26,NULL,NULL,NULL),
(1033,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-05 11:00:00',1008,NULL,NULL,27,NULL),
(1034,'COMMENTED','ASSIGNED','ASSIGNED','Peldaño atornillado.','2026-11-05 15:00:00',1008,27,NULL,NULL,NULL),
(1035,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-05 15:00:00',1008,27,NULL,NULL,NULL),
(1036,'CREATED',NULL,'OPEN','Falta un banderín de córner.','2026-11-06 12:30:00',1009,25,NULL,NULL,NULL),
(1037,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-06 12:30:00',1009,NULL,NULL,28,NULL),
(1038,'COMMENTED','ASSIGNED','ASSIGNED','Puesto uno nuevo.','2026-11-06 15:00:00',1009,28,NULL,NULL,NULL),
(1039,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-06 15:00:00',1009,28,NULL,NULL,NULL),
(1040,'CREATED',NULL,'OPEN','El banco de los jugadores tiene una tabla rota.','2026-11-07 10:30:00',1010,26,NULL,NULL,NULL),
(1041,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-07 10:30:00',1010,NULL,NULL,28,NULL),
(1042,'CREATED',NULL,'OPEN','La red tiene un agujero cerca del poste derecho.','2026-11-07 12:00:00',1011,26,NULL,NULL,NULL),
(1043,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-07 12:00:00',1011,NULL,NULL,26,NULL),
(1044,'COMMENTED','ASSIGNED','ASSIGNED','Tabla cambiada.','2026-11-07 15:00:00',1010,28,NULL,NULL,NULL),
(1045,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-07 15:00:00',1010,28,NULL,NULL,NULL),
(1046,'CREATED',NULL,'OPEN','Hay una mancuerna de 10 kg con el disco suelto.','2026-11-09 09:30:00',1012,20,NULL,NULL,NULL),
(1047,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-09 09:30:00',1012,NULL,NULL,23,NULL),
(1048,'CREATED',NULL,'OPEN','El marcador electrónico no enciende.','2026-11-09 12:30:00',1013,25,NULL,NULL,NULL),
(1049,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-09 12:30:00',1013,NULL,NULL,29,NULL),
(1050,'COMMENTED','ASSIGNED','ASSIGNED','Mancuerna retirada y cambiada por otra.','2026-11-09 15:00:00',1012,23,NULL,NULL,NULL),
(1051,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-09 15:00:00',1012,23,NULL,NULL,NULL),
(1052,'CREATED',NULL,'OPEN','Una de las porterías se mueve al chutar: faltan los anclajes.','2026-11-09 16:00:00',1014,27,NULL,NULL,NULL),
(1053,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-09 16:00:00',1014,NULL,NULL,28,NULL),
(1054,'COMMENTED','ASSIGNED','ASSIGNED','Era el fusible; cambiado.','2026-11-09 19:00:00',1013,29,NULL,NULL,NULL),
(1055,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-09 19:00:00',1013,29,NULL,NULL,NULL),
(1056,'CREATED',NULL,'OPEN','El banco del vestuario femenino está suelto de la pared.','2026-11-10 08:30:00',1015,22,NULL,NULL,NULL),
(1057,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-10 08:30:00',1015,NULL,NULL,23,NULL),
(1058,'CREATED',NULL,'OPEN','Uno de los postes de la red se mueve.','2026-11-10 10:15:00',1016,25,NULL,NULL,NULL),
(1059,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-10 10:15:00',1016,NULL,NULL,29,NULL),
(1060,'CREATED',NULL,'OPEN','La moqueta está levantada en una esquina.','2026-11-10 12:00:00',1017,20,NULL,NULL,NULL),
(1061,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-10 12:00:00',1017,NULL,NULL,20,NULL),
(1062,'COMMENTED','ASSIGNED','ASSIGNED','Moqueta pegada.','2026-11-10 13:30:00',1017,20,NULL,NULL,NULL),
(1063,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-10 13:30:00',1017,20,NULL,NULL,NULL),
(1064,'CREATED',NULL,'OPEN','La rejilla del desagüe de la calle 1 está suelta.','2026-11-10 14:30:00',1018,24,NULL,NULL,NULL),
(1065,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-10 14:30:00',1018,NULL,NULL,20,NULL),
(1066,'COMMENTED','ASSIGNED','ASSIGNED','Banco anclado otra vez.','2026-11-10 15:00:00',1015,23,NULL,NULL,NULL),
(1067,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-10 15:00:00',1015,23,NULL,NULL,NULL),
(1068,'COMMENTED','ASSIGNED','ASSIGNED','Rejilla atornillada.','2026-11-10 15:30:00',1018,20,NULL,NULL,NULL),
(1069,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-10 15:30:00',1018,20,NULL,NULL,NULL);

COMMIT;
