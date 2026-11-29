-- =====================================================================
-- Datos de Mateo: cancelar reservas (HU 36863) y compensar cuando el club cancela (HU 36879).
-- Se cargan encima de data.sql (Herramientas de desarrollador -> Base de datos -> Datos del
-- desarrollador: data-mateo.sql). El plan de la 36863 está en docs/plan-pruebas-hu36863.md.
--
-- Pensado para el miércoles 2 de diciembre de 2026 entre las 11:00 y las 13:00 (revisión del sprint):
-- la aplicación tiene que arrancar con esa fecha y hora.
--
-- Todo cumple las reglas de reserva: franjas de 1 o 2 h en punto, de lunes a sábado de 8 a 22, reservadas
-- como mucho 72 h antes, sin pasar de 2 h del mismo tipo de instalación cada 24 h, grupos entre el aforo
-- mínimo y el máximo, sin cursos a esa hora y gastando un uso de un bono del socio (bonos de 5 usos, 10 €).
-- Las cancelaciones se hicieron como tarde 1 h antes, con devolución si fue con 12 h o más, y las
-- penalizaciones salen de 3 cancelaciones en 7 días (7 días desde la que la provoca).
--
-- Socios y para qué sirven (el miércoles 2 entre las 11 y las 13):
--   Laura (1)            jue 3 18:00 piscina (se devuelve el uso), mié 2 20:00 gimnasio (no se devuelve),
--                        mié 2 12:00 y 13:00 piscina (una de las dos empieza en menos de 1 h)
--   Ana (33)             mié 2 de 11:00 a 13:00 gimnasio: en curso
--   Hugo Peña (3)        2 cancelaciones (lun 30 y mar 1; la del 22 nov ya no cuenta); con la del vie 4 se le penaliza
--   Claudia (4)          penalizada hasta el lun 7 a las 10:00 (3 cancelaciones el lun 30); jue 3 16:00 gimnasio
--   Iván (5)             penalizado hasta el lun 30 a las 10:00 (ya acabó); jue 3 11:00 gimnasio
--   Lucas (14), Paula Iglesias (15), Lucía Vega (16)
--                        jue 3 19:00 Pista de Pádel 2, grupo de 3 (mínimo 2), lo reservó Lucas
--   Mateo Rubio (17), Paula Núñez (18)
--                        vie 4 10:00 Pistas de Pádel, grupo de 2 (mínimo 2), lo reservó Mateo
--   Alba (6), Mario (7)  mié 2 18:00 Pista de Pádel 3; Alba pidió cancelar el mar 1 a las 20:00 (22 h antes)
--   Rosa (8), Claudia (4)
--                        vie 4 18:00 Pista de Tenis 1, lo reservó Rosa; Claudia está penalizada
--   Daniel Soto (9), María (11)
--                        jue 3 16:00 Pista de Tenis 2, lo reservó Daniel, que lleva 2 cancelaciones (mar 1)
--   Daniel Ríos (19), Hugo Menéndez (12)
--                        mié 2 de 11:00 a 13:00 Pista de Pádel 3; Daniel Ríos pidió cancelar y sigue en pie
--   Alberto (10)         jue 3 10:00 piscina, cancelada el mar 1 por el curso nuevo "Cursillo de natación"
--   Hugo Menéndez (12)   tiene bonos de piscina y tenis sin usar para reservar en la demo
--   Carmen (13)          sin reservas de la 36863
--
-- Compensar cuando el club cancela (HU 36879). El plan de pruebas está en docs/plan-pruebas-hu36879.md.
-- Usa instalaciones y tipos de bono que no usa la 36863, para no estorbarse:
--   Curso                Pista Polideportiva (12): se crea de 11 a 12, mié 2 y vie 4
--   Reparación           Pista de Baloncesto (14): incidencia asignada a Raúl Gómez (21)
--   Alquiler             Pista de Baloncesto (14) el jue 3
--   Reparación+alquiler  Campo de Fútbol Sala (13): incidencia asignada a Elena Torres (26)
-- =====================================================================

-- Curso creado el martes 1 de diciembre que canceló la reserva de Alberto: jueves de 10 a 11 en la
-- Piscina Municipal Centro (no coincide con Natación para adultos, que es de 8 a 9)
INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES
    (100, 'Cursillo de natación', 'COURSE', '2026-12-03', '2026-12-17', '10:00:00', 60, 8, 10, 1, 36);

