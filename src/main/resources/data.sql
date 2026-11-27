-- =====================================================================
-- Datos de prueba de la base de datos ips
--
-- Pensados para probar el miércoles 11 de noviembre de 2026 entre las 13:00 y las 15:00 las historias de
-- usuario del mapa de instalaciones, las reservas, los bonos, la disponibilidad de los empleados, las
-- ausencias y las incidencias.
-- Las fechas son fijas (no relativas a CURDATE()): otro día, lo que dependa de "hoy" no saldrá igual.
--
-- Se han generado con la propia aplicación, llamando a sus endpoints con el reloj puesto en cada fecha
-- (1 de septiembre, 1 y 9 de noviembre, el 11 a las 08:30 y, para las incidencias y las mediciones, la
-- hora de cada una), así que cumplen todas sus validaciones.
-- Solo se metieron por SQL los datos que ninguna pantalla permite crear: las administradoras, los socios
-- (IBAN y familia), que Ana también sea socia y las coordenadas de las instalaciones en el mapa.
--
-- Usuarios (DNI)
--   Laura 12345678Z: administradora y socia. Es el perfil por defecto.
--   Beatriz 23232323T: solo administradora (no es socia ni empleada).
--   Auditores externos: Elisa 45454545J y Rubén 46464646T (solo ven Auditoría).
--   Socios: Hugo 91919191T, Claudia 92929292G, Iván 93939393M, Alba 94949494F, Rosa 96969696V,
--           Sergio 77777777B (de baja), y los del mapa: Alberto 70707070R, María 80808080M,
--           Hugo Menéndez 90909090N, Carmen 12121212C, Lucas 13131313D, Paula Iglesias 14141414E.
--   Empleados: Carlos 11111111H (solo empleado), Ana 88888888Y (empleada y socia).
--   Entrenadores (sin equipo): Álvaro (L-V 16-20), Marina (M-S 14-22), Tomás (L-V 08-16).
--
-- Mapa, el miércoles entre las 13:00 y las 15:00 (con Laura)
--   * Curso: Piscina Municipal Centro (Aquagym, 13-14) y Gimnasio Municipal (Entrenamiento funcional, 14-15).
--   * Reservada por ti: Pista de Tenis 1 a las 13 (Laura con Alberto). A las 14 ya no.
--   * Tu reserva más tarde: Piscina de Verano Sur a las 18 (Laura).
--   * Reservada por otro socio: Pista de Pádel 3 y Campo de Fútbol Sala (13-15), Pista de Tenis 2 y
--     Pista de Baloncesto (14-15). Laura, como administradora, ve los nombres.
--   * Abierta: el resto. Recepción del Club no se reserva. Cerrada: fuera de 08:00-22:00 o en domingo.
--   * Cursillos de hoy: "Clase abierta de yoga" (Pabellón, 17:00) es "Solo hoy"; Pilates ya terminó y
--     Pádel adultos empieza el 17 de noviembre: no salen.
--
-- Reservas
--   * Bonos con usos: Alba piscina (5), Ana piscina (5), Iván gimnasio (5), Claudia pista (5),
--     Laura gimnasio y pista (5); Hugo piscina (5 y 10), pista (5) y gimnasio (3: reservó el jueves 12 y
--     el viernes 13 a las 10:00). Hugo gastó otro de piscina del 1 al 4 de septiembre (sus reservas pasadas). Hugo no tiene bono de fútbol ni de pabellón; Alba no tiene de gimnasio; Iván no
--     tiene de pista.
--   * Rosa reservó la Piscina de Verano Sur el jueves 12 a las 10:00 y la "Natación terapéutica" se la
--     canceló al crearse: en sus reservas sale cancelada por el curso y el uso se le devolvió.
--   * Límite: como mucho 2 horas del mismo tipo de instalación en cualquier periodo de 24 horas.
--     Los socios del mapa tienen ya 1 o 2 horas hoy de los tipos que reservaron.
--
-- Bonos
--   * "Bonos" solo sale a los socios: Beatriz (administradora no socia) y Carlos (empleado) no lo ven.
--   * Hugo tiene 5, del más reciente al más antiguo: piscina 5 y 10 (9 nov), pista 5, gimnasio 4 y
--     piscina 0 ("Agotado") (1 sep). "Piscina" muestra los 3 de piscina; "Todas", los 5.
--   * Sin bonos ("No tienes bonos"): Mario y Daniel Soto.
--   * Descuentos: Hugo adulto sin familia, Claudia menor sin familia, Iván mayor de 65, Alba adulta con
--     familia y Mario menor con familia. El día 11 cumplen años Rosa (65: aún no tiene descuento por edad)
--     y Daniel Soto (18: ya no lo tiene). Los dos pagos de 22,50 y 22,40 son packs de 3 y de 2 bonos.
--
-- Disponibilidad de los empleados (a las 13:00)
--   * Mantenimiento Norte (piscinas Centro y Norte, gimnasio y pistas de pádel): Carlos y Marta
--     disponibles; Raúl de vacaciones (9-13 nov); Javier y Lucía entran a las 14.
--   * Mantenimiento Sur (piscina Sur, pabellón, fútbol y tenis): Pablo y Elena disponibles; Diego y
--     Sofía entran a las 14; Irene a las 18.
--   * Recepción: Nuria y Óscar disponibles; Teresa y Ana entran a las 14.
--   * Pista Polideportiva y Pista de Baloncesto no tienen equipo.
--
-- Ausencias (Recepción: Nuria L-V y Óscar M-S de 08 a 16; Teresa M-S y Ana L-V de 14 a 22)
--   * Nuria ha gastado 16 de sus 22 días de vacaciones y tiene pendiente del 17 al 20 de noviembre.
--     Aprobarla deniega sola la de Óscar del 18 al 19, que se queda sin cobertura.
--   * Óscar tiene pendiente el 1 y 2 de diciembre: la puede cancelar.
--   * Lucía (Mantenimiento Norte) tiene pendiente del 24 al 27 de noviembre (la cubre Javier).
--   * Denegadas al pedirlas: Teresa (20-21 nov, el sábado nadie la cubre) y Álvaro (16 nov, tiene curso).
--   * Ya resueltas: Elena rechazada por la administradora, Pablo cancelada por él, Raúl aprobada.
--
-- Incidencias (22, numeradas por orden de apertura: la 1 el 3 de septiembre y la 22 hoy a las 08:30)
--   * Abiertas: 8 bomba de la Piscina de Verano Sur (Pablo), 9 duchas de la Piscina Cubierta Norte (Marta),
--     12 impresora de Recepción (Nuria, pendiente de que responda Óscar), 14 cristal de las Pistas de Pádel
--     (Raúl, que está de vacaciones), 16 puerta de la Pista de Pádel 2 (sin asignar), 18 fluorescentes del
--     Pabellón (Elena), 19 aspersores del Campo de Fútbol 7 (Diego), 20 cloro de la Piscina Cubierta Norte
--     (Marta), 21 remo del Gimnasio (Carlos) y 22 datáfono de Recepción (Óscar). El resto están cerradas;
--     la 11 la cerró Laura a mano.
--   * Laura las ve todas, de la 22 a la 1: 3 páginas de 10 (10, 10 y 2); con 25 por página, una sola.
--   * Filtros con Laura: Incidencia, 11 (1, 4, 7, 9, 11, 13, 14, 17, 18, 21 y 22: 2 páginas);
--     Mantenimiento, 3, 5, 8, 12, 16 y 19; Calidad del agua, 2, 6, 10, 15 y 20. Desde el 01/11, de la 17
--     a la 22; hasta el 30/09, de la 1 a la 8; desde y hasta el 02/10, solo la 9. Asignado a Marta: 9, 15
--     y 20 (con Incidencia, solo la 9). Reportada por Carlos: 2, 6, 9 y 20 (la 9 la abrió Pablo y Carlos
--     la volvió a reportar); por Javier: 6 y 16. Reportada por Teresa: ninguna.
--   * Empleados (ven las que abrieron, reportaron o tienen asignadas): Pablo, 1, 3, 7, 8, 9, 13 y 19 (no
--     la 2, tampoco por URL); Javier, 6 y 16 (filtrando por asignado a Marta no ve nada); Carlos, 2, 5,
--     6, 9, 20 y 21, sin los desplegables de "Asignado a" y "Estado".
--   * Reasignar (empleados del equipo que trabajan en las próximas 72 h): en Mantenimiento Norte salen
--     Javier, Lucía, Carlos y Marta; Raúl no por las vacaciones, salvo en la 14, donde sale por ser el
--     asignado (la 14 no se puede reasignar hasta las 14:00, cuando termina su orden de reparación). En la 8, 18 y 19, los cinco de Mantenimiento Sur; en la 12 y la 22, los cuatro de Recepción.
--   * Cambio de estado: la 18 (Asignado) se puede pasar a Pendiente de respuesta o cerrar; en las cerradas
--     (p. ej. la 1) los desplegables están desactivados y no se puede comentar.
--   * Una incidencia nueva en Mantenimiento Norte se asigna a Javier (no tiene ninguna abierta). Otra
--     Incidencia en Recepción hoy se añade a la 22. Si Óscar comenta la 12, vuelve a Asignado. Pista
--     Polideportiva y Pista de Baloncesto no tienen equipo: no se les puede abrir incidencia.
--   * Mediciones: las fuera de rango abrieron la 2, 6 (Javier la volvió a reportar con otra), 10, 15 y 20;
--     las del 1 sep, 8 sep y 5 nov están en rango.
--
-- Órdenes de reparación (el club abre de lunes a sábado de 08:00 a 22:00; solo cuentan esas horas)
--   * 19 (Campo de Fútbol 7, Diego, la abrió Pablo): orden en curso de 09:00 a 17:00. Sale "En
--     reparación": no se puede comentar, cerrar, pedir información, reasignar ni cambiar el estado.
--     Pablo ve la orden pero no la puede cerrar; Diego y Laura sí.
--   * 14 (Pistas de Pádel, Raúl): orden en curso de 10:00 a 14:00. Antes de las 14 sale "En reparación";
--     a partir de las 14 termina sola y vuelve a "Asignado" (y ya se puede reasignar).
--   * 21 (Gimnasio Municipal, Carlos, la abrió Lucía): sin orden. Hugo tiene reservado el gimnasio el
--     jueves 12 y el viernes 13 a las 10:00: una orden el jueves de 10 a 11 cancela solo la del jueves.
--   * 9 y 20 (las dos en Piscina Cubierta Norte, Marta): sirven para ver que no se solapan dos órdenes
--     en la misma instalación.
--   * 12 (Recepción, Pendiente de respuesta, Nuria): al terminar una orden sigue en Pendiente de respuesta.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
START TRANSACTION;

-- ---------------------------------------------------------------------
-- Tipos de instalación
-- ---------------------------------------------------------------------
INSERT INTO `facility_type` (`name`, `book_type`, `allows_concurrent_courses`) VALUES ('BASKETBALL','COLLECTIVE',0),
('COURT','COLLECTIVE',0),
('FOOTBALL','COLLECTIVE',0),
('GYM','INDIVIDUAL',0),
('HALL','COLLECTIVE',0),
('NON_BOOKABLE','NONE',0),
('OTHER','COLLECTIVE',0),
('POOL','INDIVIDUAL',1),
('TENNIS','COLLECTIVE',0);

-- ---------------------------------------------------------------------
-- Instalaciones (contornos del mapa de OpenStreetMap, © colaboradores de OSM, ODbL)
-- ---------------------------------------------------------------------
INSERT INTO `facility` (`id`, `name`, `type`, `capacity`, `team_id`, `min_capacity`, `latitude`, `longitude`, `outline`) VALUES (1,'Piscina Municipal Centro','POOL',60,1,NULL,43.531562,-5.638089,'[[43.531791,-5.638152],[43.531697,-5.637849],[43.531464,-5.637982],[43.531469,-5.638006],[43.531457,-5.638021],[43.531452,-5.638035],[43.531452,-5.638052],[43.531455,-5.638073],[43.531464,-5.638091],[43.531476,-5.638098],[43.531489,-5.6381],[43.531499,-5.638097],[43.531509,-5.638087],[43.531536,-5.638111],[43.531584,-5.63813],[43.531616,-5.638132],[43.531645,-5.638132],[43.531679,-5.638243],[43.531754,-5.638202],[43.53175,-5.638179]]'),
(2,'Piscina Cubierta Norte','POOL',40,1,NULL,43.532601,-5.639191,'[[43.532749,-5.639478],[43.532428,-5.639335],[43.532473,-5.639121],[43.532519,-5.638942],[43.532837,-5.639077]]'),
(3,'Piscina de Verano Sur','POOL',80,2,NULL,43.532042,-5.638182,'[[43.531991,-5.638289],[43.531957,-5.63817],[43.532058,-5.638108],[43.532087,-5.638124],[43.532117,-5.638217]]'),
(4,'Pabellón Polideportivo','HALL',100,2,NULL,43.531354,-5.639485,'[[43.531534,-5.639522],[43.531522,-5.639482],[43.531453,-5.639244],[43.53144,-5.639196],[43.531151,-5.639355],[43.531075,-5.639397],[43.53108,-5.639416],[43.53114,-5.639623],[43.53133,-5.639519],[43.531373,-5.639667],[43.531438,-5.639632],[43.531432,-5.639611],[43.531495,-5.639576],[43.531487,-5.639548]]'),
(5,'Gimnasio Municipal','GYM',30,1,NULL,43.533085,-5.639522,'[[43.533021,-5.639597],[43.533163,-5.639567],[43.53315,-5.639448],[43.533008,-5.639477]]'),
(6,'Pistas de Pádel','COURT',4,1,2,43.532291,-5.639161,'[[43.532473,-5.639121],[43.532428,-5.639335],[43.532111,-5.639196],[43.532153,-5.638991]]'),
(7,'Recepción del Club','NON_BOOKABLE',10,3,NULL,43.531269,-5.639688,'[[43.531391,-5.639729],[43.53133,-5.639519],[43.53114,-5.639623],[43.531214,-5.639881]]'),
(8,'Campo de Fútbol 7','FOOTBALL',32,2,14,43.530195,-5.639572,'[[43.530674,-5.639666],[43.530481,-5.639033],[43.529716,-5.639479],[43.529909,-5.640111]]'),
(9,'Pista de Pádel 3','COURT',4,1,NULL,43.532570,-5.639491,'[[43.532749,-5.639478],[43.532707,-5.639653],[43.532395,-5.639499],[43.532428,-5.639335]]'),
(10,'Pista de Tenis 1','TENNIS',4,2,NULL,43.531390,-5.638730,'[[43.531531,-5.638844],[43.53148,-5.638838],[43.531189,-5.638805],[43.531204,-5.638563],[43.531546,-5.638602]]'),
(11,'Pista de Tenis 2','TENNIS',4,2,NULL,43.531419,-5.638438,'[[43.531549,-5.638562],[43.531207,-5.638523],[43.531222,-5.638281],[43.531564,-5.638321],[43.531553,-5.638503]]'),
(12,'Pista Polideportiva','OTHER',30,NULL,NULL,43.533246,-5.639150,'[[43.533168,-5.639416],[43.533042,-5.639219],[43.533325,-5.63888],[43.533449,-5.639084]]'),
(13,'Campo de Fútbol Sala','FOOTBALL',20,2,NULL,43.531799,-5.639223,'[[43.531891,-5.639235],[43.531737,-5.639326],[43.531706,-5.639208],[43.531861,-5.639125]]'),
(14,'Pista de Baloncesto','BASKETBALL',20,NULL,NULL,43.530884,-5.639174,'[[43.530905,-5.639004],[43.530983,-5.639277],[43.530862,-5.639342],[43.530785,-5.639073]]'),
(15,'Pista de Pádel 2','COURT',4,1,NULL,43.532353,-5.638934,'[[43.532519,-5.638942],[43.532473,-5.639121],[43.532153,-5.638991],[43.532198,-5.638789],[43.53239,-5.638869],[43.532385,-5.638892]]');