-- Un pago por bono (10 € el de 5 usos)
INSERT INTO `payment` (`id`, `amount`, `created_at`) VALUES
    (100, 10.00, '2026-11-19 10:00:00'), (101, 10.00, '2026-11-19 10:00:00'), (102, 10.00, '2026-11-19 10:00:00'),
    (103, 10.00, '2026-11-19 10:00:00'), (104, 10.00, '2026-11-19 10:00:00'), (105, 10.00, '2026-11-19 10:00:00'),
    (106, 10.00, '2026-11-19 10:00:00'), (107, 10.00, '2026-11-19 10:00:00'), (108, 10.00, '2026-11-19 10:00:00'),
    (109, 10.00, '2026-11-19 10:00:00'), (110, 10.00, '2026-11-19 10:00:00'), (111, 10.00, '2026-11-19 10:00:00'),
    (112, 10.00, '2026-11-19 10:00:00'), (113, 10.00, '2026-11-19 10:00:00'), (114, 10.00, '2026-11-19 10:00:00'),
    (115, 10.00, '2026-11-19 10:00:00'), (116, 10.00, '2026-11-19 10:00:00'), (117, 10.00, '2026-11-19 10:00:00'),
    (118, 10.00, '2026-11-19 10:00:00'), (119, 10.00, '2026-11-19 10:00:00'), (120, 10.00, '2026-11-19 10:00:00'),
    (121, 10.00, '2026-11-19 10:00:00'), (122, 10.00, '2026-11-19 10:00:00'), (123, 10.00, '2026-11-19 10:00:00'),
    (124, 10.00, '2026-11-19 10:00:00');

-- Bonos de 5 usos. Usos que quedan = 5 - reservas activas - canceladas sin devolución
INSERT INTO `pass` (`id`, `remaining_uses`, `price`, `bought_at`, `facility_type`, `client_id`, `payment_id`) VALUES
    (100, 2, 10.00, '2026-11-19 10:00:00', 'POOL',    1, 100),  -- Laura: mié 11, mié 12, jue 17
    (101, 4, 10.00, '2026-11-19 10:00:00', 'GYM',     1, 101),  -- Laura: mié 19
    (102, 4, 10.00, '2026-11-19 10:00:00', 'GYM',    33, 102),  -- Ana: mié 10-13
    (103, 4, 10.00, '2026-11-19 10:00:00', 'POOL',    3, 103),  -- Hugo Peña: vie 9 (las 3 canceladas se devolvieron)
    (104, 4, 10.00, '2026-11-19 10:00:00', 'GYM',     4, 104),  -- Claudia: jue 15
    (105, 5, 10.00, '2026-11-19 10:00:00', 'POOL',    4, 105),  -- Claudia: sin usar (la cancelada se devolvió)
    (106, 4, 10.00, '2026-11-19 10:00:00', 'TENNIS',  4, 106),  -- Claudia: vie 17
    (107, 4, 10.00, '2026-11-19 10:00:00', 'GYM',     5, 107),  -- Iván: jue 10
    (108, 5, 10.00, '2026-11-19 10:00:00', 'POOL',    5, 108),  -- Iván: sin usar
    (109, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  14, 109),  -- Lucas
    (110, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  15, 110),  -- Paula Iglesias
    (111, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  16, 111),  -- Lucía Vega
    (112, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  17, 112),  -- Mateo Rubio
    (113, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  18, 113),  -- Paula Núñez
    (114, 4, 10.00, '2026-11-19 10:00:00', 'COURT',   6, 114),  -- Alba
    (115, 4, 10.00, '2026-11-19 10:00:00', 'COURT',   7, 115),  -- Mario
    (116, 4, 10.00, '2026-11-19 10:00:00', 'TENNIS',  8, 116),  -- Rosa
    (117, 4, 10.00, '2026-11-19 10:00:00', 'TENNIS',  9, 117),  -- Daniel Soto
    (118, 5, 10.00, '2026-11-19 10:00:00', 'POOL',    9, 118),  -- Daniel Soto: las 2 canceladas se devolvieron
    (119, 4, 10.00, '2026-11-19 10:00:00', 'TENNIS', 11, 119),  -- María
    (120, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  19, 120),  -- Daniel Ríos
    (121, 4, 10.00, '2026-11-19 10:00:00', 'COURT',  12, 121),  -- Hugo Menéndez
    (122, 5, 10.00, '2026-11-19 10:00:00', 'POOL',   12, 122),  -- Hugo Menéndez: para reservar en la demo
    (123, 5, 10.00, '2026-11-19 10:00:00', 'TENNIS', 12, 123),  -- Hugo Menéndez: para reservar en la demo
    (124, 5, 10.00, '2026-11-19 10:00:00', 'POOL',   10, 124);  -- Alberto: el curso le devolvió el uso