-- ---------------------------------------------------------------------
-- Usuarios
-- ---------------------------------------------------------------------
INSERT INTO `user` (`id`, `nif`, `name`, `surname`, `email`, `active`) VALUES (1,'12345678Z','Laura','García López','laura.garcia@example.com',1),
(2,'77777777B','Sergio','Ramos Iglesias','sergio.ramos@example.com',0),
(3,'91919191T','Hugo','Peña Salas','hugo.pena@example.com',1),
(4,'92929292G','Claudia','Ferrer Nieto','claudia.ferrer@example.com',1),
(5,'93939393M','Iván','Crespo Duarte','ivan.crespo@example.com',1),
(6,'94949494F','Alba','Marín Gallego','alba.marin@example.com',1),
(7,'95959595F','Mario','Marín Gallego','mario.marin@example.com',1),
(8,'96969696V','Rosa','Pardo Esteban','rosa.pardo@example.com',1),
(9,'97979797G','Daniel','Soto Vera','daniel.soto@example.com',1),
(10,'70707070R','Alberto','Suárez Blanco','alberto.suarez@example.com',1),
(11,'80808080M','María','Álvarez Cueto','maria.alvarez@example.com',1),
(12,'90909090N','Hugo','Menéndez Prida','hugo.menendez@example.com',1),
(13,'12121212C','Carmen','Fernández Alonso','carmen.fernandez@example.com',1),
(14,'13131313D','Lucas','Prieto Suárez','lucas.prieto@example.com',1),
(15,'14141414E','Paula','Iglesias Cuesta','paula.iglesias@example.com',1),
(16,'15151515N','Lucía','Vega Ortiz','lucia.vega@example.com',1),
(17,'16161616E','Mateo','Rubio Santos','mateo.rubio@example.com',1),
(18,'17171717D','Paula','Núñez Arias','paula.nunez@example.com',1),
(19,'98989898Z','Daniel','Ríos Campos','daniel.rios@example.com',1),
(20,'11111111H','Carlos','Martínez Ruiz','carlos.martinez@ipsclub.es',1),
(21,'10101010P','Raúl','Gómez Prieto','raul.gomez@ipsclub.es',1),
(22,'22222222J','Marta','Sánchez Díaz','marta.sanchez@ipsclub.es',1),
(23,'33333333P','Javier','Fernández Gil','javier.fernandez@ipsclub.es',1),
(24,'44444444A','Lucía','Romero Vega','lucia.romero@ipsclub.es',1),
(25,'55555555K','Pablo','Navarro Ortiz','pablo.navarro@ipsclub.es',1),
(26,'66666666Q','Elena','Torres Molina','elena.torres@ipsclub.es',1),
(27,'99999999R','Diego','López Sanz','diego.lopez@ipsclub.es',1),
(28,'20202020K','Sofía','Díaz Herrero','sofia.diaz@ipsclub.es',1),
(29,'30303030V','Irene','Castro Muñoz','irene.castro@ipsclub.es',1),
(30,'40404040W','Nuria','Prieto Lara','nuria.prieto@ipsclub.es',1),
(31,'50505050X','Óscar','Vidal Campos','oscar.vidal@ipsclub.es',1),
(32,'60606060Y','Teresa','Molina Rey','teresa.molina@ipsclub.es',1),
(33,'88888888Y','Ana','Ruiz Pérez','ana.ruiz@ipsclub.es',1),
(34,'70707070Z','Álvaro','Serrano Blanco','alvaro.serrano@ipsclub.es',1),
(35,'80808080S','Marina','Cortés Ibáñez','marina.cortes@ipsclub.es',1),
(36,'81818181T','Tomás','Herrero Gil','tomas.herrero@ipsclub.es',1),
(37,'23232323T','Beatriz','Llano Coto','beatriz.llano@example.com',1),
(38,'45454545J','Elisa','Navarro Quintana','elisa.navarro@auditoresnorte.es',1),
(39,'46464646T','Rubén','Castaño Mier','ruben.castano@auditoresnorte.es',1);

-- ---------------------------------------------------------------------
-- Administradora
-- ---------------------------------------------------------------------
INSERT INTO `admin` (`id`) VALUES (1),
(37);

-- Auditores externos: solo ven el registro de auditoría y sus resúmenes. No tienen contraseña: para que entren con
-- inicio de sesión, un administrador les genera una desde Personal > Auditores.
INSERT INTO `auditor` (`id`, `expires_on`) VALUES (38,'2027-12-31'),
(39,'2027-12-31');

-- ---------------------------------------------------------------------
-- Familias
-- ---------------------------------------------------------------------
INSERT INTO `family` (`id`) VALUES (1);

-- ---------------------------------------------------------------------
-- Socios
-- ---------------------------------------------------------------------
INSERT INTO `client` (`id`, `birth_date`, `iban`, `family_id`) VALUES (1,'1980-09-23','ES1121000418450200051336',NULL),
(2,'1990-05-14','ES9121000418450200051332',NULL),
(3,'1985-03-02','ES7921000813610123456789',NULL),
(4,'2010-04-12','ES6621000418401234567891',NULL),
(5,'1955-02-20','ES1720852066623456789011',NULL),
(6,'1978-01-30','ES1000492352082414205416',1),
(7,'2012-06-15','ES4721000418450200051333',1),
(8,'1961-11-11','ES2321000418450200051334',NULL),
(9,'2008-11-11','ES9921000418450200051335',NULL),
(10,'1985-03-22','ES7921000813610123456780',NULL),
(11,'1992-07-08','ES1000492352082414205417',NULL),
(12,'2001-01-30','ES1720852066623456789012',NULL),
(13,'1978-11-02','ES6000491500051234567893',NULL),
(14,'1995-04-17','ES2100810200250001234567',NULL),
(15,'1988-09-03','ES4430045555700123456789',NULL),
(16,'1994-02-11','ES6000491500051234567892',NULL),
(17,'1988-09-27','ES5601822370410201504321',NULL),
(18,'1996-06-05','ES8014650100911000000011',NULL),
(19,'1983-12-19','ES1214650100921000000022',NULL),
(33,'1994-02-11','ES3321000418450200051337',NULL);

-- ---------------------------------------------------------------------
-- Empleados
-- ---------------------------------------------------------------------
INSERT INTO `employee` (`id`, `team_id`, `is_instructor`) VALUES (20,1,0),
(21,1,0),
(22,1,0),
(23,1,0),
(24,1,0),
(25,2,0),
(26,2,0),
(27,2,0),
(28,2,0),
(29,2,0),
(30,3,0),
(31,3,0),
(32,3,0),
(33,3,0),
(34,NULL,1),
(35,NULL,1),
(36,NULL,1);

-- ---------------------------------------------------------------------
-- Jornadas
-- ---------------------------------------------------------------------
INSERT INTO `workday` (`id`, `type`, `contractStartDate`, `contractEndDate`, `startHour`, `activeDays`, `user_id`) VALUES (1,'FULL_TIME','2024-11-01','2027-08-31','08:00:00',124,20),
(2,'FULL_TIME','2026-03-01','2027-08-31','08:00:00',124,21),
(3,'FULL_TIME','2025-08-01','2027-08-31','08:00:00',62,22),
(4,'FULL_TIME','2025-05-01','2027-08-31','14:00:00',124,23),
(5,'FULL_TIME','2025-11-01','2027-08-31','14:00:00',62,24),
(6,'FULL_TIME','2026-04-01','2027-08-31','08:00:00',124,25),
(7,'FULL_TIME','2026-04-01','2027-08-31','08:00:00',62,26),
(8,'FULL_TIME','2026-02-01','2027-08-31','14:00:00',124,27),
(9,'FULL_TIME','2026-03-01','2027-08-31','14:00:00',62,28),
(10,'PART_TIME','2026-08-01','2027-08-31','18:00:00',124,29),
(11,'FULL_TIME','2026-01-01','2027-08-31','08:00:00',124,30),
(12,'FULL_TIME','2026-01-01','2027-08-31','08:00:00',62,31),
(13,'FULL_TIME','2026-01-01','2027-08-31','14:00:00',62,32),
(14,'FULL_TIME','2026-01-01','2027-08-31','14:00:00',124,33),
(15,'PART_TIME','2025-09-01','2027-08-31','16:00:00',124,34),
(16,'FULL_TIME','2025-09-01','2027-08-31','14:00:00',62,35),
(17,'FULL_TIME','2026-02-01','2027-08-31','08:00:00',124,36);

-- ---------------------------------------------------------------------
-- Equipos
-- ---------------------------------------------------------------------
INSERT INTO `team` (`id`, `name`) VALUES (1,'Mantenimiento Norte'),
(2,'Mantenimiento Sur'),
(3,'Recepción');

-- ---------------------------------------------------------------------
-- Cursos
-- ---------------------------------------------------------------------
INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES (1,'Pilates','COURSE','2026-09-05','2026-10-31','15:00:00',60,2,20,5,35),
(2,'Yoga','COURSE','2026-09-02','2027-01-29','19:00:00',60,20,20,4,35),
(3,'Spinning','COURSE','2026-09-01','2027-01-29','19:00:00',60,40,20,4,35),
(4,'Natación iniciación','COURSE','2026-09-07','2027-01-29','17:00:00',60,84,2,2,34),
(5,'Natación infantil','COURSE','2026-09-07','2027-01-29','18:00:00',60,84,15,1,34),
(6,'Natación para adultos','COURSE','2026-09-01','2027-01-29','08:00:00',60,124,20,1,36),
(7,'Escuela de pádel','COURSE','2026-09-02','2027-01-27','10:00:00',60,80,4,15,36),
(8,'Iniciación al tenis','COURSE','2026-09-01','2027-01-28','12:00:00',120,40,4,10,36),
(9,'Aquagym','COURSE','2026-09-02','2027-01-27','13:00:00',60,16,20,1,36),
(10,'Entrenamiento funcional','COURSE','2026-09-01','2027-01-29','14:00:00',60,124,20,5,36),
(11,'Baloncesto infantil','COURSE','2026-09-05','2027-01-30','17:00:00',60,2,15,14,35),
(12,'Natación terapéutica','COURSE','2026-11-12','2026-11-12','10:00:00',60,8,10,3,36),
(13,'Pádel adultos','COURSE','2026-11-17','2027-02-25','20:00:00',60,40,4,6,35),
(14,'Clase abierta de yoga','COURSE','2026-11-11','2026-11-11','17:00:00',60,16,30,4,35);