-- ---------------------------------------------------------------------
-- Reservas activas
-- ---------------------------------------------------------------------
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`) VALUES
    -- Laura
    (100, '2026-12-03 18:00:00', 1, 100, 2, 1),    -- jue 17:00 Piscina Cubierta Norte: más de 12 h
    (101, '2026-12-02 20:00:00', 1, 101, 5, 1),    -- mié 19:00 Gimnasio: entre 1 y 12 h
    (102, '2026-12-02 12:00:00', 1, 100, 3, 1),    -- mié 11:00 Piscina de Verano Sur
    (103, '2026-12-02 13:00:00', 1, 100, 3, 1),    -- mié 12:00 Piscina de Verano Sur
    -- Ana: en curso durante toda la revisión
    (104, '2026-12-02 11:00:00', 2, 102, 5, 33),
    -- Hugo Peña
    (110, '2026-12-04 10:00:00', 1, 103, 1, 3),    -- vie 9:00 Piscina Municipal Centro
    -- Claudia
    (120, '2026-12-03 16:00:00', 1, 104, 5, 4),    -- jue 15:00 Gimnasio
    -- Iván
    (130, '2026-12-03 11:00:00', 1, 107, 5, 5);    -- jue 10:00 Gimnasio

-- Grupos (todos los miembros con la misma hora y el mismo socio que reservó)
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`, `cancel_requested_at`) VALUES
    -- Pista de Pádel 2, jue 18:00, grupo de 3
    (140, '2026-12-03 19:00:00', 1, 109, 15, 14, NULL),
    (141, '2026-12-03 19:00:00', 1, 110, 15, 14, NULL),
    (142, '2026-12-03 19:00:00', 1, 111, 15, 14, NULL),
    -- Pistas de Pádel, vie 9:00, grupo de 2
    (150, '2026-12-04 10:00:00', 1, 112, 6, 17, NULL),
    (151, '2026-12-04 10:00:00', 1, 113, 6, 17, NULL),
    -- Pista de Pádel 3, mié 17:00; Alba lo pidió con 22 h de antelación
    (160, '2026-12-02 18:00:00', 1, 114, 9, 6, '2026-12-01 20:00:00'),
    (161, '2026-12-02 18:00:00', 1, 115, 9, 6, NULL),
    -- Pista de Tenis 1, vie 17:00, con Claudia penalizada
    (170, '2026-12-04 18:00:00', 1, 116, 10, 8, NULL),
    (171, '2026-12-04 18:00:00', 1, 106, 10, 8, NULL),
    -- Pista de Tenis 2, jue 15:00
    (180, '2026-12-03 16:00:00', 1, 117, 11, 9, NULL),
    (181, '2026-12-03 16:00:00', 1, 119, 11, 9, NULL),
    -- Pista de Pádel 3, mié 10:00-13:00; Daniel Ríos pidió cancelar y sigue en pie (en curso)
    (190, '2026-12-02 11:00:00', 2, 120, 9, 19, '2026-12-01 12:00:00'),
    (191, '2026-12-02 11:00:00', 2, 121, 9, 19, NULL);