-- ---------------------------------------------------------------------
-- Solicitudes de ausencia
-- ---------------------------------------------------------------------
INSERT INTO `absence_request` (`id`, `type`, `startDate`, `endDate`, `days`, `status`, `resolution_reason`, `created_at`, `resolved_at`, `requester_id`, `approver_id`) VALUES (1,'VACATION','2026-09-08','2026-09-11',4,'APPROVED','Aprobada por la dirección','2026-09-01 09:00:28','2026-09-01 09:00:29',30,1),
(2,'VACATION','2026-09-22','2026-09-25',4,'APPROVED','Aprobada por la dirección','2026-09-01 09:00:30','2026-09-01 09:00:30',30,1),
(3,'VACATION','2026-10-06','2026-10-09',4,'APPROVED','Aprobada por la dirección','2026-09-01 09:00:31','2026-09-01 09:00:31',30,1),
(4,'VACATION','2026-10-20','2026-10-23',4,'APPROVED','Aprobada por la dirección','2026-09-01 09:00:32','2026-09-01 09:00:33',30,1),
(5,'VACATION','2026-10-13','2026-10-16',4,'REJECTED','Coincide con el torneo de otoño','2026-09-01 09:00:33','2026-09-01 09:00:34',26,1),
(6,'PERSONAL','2026-10-20','2026-10-20',1,'CANCELLED',NULL,'2026-09-01 09:00:35',NULL,25,NULL),
(7,'VACATION','2026-11-09','2026-11-13',5,'APPROVED','Aprobada por la dirección','2026-11-01 10:00:10','2026-11-01 10:00:11',21,1),
(8,'VACATION','2026-11-17','2026-11-20',4,'PENDING',NULL,'2026-11-09 10:00:09',NULL,30,NULL),
(9,'VACATION','2026-11-18','2026-11-19',2,'PENDING',NULL,'2026-11-09 10:00:09',NULL,31,NULL),
(10,'PERSONAL','2026-12-01','2026-12-02',2,'PENDING',NULL,'2026-11-09 10:00:10',NULL,31,NULL),
(11,'VACATION','2026-11-24','2026-11-27',4,'PENDING',NULL,'2026-11-09 10:00:10',NULL,24,NULL),
(12,'VACATION','2026-11-20','2026-11-21',2,'REJECTED','absencerequest.noCoverage','2026-11-09 10:00:10','2026-11-09 10:00:08',32,NULL),
(13,'PERSONAL','2026-11-16','2026-11-16',1,'REJECTED','absencerequest.instructorHasCourse','2026-11-09 10:00:11','2026-11-09 10:00:09',34,NULL);

-- ---------------------------------------------------------------------
-- Pagos de bonos
-- ---------------------------------------------------------------------
INSERT INTO `payment` (`id`, `amount`, `created_at`) VALUES (1,22.50,'2026-09-01 09:00:28'),
(2,28.00,'2026-11-09 18:00:10'),
(3,22.40,'2026-11-09 18:00:10'),
(4,9.50,'2026-11-09 18:00:11'),
(5,9.50,'2026-11-09 18:00:11'),
(6,9.50,'2026-11-09 18:00:11'),
(7,10.00,'2026-11-09 18:00:11'),
(8,10.00,'2026-11-09 18:00:11'),
(9,16.00,'2026-11-09 18:00:11'),
(10,10.00,'2026-11-09 18:00:11'),
(11,16.00,'2026-11-09 18:00:11'),
(12,22.50,'2026-11-09 18:00:11'),
(13,16.00,'2026-11-09 18:00:11'),
(14,18.00,'2026-11-09 18:00:11');

-- ---------------------------------------------------------------------
-- Bonos
-- ---------------------------------------------------------------------
INSERT INTO `pass` (`id`, `remaining_uses`, `price`, `bought_at`, `facility_type`, `client_id`, `payment_id`) VALUES (1,5,10.00,'2026-09-01 09:00:28','COURT',3,1),
(2,3,10.00,'2026-09-01 09:00:28','GYM',3,1),
(3,0,10.00,'2026-09-01 09:00:28','POOL',3,1),
(4,5,10.00,'2026-11-09 18:00:10','GYM',1,2),
(5,5,10.00,'2026-11-09 18:00:10','COURT',1,2),
(6,4,10.00,'2026-11-09 18:00:10','TENNIS',1,2),
(7,4,10.00,'2026-11-09 18:00:10','POOL',1,2),
(8,5,10.00,'2026-11-09 18:00:10','POOL',3,3),
(9,10,18.00,'2026-11-09 18:00:10','POOL',3,3),
(10,5,10.00,'2026-11-09 18:00:11','COURT',4,4),
(11,5,10.00,'2026-11-09 18:00:11','GYM',5,5),
(12,5,10.00,'2026-11-09 18:00:11','POOL',6,6),
(13,5,10.00,'2026-11-09 18:00:11','POOL',8,7),
(14,5,10.00,'2026-11-09 18:00:11','POOL',33,8),
(15,4,10.00,'2026-11-09 18:00:11','TENNIS',10,9),
(16,4,10.00,'2026-11-09 18:00:11','BASKETBALL',10,9),
(17,4,10.00,'2026-11-09 18:00:11','COURT',11,10),
(18,4,10.00,'2026-11-09 18:00:11','COURT',13,11),
(19,4,10.00,'2026-11-09 18:00:11','BASKETBALL',13,11),
(20,4,10.00,'2026-11-09 18:00:11','TENNIS',14,12),
(21,4,10.00,'2026-11-09 18:00:11','FOOTBALL',14,12),
(22,4,10.00,'2026-11-09 18:00:11','COURT',14,12),
(23,4,10.00,'2026-11-09 18:00:11','TENNIS',15,13),
(24,4,10.00,'2026-11-09 18:00:11','COURT',15,13),
(25,9,18.00,'2026-11-09 18:00:11','FOOTBALL',12,14);