-- ---------------------------------------------------------------------
-- Reservas canceladas por el propio socio (todas con 12 h o más: se devolvió el uso)
-- ---------------------------------------------------------------------
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`,
                       `status`, `cancelled_at`, `cancelled_by_client`, `pass_refunded`) VALUES
    -- Hugo Peña: la del 22 nov ya no cuenta; las del lun 30 y mar 1, sí
    (200, '2026-11-24 10:00:00', 1, 103, 1, 3, 'CANCELLED', '2026-11-22 10:00:00', TRUE, TRUE),
    (201, '2026-12-02 10:00:00', 1, 103, 2, 3, 'CANCELLED', '2026-11-30 10:00:00', TRUE, TRUE),
    (202, '2026-12-03 09:00:00', 1, 103, 3, 3, 'CANCELLED', '2026-12-01 18:00:00', TRUE, TRUE),
    -- Claudia: 3 el lun 30 -> penalizada hasta el lun 7 a las 10:00
    (210, '2026-12-02 09:00:00', 1, 104, 5, 4, 'CANCELLED', '2026-11-30 09:00:00', TRUE, TRUE),
    (211, '2026-12-02 10:00:00', 1, 105, 1, 4, 'CANCELLED', '2026-11-30 09:30:00', TRUE, TRUE),
    (212, '2026-12-03 09:00:00', 1, 104, 5, 4, 'CANCELLED', '2026-11-30 10:00:00', TRUE, TRUE),
    -- Iván: 3 el lun 23 nov -> penalizado hasta el lun 30 a las 10:00
    (220, '2026-11-24 10:00:00', 1, 107, 5, 5, 'CANCELLED', '2026-11-23 09:00:00', TRUE, TRUE),
    (221, '2026-11-25 10:00:00', 1, 108, 1, 5, 'CANCELLED', '2026-11-23 09:30:00', TRUE, TRUE),
    (222, '2026-11-26 09:00:00', 1, 107, 5, 5, 'CANCELLED', '2026-11-23 10:00:00', TRUE, TRUE),
    -- Daniel Soto: 2 el mar 1
    (230, '2026-12-03 10:00:00', 1, 118, 2, 9, 'CANCELLED', '2026-12-01 10:30:00', TRUE, TRUE),
    (231, '2026-12-04 10:00:00', 1, 118, 3, 9, 'CANCELLED', '2026-12-01 11:00:00', TRUE, TRUE);

UPDATE `client` SET `booking_blocked_until` = '2026-12-07 10:00:00' WHERE `id` = 4;
UPDATE `client` SET `booking_blocked_until` = '2026-11-30 10:00:00' WHERE `id` = 5;

-- ---------------------------------------------------------------------
-- Alberto: reserva cancelada al crear el "Cursillo de natación" el mar 1 (no cuenta para la penalización)
-- ---------------------------------------------------------------------
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`,
                       `status`, `cancelled_at`, `cancel_event_id`, `pass_refunded`) VALUES
    (240, '2026-12-03 10:00:00', 1, 124, 1, 10, 'CANCELLED', '2026-12-01 09:00:00', 100, TRUE);

-- =====================================================================
-- HU 36879: compensar cuando el club cancela. Bonos nuevos de 5 usos (10 €); usos que quedan = 5 - reservas
-- =====================================================================
INSERT INTO `payment` (`id`, `amount`, `created_at`) VALUES
    (5000, 10.00, '2026-11-30 10:00:00'),
    (5001, 10.00, '2026-11-30 10:00:00'),
    (5002, 10.00, '2026-11-30 10:00:00'),
    (5003, 10.00, '2026-11-30 10:00:00'),
    (5004, 10.00, '2026-11-30 10:00:00'),
    (5005, 10.00, '2026-11-30 10:00:00'),
    (5006, 10.00, '2026-11-30 10:00:00'),
    (5007, 10.00, '2026-11-30 10:00:00'),
    (5008, 10.00, '2026-11-30 10:00:00'),
    (5009, 10.00, '2026-11-30 10:00:00'),
    (5010, 10.00, '2026-11-30 10:00:00'),
    -- Alquileres ya pagados: 480 de alquiler + 500 de fianza
    (5100, 980.00, '2026-11-25 10:00:00'), (5101, 980.00, '2026-11-25 10:05:00');

INSERT INTO `pass` (`id`, `remaining_uses`, `price`, `bought_at`, `facility_type`, `client_id`, `payment_id`) VALUES
    (5000, 3, 10.00, '2026-11-30 10:00:00', 'OTHER', 10, 5000)  /* Alberto: dos reservas */,
    (5001, 4, 10.00, '2026-11-30 10:00:00', 'OTHER', 13, 5001)  /* Carmen */,
    (5002, 4, 10.00, '2026-11-30 10:00:00', 'OTHER', 11, 5002)  /* María */,
    (5003, 3, 10.00, '2026-11-30 10:00:00', 'OTHER', 5, 5003)  /* Iván: terminada y por la tarde */,
    (5004, 3, 10.00, '2026-11-30 10:00:00', 'OTHER', 8, 5004)  /* Rosa: terminada y por la tarde */,
    (5005, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 13, 5005)  /* Carmen */,
    (5006, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 16, 5006)  /* Lucía Vega */,
    (5007, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 14, 5007)  /* Lucas */,
    (5008, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 15, 5008)  /* Paula Iglesias */,
    (5009, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 8, 5009)  /* Rosa */,
    (5010, 4, 10.00, '2026-11-30 10:00:00', 'BASKETBALL', 7, 5010)  /* Mario */;

INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`,
                       `cancel_requested_at`) VALUES
    -- Pista Polideportiva: las cancela el curso
    (5000, '2026-12-02 11:00:00', 2, 5000, 12, 10, NULL),   -- mié 11-13: Alberto y Carmen, en curso
    (5001, '2026-12-02 11:00:00', 2, 5001, 12, 10, NULL),
    (5002, '2026-12-04 11:00:00', 1, 5000, 12, 10, NULL),   -- vie: Alberto y María
    (5003, '2026-12-04 11:00:00', 1, 5002, 12, 10, NULL),
    -- Pista Polideportiva: no las toca el curso
    (5004, '2026-12-02 09:00:00', 1, 5003, 12, 5, NULL),    -- ya terminada: Iván y Rosa
    (5005, '2026-12-02 09:00:00', 1, 5004, 12, 5, NULL),
    (5006, '2026-12-02 17:00:00', 1, 5003, 12, 5, NULL),    -- por la tarde: Iván y Rosa
    (5007, '2026-12-02 17:00:00', 1, 5004, 12, 5, NULL),
    -- Baloncesto: grupo en curso que cancela la reparación; Carmen ya había pedido cancelar
    (5010, '2026-12-02 11:00:00', 2, 5005, 14, 13, '2026-12-01 12:00:00'),
    (5011, '2026-12-02 11:00:00', 2, 5006, 14, 13, NULL),
    -- Baloncesto: grupo de la tarde, fuera del periodo de la reparación
    (5012, '2026-12-02 18:00:00', 1, 5007, 14, 14, NULL),
    (5013, '2026-12-02 18:00:00', 1, 5008, 14, 14, NULL),
    -- Baloncesto: grupo del jueves que pisa el alquiler a una empresa
    (5020, '2026-12-03 11:00:00', 2, 5009, 14, 8, NULL),
    (5021, '2026-12-03 11:00:00', 2, 5010, 14, 8, NULL);

-- Incidencias para abrir las órdenes de reparación
INSERT INTO `ticket` (`id`, `type`, `status`, `opened_on`, `closed_at`, `facility_id`, `assignee_id`) VALUES
    (5000, 'INCIDENT', 'ASSIGNED', '2026-12-01', NULL, 13, 26),
    (5001, 'INCIDENT', 'ASSIGNED', '2026-12-01', NULL, 14, 21);

INSERT INTO `ticket_event` (`id`, `type`, `from_status`, `to_status`, `comment`, `created_at`, `ticket_id`, `actor_id`,
                            `previous_assignee_id`, `new_assignee_id`, `pool_measurement_id`) VALUES
    (5000, 'CREATED', NULL, 'OPEN', 'Una portería está suelta.', '2026-12-01 09:00:00', 5000, 26, NULL, NULL, NULL),
    (5001, 'ASSIGNED', 'OPEN', 'ASSIGNED', NULL, '2026-12-01 09:00:00', 5000, NULL, NULL, 26, NULL),
    (5002, 'CREATED', NULL, 'OPEN', 'Una canasta tiene el tablero roto.', '2026-12-01 09:30:00', 5001, 21, NULL, NULL, NULL),
    (5003, 'ASSIGNED', 'OPEN', 'ASSIGNED', NULL, '2026-12-01 09:30:00', 5001, NULL, NULL, 21, NULL);

-- Alquileres del Campo de Fútbol Sala: el de hoy lo cancela la reparación y el del lunes 7 se mantiene
INSERT INTO `company` (`id`, `name`, `email`, `cif`, `created_at`) VALUES
    (5000, 'Torneos del Norte S.L.', 'torneos.norte@example.com', 'B33999111', '2026-11-25 10:00:00');

INSERT INTO `facility_rental` (`id`, `rental_date`, `facility_id`, `company_id`, `price`, `uses_charge`, `deposit`,
                               `status`, `payment_id`, `created_at`) VALUES
    (5000, '2026-12-02', 13, 5000, 480.00, 0.00, 500.00, 'ACTIVE', 5100, '2026-11-25 10:00:00'),
    (5001, '2026-12-07', 13, 5000, 480.00, 0.00, 500.00, 'ACTIVE', 5101, '2026-11-25 10:05:00');