-- ---------------------------------------------------------------------
-- Reservas
-- ---------------------------------------------------------------------
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`, `status`, `cancelled_at`, `cancel_event_id`) VALUES (1,'2026-09-01 10:00:00',1,3,3,3,'ACTIVE',NULL,NULL),
(2,'2026-09-01 18:00:00',1,3,3,3,'ACTIVE',NULL,NULL),
(3,'2026-09-02 18:00:00',1,3,3,3,'ACTIVE',NULL,NULL),
(4,'2026-09-03 18:00:00',1,3,3,3,'ACTIVE',NULL,NULL),
(5,'2026-09-04 08:00:00',1,3,3,3,'ACTIVE',NULL,NULL),
(6,'2026-11-12 10:00:00',1,13,3,8,'CANCELLED','2026-11-09 18:00:11',12),
(7,'2026-11-11 13:00:00',2,17,9,11,'ACTIVE',NULL,NULL),
(8,'2026-11-11 13:00:00',2,18,9,11,'ACTIVE',NULL,NULL),
(9,'2026-11-11 13:00:00',1,6,10,1,'ACTIVE',NULL,NULL),
(10,'2026-11-11 13:00:00',1,15,10,1,'ACTIVE',NULL,NULL),
(11,'2026-11-11 14:00:00',1,20,11,14,'ACTIVE',NULL,NULL),
(12,'2026-11-11 14:00:00',1,23,11,14,'ACTIVE',NULL,NULL),
(13,'2026-11-11 13:00:00',2,25,13,12,'ACTIVE',NULL,NULL),
(14,'2026-11-11 13:00:00',2,21,13,12,'ACTIVE',NULL,NULL),
(15,'2026-11-11 14:00:00',1,16,14,10,'ACTIVE',NULL,NULL),
(16,'2026-11-11 14:00:00',1,19,14,10,'ACTIVE',NULL,NULL),
(17,'2026-11-11 17:00:00',1,24,15,15,'ACTIVE',NULL,NULL),
(18,'2026-11-11 17:00:00',1,22,15,15,'ACTIVE',NULL,NULL),
(19,'2026-11-11 18:00:00',1,7,3,1,'ACTIVE',NULL,NULL),
(20,'2026-11-13 10:00:00',1,2,5,3,'ACTIVE',NULL,NULL),
(21,'2026-11-12 10:00:00',1,2,5,3,'ACTIVE',NULL,NULL);

-- ---------------------------------------------------------------------
-- Mediciones de las piscinas
-- ---------------------------------------------------------------------
INSERT INTO `pool_measurement` (`id`, `ph`, `free_chlorine`, `alcalinity`, `cyanuric_acid`, `calcium_hardness`, `measured_at`, `facility_id`, `user_id`) VALUES (1,7.40,1.20,105.00,40.00,250.00,'2026-09-01 10:15:00',1,22),
(2,9.30,0.00,95.00,35.00,220.00,'2026-09-07 09:05:00',2,20),
(3,7.40,1.40,98.00,35.00,220.00,'2026-09-08 10:30:00',2,22),
(4,7.20,5.60,95.00,80.00,260.00,'2026-09-21 09:00:00',1,20),
(5,7.30,5.20,98.00,78.00,255.00,'2026-09-21 15:30:00',1,23),
(6,7.40,1.10,30.00,35.00,40.00,'2026-10-05 09:30:00',2,21),
(7,5.60,0.40,85.00,30.00,210.00,'2026-10-27 09:15:00',1,22),
(8,7.40,1.30,100.00,40.00,240.00,'2026-11-05 09:00:00',2,20),
(9,7.50,5.40,110.00,45.00,260.00,'2026-11-09 09:10:00',2,20);

-- ---------------------------------------------------------------------
-- Incidencias
-- ---------------------------------------------------------------------
INSERT INTO `ticket` (`id`, `type`, `status`, `opened_on`, `closed_at`, `facility_id`, `assignee_id`) VALUES (1,'INCIDENT','CLOSED','2026-09-03','2026-09-03 12:30:00',4,25),
(2,'WATER_QUALITY','CLOSED','2026-09-07','2026-09-08 10:40:00',2,20),
(3,'MAINTENANCE','CLOSED','2026-09-09','2026-09-10 11:15:00',8,25),
(4,'INCIDENT','CLOSED','2026-09-14','2026-09-15 09:20:00',7,30),
(5,'MAINTENANCE','CLOSED','2026-09-16','2026-09-18 11:00:00',5,20),
(6,'WATER_QUALITY','CLOSED','2026-09-21','2026-09-22 10:00:00',1,20),
(7,'INCIDENT','CLOSED','2026-09-24','2026-09-25 10:00:00',10,25),
(8,'MAINTENANCE','ASSIGNED','2026-09-29',NULL,3,25),
(9,'INCIDENT','ASSIGNED','2026-10-02',NULL,2,22),
(10,'WATER_QUALITY','CLOSED','2026-10-05','2026-10-07 10:00:00',2,21),
(11,'INCIDENT','CLOSED','2026-10-07','2026-10-09 09:30:00',13,26),
(12,'MAINTENANCE','PENDING_RESPONSE','2026-10-13',NULL,7,30),
(13,'INCIDENT','CLOSED','2026-10-19','2026-10-20 12:00:00',11,26),
(14,'INCIDENT','ASSIGNED','2026-10-22',NULL,6,21),
(15,'WATER_QUALITY','CLOSED','2026-10-27','2026-10-28 10:30:00',1,22),
(16,'MAINTENANCE','OPEN','2026-10-30',NULL,15,NULL),
(17,'INCIDENT','CLOSED','2026-11-02','2026-11-03 11:00:00',7,31),
(18,'INCIDENT','ASSIGNED','2026-11-04',NULL,4,26),
(19,'MAINTENANCE','ASSIGNED','2026-11-06',NULL,8,27),
(20,'WATER_QUALITY','ASSIGNED','2026-11-09',NULL,2,22),
(21,'INCIDENT','ASSIGNED','2026-11-10',NULL,5,20),
(22,'INCIDENT','ASSIGNED','2026-11-11',NULL,7,31);

-- ---------------------------------------------------------------------
-- Historial de las incidencias
-- ---------------------------------------------------------------------
INSERT INTO `ticket_event` (`id`, `type`, `from_status`, `to_status`, `comment`, `created_at`, `ticket_id`, `actor_id`, `previous_assignee_id`, `new_assignee_id`, `pool_measurement_id`) VALUES (1,'CREATED',NULL,'OPEN','Una de las canastas de la pista central tiene el aro suelto.','2026-09-03 09:40:00',1,25,NULL,NULL,NULL),
(2,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-03 09:40:00',1,NULL,NULL,25,NULL),
(3,'COMMENTED','ASSIGNED','ASSIGNED','Aro apretado y revisado; la canasta ya se puede usar.','2026-09-03 12:30:00',1,25,NULL,NULL,NULL),
(4,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-03 12:30:00',1,25,NULL,NULL,NULL),
(5,'CREATED',NULL,'OPEN','pH fuera de rango (9.3); cloro libre fuera de rango (0)','2026-09-07 09:05:00',2,20,NULL,NULL,2),
(6,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-07 09:05:00',2,NULL,NULL,20,NULL),
(7,'COMMENTED','ASSIGNED','ASSIGNED','Añadido reductor de pH y cloro de choque; en la medición de hoy los valores ya están dentro de rango.','2026-09-08 10:40:00',2,20,NULL,NULL,NULL),
(8,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-08 10:40:00',2,20,NULL,NULL,NULL),
(9,'CREATED',NULL,'OPEN','La red de la portería norte está rota por la parte de abajo.','2026-09-09 17:30:00',3,27,NULL,NULL,NULL),
(10,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-09 17:30:00',3,NULL,NULL,25,NULL),
(11,'COMMENTED','ASSIGNED','ASSIGNED','Red cambiada por una nueva.','2026-09-10 11:15:00',3,25,NULL,NULL,NULL),
(12,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-10 11:15:00',3,25,NULL,NULL,NULL),
(13,'CREATED',NULL,'OPEN','El lector de tarjetas del torno de entrada no reconoce algunas tarjetas.','2026-09-14 15:00:00',4,33,NULL,NULL,NULL),
(14,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-14 15:00:00',4,NULL,NULL,30,NULL),
(15,'COMMENTED','ASSIGNED','ASSIGNED','Reiniciado el lector y actualizado el firmware; ya lee todas las tarjetas.','2026-09-15 09:20:00',4,30,NULL,NULL,NULL),
(16,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-15 09:20:00',4,30,NULL,NULL,NULL),
(17,'CREATED',NULL,'OPEN','La cinta de correr número 3 hace un ruido fuerte al subir la velocidad.','2026-09-16 10:20:00',5,1,NULL,NULL,NULL),
(18,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-16 10:20:00',5,NULL,NULL,20,NULL),
(19,'COMMENTED','ASSIGNED','ASSIGNED','¿El ruido viene del motor o de la banda? ¿Pasa con cualquier inclinación?','2026-09-16 12:00:00',5,20,NULL,NULL,NULL),
(20,'STATUS_CHANGED','ASSIGNED','PENDING_RESPONSE',NULL,'2026-09-16 12:00:00',5,20,NULL,NULL,NULL),
(21,'COMMENTED','PENDING_RESPONSE','PENDING_RESPONSE','De la banda, y solo a partir de 10 km/h.','2026-09-16 13:05:00',5,1,NULL,NULL,NULL),
(22,'STATUS_CHANGED','PENDING_RESPONSE','ASSIGNED',NULL,'2026-09-16 13:05:00',5,NULL,NULL,NULL,NULL),
(23,'COMMENTED','ASSIGNED','ASSIGNED','Cambiado el rodillo trasero y tensada la banda.','2026-09-18 11:00:00',5,20,NULL,NULL,NULL),
(24,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-18 11:00:00',5,20,NULL,NULL,NULL),
(25,'CREATED',NULL,'OPEN','cloro libre fuera de rango (5.6); ácido cianúrico fuera de rango (80)','2026-09-21 09:00:00',6,20,NULL,NULL,4),
(26,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-21 09:00:00',6,NULL,NULL,20,NULL),
(27,'REPORTED','ASSIGNED','ASSIGNED','cloro libre fuera de rango (5.2); ácido cianúrico fuera de rango (78)','2026-09-21 15:30:00',6,23,NULL,NULL,5),
(28,'COMMENTED','ASSIGNED','ASSIGNED','Vaciado parcial y renovación del agua; el cloro y el ácido cianúrico ya están en rango.','2026-09-22 10:00:00',6,20,NULL,NULL,NULL),
(29,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-22 10:00:00',6,20,NULL,NULL,NULL),
(30,'CREATED',NULL,'OPEN','Uno de los focos de la pista no se enciende.','2026-09-24 18:30:00',7,29,NULL,NULL,NULL),
(31,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-24 18:30:00',7,NULL,NULL,25,NULL),
(32,'COMMENTED','ASSIGNED','ASSIGNED','Cambiada la lámpara del foco.','2026-09-25 10:00:00',7,25,NULL,NULL,NULL),
(33,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-09-25 10:00:00',7,25,NULL,NULL,NULL),
(34,'CREATED',NULL,'OPEN','La bomba hace un ruido metálico al arrancar y pierde algo de agua.','2026-09-29 08:20:00',8,26,NULL,NULL,NULL),
(35,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-09-29 08:20:00',8,NULL,NULL,25,NULL),
(36,'COMMENTED','ASSIGNED','ASSIGNED','¿El ruido es en la bomba principal o en la de la depuradora?','2026-09-30 11:00:00',8,25,NULL,NULL,NULL),
(37,'STATUS_CHANGED','ASSIGNED','PENDING_RESPONSE',NULL,'2026-09-30 11:00:00',8,25,NULL,NULL,NULL),
(38,'COMMENTED','PENDING_RESPONSE','PENDING_RESPONSE','En la de la depuradora; el charco aparece junto a la válvula de entrada.','2026-10-01 09:10:00',8,26,NULL,NULL,NULL),
(39,'STATUS_CHANGED','PENDING_RESPONSE','ASSIGNED',NULL,'2026-10-01 09:10:00',8,NULL,NULL,NULL,NULL),
(40,'CREATED',NULL,'OPEN','Una de las duchas del vestuario femenino no tiene agua caliente.','2026-10-02 10:00:00',9,25,NULL,NULL,NULL),
(41,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-02 10:00:00',9,NULL,NULL,20,NULL),
(42,'REPORTED','ASSIGNED','ASSIGNED','En la ducha de al lado tampoco sale agua caliente.','2026-10-02 12:00:00',9,20,NULL,NULL,NULL),
(43,'CREATED',NULL,'OPEN','alcalinidad fuera de rango (30); dureza cálcica fuera de rango (40)','2026-10-05 09:30:00',10,21,NULL,NULL,6),
(44,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-05 09:30:00',10,NULL,NULL,21,NULL),
(45,'COMMENTED','ASSIGNED','ASSIGNED','Pedida la junta de recambio al proveedor; tarda unas semanas en llegar.','2026-10-05 10:30:00',8,25,NULL,NULL,NULL),
(46,'COMMENTED','ASSIGNED','ASSIGNED','Añadido incrementador de alcalinidad y cloruro cálcico.','2026-10-07 10:00:00',10,21,NULL,NULL,NULL),
(47,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-07 10:00:00',10,21,NULL,NULL,NULL),
(48,'CREATED',NULL,'OPEN','Hay una placa del suelo levantada junto a la portería; se puede tropezar.','2026-10-07 16:10:00',11,28,NULL,NULL,NULL),
(49,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-07 16:10:00',11,NULL,NULL,26,NULL),
(50,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-09 09:30:00',11,1,NULL,NULL,NULL),
(51,'CREATED',NULL,'OPEN','La impresora de recibos se atasca cada pocos tickets.','2026-10-13 11:45:00',12,31,NULL,NULL,NULL),
(52,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-13 11:45:00',12,NULL,NULL,30,NULL),
(53,'COMMENTED','ASSIGNED','ASSIGNED','¿Pasa también con un rollo nuevo o solo con el que estaba puesto?','2026-10-14 09:00:00',12,30,NULL,NULL,NULL),
(54,'STATUS_CHANGED','ASSIGNED','PENDING_RESPONSE',NULL,'2026-10-14 09:00:00',12,30,NULL,NULL,NULL),
(55,'CREATED',NULL,'OPEN','La red está destensada y la manivela del poste no gira.','2026-10-19 10:00:00',13,25,NULL,NULL,NULL),
(56,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-19 10:00:00',13,NULL,NULL,26,NULL),
(57,'COMMENTED','ASSIGNED','ASSIGNED','Engrasada la manivela y tensada la red.','2026-10-20 12:00:00',13,26,NULL,NULL,NULL),
(58,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-20 12:00:00',13,26,NULL,NULL,NULL),
(59,'CREATED',NULL,'OPEN','Un cristal del fondo de la pista tiene una grieta.','2026-10-22 12:00:00',14,1,NULL,NULL,NULL),
(60,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-22 12:00:00',14,NULL,NULL,21,NULL),
(61,'CREATED',NULL,'OPEN','pH fuera de rango (5.6)','2026-10-27 09:15:00',15,22,NULL,NULL,7),
(62,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-27 09:15:00',15,NULL,NULL,22,NULL),
(63,'COMMENTED','ASSIGNED','ASSIGNED','Añadido incrementador de pH y subido el cloro.','2026-10-28 10:30:00',15,22,NULL,NULL,NULL),
(64,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-10-28 10:30:00',15,22,NULL,NULL,NULL),
(65,'CREATED',NULL,'OPEN','Faltan dos tornillos en la puerta de acceso y no cierra bien.','2026-10-30 17:00:00',16,23,NULL,NULL,NULL),
(66,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-10-30 17:00:00',16,NULL,NULL,22,NULL),
(67,'COMMENTED','ASSIGNED','ASSIGNED','La arreglará el proveedor de las pistas; la dejo sin asignar hasta que venga.','2026-11-02 08:55:00',16,1,NULL,NULL,NULL),
(68,'ASSIGNED','ASSIGNED','OPEN',NULL,'2026-11-02 09:00:00',16,1,22,NULL,NULL),
(69,'CREATED',NULL,'OPEN','La puerta automática de la entrada se queda abierta.','2026-11-02 10:30:00',17,30,NULL,NULL,NULL),
(70,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-02 10:30:00',17,NULL,NULL,31,NULL),
(71,'COMMENTED','ASSIGNED','ASSIGNED','Ajustado el sensor de presencia.','2026-11-03 11:00:00',17,31,NULL,NULL,NULL),
(72,'CLOSED','ASSIGNED','CLOSED',NULL,'2026-11-03 11:00:00',17,31,NULL,NULL,NULL),
(73,'CREATED',NULL,'OPEN','Se ha fundido la mitad de los fluorescentes de la grada.','2026-11-04 08:45:00',18,26,NULL,NULL,NULL),
(74,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-04 08:45:00',18,NULL,NULL,26,NULL),
(75,'CREATED',NULL,'OPEN','Los aspersores del lateral este no se apagan.','2026-11-06 11:20:00',19,25,NULL,NULL,NULL),
(76,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-06 11:20:00',19,NULL,NULL,27,NULL),
(77,'CREATED',NULL,'OPEN','cloro libre fuera de rango (5.4)','2026-11-09 09:10:00',20,20,NULL,NULL,9),
(78,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-09 09:10:00',20,NULL,NULL,22,NULL),
(79,'ASSIGNED','ASSIGNED','ASSIGNED',NULL,'2026-11-10 09:00:00',9,1,20,22,NULL),
(80,'CREATED',NULL,'OPEN','La máquina de remo tiene el asiento suelto.','2026-11-10 18:40:00',21,24,NULL,NULL,NULL),
(81,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-10 18:40:00',21,NULL,NULL,20,NULL),
(82,'CREATED',NULL,'OPEN','El datáfono del mostrador se desconecta cada poco.','2026-11-11 08:30:00',22,31,NULL,NULL,NULL),
(83,'ASSIGNED','OPEN','ASSIGNED',NULL,'2026-11-11 08:30:00',22,NULL,NULL,31,NULL);

-- ---------------------------------------------------------------------
-- Órdenes de reparación
-- ---------------------------------------------------------------------
INSERT INTO `repair_order` (`id`, `ticket_id`, `facility_id`, `opened_by`, `actions`, `estimated_hours`, `opened_at`, `starts_at`, `expected_end_at`, `closed_at`, `closed_by`) VALUES (1,14,6,21,'Sustituir el cristal agrietado del fondo de la pista.',4,'2026-11-06 10:00:00','2026-11-11 10:00:00','2026-11-11 14:00:00',NULL,NULL),
(2,19,8,27,'Cambiar la electroválvula de los aspersores del lateral este.',8,'2026-11-10 16:00:00','2026-11-11 09:00:00','2026-11-11 17:00:00',NULL,NULL);

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;
