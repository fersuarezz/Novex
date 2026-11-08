-- =====================================================================
-- Datos de ejemplo para la base de datos ips
-- Pensado para ejecutarse sobre las tablas recién creadas (vacas).
-- =====================================================================

START TRANSACTION;

-- ---------------------------------------------------------------------
-- team
-- ---------------------------------------------------------------------
INSERT INTO team (id, name) VALUES
                                (1, 'Mantenimiento Norte'),
                                (2, 'Mantenimiento Sur'),
                                (3, 'Socorristas'),
                                (4, 'Recepción');

-- ---------------------------------------------------------------------
-- user
-- ---------------------------------------------------------------------
INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'García López', 'laura.garcia@example.com', TRUE),
    (2, '11111111H', 'Carlos', 'Martínez Ruiz', 'carlos.martinez@example.com', TRUE),
    (3, '22222222J', 'Marta', 'Sánchez Díaz', 'marta.sanchez@example.com', TRUE),
    (4, '33333333P', 'Javier', 'Fernández Gil', 'javier.fernandez@example.com', TRUE),
    (5, '44444444A', 'Lucía', 'Romero Vega', 'lucia.romero@example.com', TRUE),
    (6, '55555555K', 'Pablo', 'Navarro Ortiz', 'pablo.navarro@example.com', TRUE),
    (7, '66666666Q', 'Elena', 'Torres Molina', 'elena.torres@example.com', TRUE),
    (8, '77777777B', 'Sergio', 'Ramos Iglesias', 'sergio.ramos@example.com', FALSE),
    (9, '88888888Y', 'Ana', 'Ruiz Pérez', 'ana.ruiz@example.com', TRUE),
    (10, '99999999R', 'Diego', 'López Sanz', 'diego.lopez@example.com', TRUE),
    (11, '10101010P', 'Raúl', 'Gómez Prieto', 'raul.gomez@example.com', TRUE),
    (12, '20202020K', 'Sofía', 'Díaz Herrero', 'sofia.diaz@example.com', TRUE),
    (13, '30303030V', 'Irene', 'Castro Muñoz', 'irene.castro@example.com', TRUE),
    (14, '40404040W', 'Nuria', 'Prieto Lara', 'nuria.prieto@example.com', TRUE),
    (15, '50505050X', 'Óscar', 'Vidal Campos', 'oscar.vidal@example.com', TRUE),
    (16, '60606060Y', 'Teresa', 'Molina Rey', 'teresa.molina@example.com', TRUE),
    (17, '70707070Z', 'Álvaro', 'Serrano Blanco', 'alvaro.serrano@example.com', TRUE),
    (18, '80808080S', 'Marina', 'Cortés Ibáñez', 'marina.cortes@example.com', TRUE),
    (19, '91919191T', 'Hugo', 'Peña Salas', 'hugo.pena@example.com', TRUE),
    (20, '92929292G', 'Claudia', 'Ferrer Nieto', 'claudia.ferrer@example.com', TRUE),
    (21, '93939393M', 'Iván', 'Crespo Duarte', 'ivan.crespo@example.com', TRUE),
    (22, '94949494F', 'Alba', 'Marín Gallego', 'alba.marin@example.com', TRUE),
    (23, '95959595F', 'Mario', 'Marín Gallego', 'mario.marin@example.com', TRUE),
    (24, '96969696V', 'Rosa', 'Pardo Esteban', 'rosa.pardo@example.com', TRUE),
    (25, '97979797G', 'Daniel', 'Soto Vera', 'daniel.soto@example.com', TRUE);

-- ---------------------------------------------------------------------
-- admin
-- ---------------------------------------------------------------------
INSERT INTO admin (id) VALUES
    (1);

-- ---------------------------------------------------------------------
-- employee
-- ---------------------------------------------------------------------
INSERT INTO employee (id, team_id, is_instructor) VALUES
    (2, 1, FALSE),
    (3, 1, FALSE),
    (4, 2, FALSE),
    (5, 2, FALSE),
    (6, 3, FALSE),
    (7, 3, FALSE),
    (9, NULL, FALSE),
    (10, NULL, FALSE),
    (11, NULL, FALSE),
    (12, NULL, FALSE),
    (13, NULL, FALSE),
    (14, 4, FALSE),
    (15, 4, FALSE),
    (16, 4, FALSE),
    (17, NULL, TRUE),
    (18, NULL, TRUE);

INSERT INTO family (id) VALUES
    (1);

-- ---------------------------------------------------------------------
-- client
-- ---------------------------------------------------------------------
-- La administradora (1) y una empleada (9) también son socias: tienen a la vez sus roles y el de cliente
INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (1, '1980-09-23', 'ES1121000418450200051336', NULL),
    (8, '1990-05-14', 'ES9121000418450200051332', NULL),
    (9, '1994-02-11', 'ES3321000418450200051337', NULL),
    (19, '1985-03-02', 'ES7921000813610123456789', NULL),
    (20, '2010-04-12', 'ES6621000418401234567891', NULL),
    (21, '1955-02-20', 'ES1720852066623456789011', NULL),
    (22, '1978-01-30', 'ES1000492352082414205416', 1),
    (23, '2012-06-15', 'ES4721000418450200051333', 1),
    (24, CURDATE() - INTERVAL 65 YEAR, 'ES2321000418450200051334', NULL),
    (25, CURDATE() - INTERVAL 18 YEAR, 'ES9921000418450200051335', NULL);

-- ---------------------------------------------------------------------
-- facility_type
-- ---------------------------------------------------------------------
-- book_type: en las INDIVIDUAL reserva cada socio, hasta llenar el aforo; en las COLLECTIVE un grupo, en
-- exclusiva, de entre el aforo mínimo y el aforo de la instalación; las NONE no se reservan (ni tienen bonos)
INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES
    ('COURT',      'COLLECTIVE', FALSE),
    ('FOOTBALL',   'COLLECTIVE', FALSE),
    ('GYM',        'INDIVIDUAL', FALSE),
    ('HALL',       'COLLECTIVE', FALSE),
    ('OTHER',      'NONE',       FALSE),
    ('POOL',       'INDIVIDUAL', TRUE);

-- ---------------------------------------------------------------------
-- facility
-- ---------------------------------------------------------------------
-- capacity es el aforo (máximo); min_capacity el aforo mínimo de una reserva en grupo (NULL: 2)
INSERT INTO facility (id, name, type, capacity, team_id, min_capacity) VALUES
    (1, 'Piscina Municipal Centro', 'POOL',       60,  1,    NULL),
    (2, 'Piscina Cubierta Norte',   'POOL',       40,  1,    NULL),
    (3, 'Piscina de Verano Sur',    'POOL',       80,  2,    NULL),
    (4, 'Pabellón Polideportivo',   'HALL',       100, 2,    NULL),
    (5, 'Gimnasio Municipal',       'GYM',        30,  NULL, NULL),
    (6, 'Pistas de Pádel',          'COURT',      4,   NULL, 2),
    (7, 'Recepción del Club',       'OTHER',      10,  4,    NULL),
    (8, 'Campo de Fútbol 7',        'FOOTBALL',   32,  NULL, 14);

-- ---------------------------------------------------------------------
-- workday
--   activeDays: L=64 M=32 X=16 J=8 V=4 S=2 (domingo = 1, no permitido)
--   124 = lunes a viernes | 62 = martes a sábado | 84 = L, X, V | 30 = X a S | 2 = sábado
--   Los empleados 9 a 12 no tienen equipo: juntos cubren de lunes a sábado de 07:00 a 22:00
--   (jornada completa = 8 h, media jornada = 4 h)
--   Fechas relativas a CURDATE(): todos los contratos están vigentes hoy y vencen dentro de un año
--   (el contrato 3 es un contrato anterior ya finalizado del empleado 3)
--   Equipo 4 (Recepción), para probar las ausencias: Nuria y Óscar trabajan de 08:00 a 16:00
--   y se cubren el uno al otro; Teresa trabaja de 14:00 a 22:00 y nadie cubre sus horas de 16 a 22.
-- ---------------------------------------------------------------------
INSERT INTO workday (id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id) VALUES
                                                                                                       ( 2, 'FULL_TIME', CURDATE() - INTERVAL 2 YEAR,   CURDATE() + INTERVAL 1 YEAR,                   '07:00:00', 124,  2),
                                                                                                       ( 3, 'PART_TIME', CURDATE() - INTERVAL 1 YEAR,   CURDATE() - INTERVAL 3 MONTH - INTERVAL 1 DAY, '09:00:00',  84,  3),
                                                                                                       ( 4, 'FULL_TIME', CURDATE() - INTERVAL 3 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '07:00:00', 124,  3),
                                                                                                       ( 5, 'FULL_TIME', CURDATE() - INTERVAL 18 MONTH, CURDATE() + INTERVAL 1 YEAR,                   '08:00:00',  62,  4),
                                                                                                       ( 6, 'FULL_TIME', CURDATE() - INTERVAL 1 YEAR,   CURDATE() + INTERVAL 1 YEAR,                   '14:00:00', 124,  5),
                                                                                                       ( 7, 'FULL_TIME', CURDATE() - INTERVAL 5 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '10:00:00',  62,  6),
                                                                                                       ( 8, 'PART_TIME', CURDATE() - INTERVAL 5 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '10:00:00',   2,  7),
                                                                                                       ( 9, 'FULL_TIME', CURDATE() - INTERVAL 9 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '07:00:00', 124,  9),
                                                                                                       (10, 'FULL_TIME', CURDATE() - INTERVAL 9 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '14:00:00', 124, 10),
                                                                                                       (11, 'FULL_TIME', CURDATE() - INTERVAL 6 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '07:00:00',  30, 11),
                                                                                                       (12, 'FULL_TIME', CURDATE() - INTERVAL 6 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '14:00:00',  30, 12),
                                                                                                       (13, 'PART_TIME', CURDATE() - INTERVAL 1 MONTH,  CURDATE() + INTERVAL 1 YEAR,                   '09:00:00', 124, 13),
                                                                                                       (14, 'FULL_TIME', '2026-01-01', '2027-01-31',         '08:00:00', 124, 14),
                                                                                                       (15, 'FULL_TIME', '2026-01-01', '2027-01-31',         '08:00:00', 124, 15),
                                                                                                       (16, 'FULL_TIME', '2026-01-01', '2027-01-31',         '14:00:00', 124, 16);


-- Entrenadores (sin equipo, no cubren instalaciones): 17 a media jornada de L, X, V; 18 de martes a sábado
INSERT INTO workday (id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id) VALUES
    (17, 'PART_TIME', CURDATE() - INTERVAL 1 YEAR, CURDATE() + INTERVAL 1 YEAR, '16:00:00',  84, 17),
    (18, 'FULL_TIME', CURDATE() - INTERVAL 1 YEAR, CURDATE() + INTERVAL 1 YEAR, '14:00:00',  62, 18);


-- ---------------------------------------------------------------------
-- absence_request
--   Todas son coherentes, como si se hubieran creado desde la aplicación.
--
--   Equipo Recepción (Nuria y Óscar de 08 a 16, Teresa de 14 a 22):
--   * Aprobar la 7 (Nuria, 16-20 nov) deniega automáticamente la 8 (Óscar, 18-19 nov):
--     se solapan y Óscar se quedaría sin cobertura. La 9 (Óscar, 30 nov-1 dic) no se toca.
--   * Rechazar la 7 no afecta a la 8: Nuria sigue trabajando y la 8 se puede aprobar después.
--   * A Nuria le quedan 2 días de vacaciones: pedir 3 o más se deniega por saldo.
--   * Si Nuria pide algo entre el 16 y el 20 de noviembre se deniega por solapamiento con la 7.
--   * Cualquier solicitud nueva de Teresa se deniega: nadie cubre sus horas de 16 a 22.
--   * Óscar puede cancelar la 9.
--   Resto: Irene (sin equipo) no necesita cobertura; Pablo (Socorristas) solo tiene a Elena,
--   que trabaja los sábados, así que entre semana nadie le cubre. Marta solo tiene a Carlos,
--   que ya no tiene contrato.
-- ---------------------------------------------------------------------
INSERT INTO absence_request (id, type, startDate, endDate, days, status, resolution_reason, requester_id, approver_id) VALUES
                                                                                               (1,  'VACATION', '2026-07-06', '2026-07-10', 5,  'APPROVED',  NULL,                               13, 1),
                                                                                               (2,  'PERSONAL', '2026-06-15', '2026-06-16', 2,  'APPROVED',  'Asuntos familiares',               13, 1),
                                                                                               (3,  'PERSONAL', '2026-10-09', '2026-10-09', 1,  'REJECTED',  'absencerequest.noCoverage',        3,  NULL),
                                                                                               (4,  'VACATION', '2026-05-04', '2026-05-08', 5,  'CANCELLED', NULL,                               13, NULL),
                                                                                               (5,  'VACATION', '2026-10-20', '2026-10-23', 4,  'REJECTED',  'absencerequest.noCoverage',        6,  NULL),
                                                                                               (6,  'VACATION', '2026-09-07', '2026-09-11', 5,  'APPROVED',  'Semana sin eventos en el club',    14, 1),
                                                                                               (7,  'VACATION', '2026-11-16', '2026-11-20', 5,  'PENDING',   NULL,                               14, NULL),
                                                                                               (8,  'VACATION', '2026-11-18', '2026-11-19', 2,  'PENDING',   NULL,                               15, NULL),
                                                                                               (9,  'PERSONAL', '2026-11-30', '2026-12-01', 2,  'PENDING',   NULL,                               15, NULL),
                                                                                               (10, 'VACATION', '2026-12-14', '2026-12-18', 5,  'APPROVED',  NULL,                               15, 1),
                                                                                               (11, 'PERSONAL', '2026-12-16', '2026-12-16', 1,  'REJECTED',  'absencerequest.noCoverage',        14, NULL),
                                                                                               (12, 'PERSONAL', '2026-10-02', '2026-10-02', 1,  'CANCELLED', NULL,                               15, NULL),
                                                                                               (13, 'VACATION', '2026-10-26', '2026-10-30', 5,  'REJECTED',  'absencerequest.noCoverage',        16, NULL),
                                                                                               (14, 'VACATION', '2026-08-17', '2026-08-21', 5,  'REJECTED',  'Coincide con el torneo de verano', 15, 1),
                                                                                               (15, 'VACATION', '2026-03-02', '2026-03-13', 10, 'APPROVED',  NULL,                               14, 1);

-- ---------------------------------------------------------------------
-- pool_measurement
--   La 1 (pH alto, cloro bajo) y la 4 (cloro alto) originan incidencias.
-- ---------------------------------------------------------------------
INSERT INTO pool_measurement
(id, ph, free_chlorine, alcalinity, cyanuric_acid, calcium_hardness, measured_at, facility_id, user_id) VALUES
                                                                                                            (1, 8.10, 0.30, 110.00, 40.00, 250.00, '2026-09-21 09:00:00', 1, 6),
                                                                                                            (2, 7.40, 1.20, 105.00, 40.00, 250.00, '2026-09-22 10:00:00', 1, 2),
                                                                                                            (3, 7.30, 1.10,  98.00, 35.00, 220.00, '2026-09-30 08:30:00', 2, 3),
                                                                                                            (4, 7.30, 3.80,  95.00, 35.00, 220.00, '2026-10-01 08:30:00', 2, 2),
                                                                                                            (5, 7.50, 1.00, 120.00, 50.00, 300.00, '2026-09-30 09:00:00', 3, 5);

-- ---------------------------------------------------------------------
-- ticket
-- ---------------------------------------------------------------------
INSERT INTO ticket (id, type, status, opened_on, closed_at, facility_id, assignee_id) VALUES
                                                                                          (1, 'WATER_QUALITY', 'CLOSED',           '2026-09-21', '2026-09-22 10:30:00', 1, 2),
                                                                                          (2, 'INCIDENT',      'ASSIGNED',         '2026-09-28', NULL,                  4, 4),
                                                                                          (3, 'MAINTENANCE',   'PENDING_RESPONSE', '2026-09-29', NULL,                  3, 5),
                                                                                          (4, 'WATER_QUALITY', 'ASSIGNED',         '2026-10-01', NULL,                  2, 3),
                                                                                          (5, 'INCIDENT',      'ASSIGNED',         '2026-10-02', NULL,                  2, 3);

-- ---------------------------------------------------------------------
-- ticket_event
--   actor_id NULL = acción automática del sistema (asignación)
-- ---------------------------------------------------------------------
INSERT INTO ticket_event
(id, type, from_status, to_status, comment, created_at, ticket_id, actor_id, previous_assignee_id, new_assignee_id, pool_measurement_id) VALUES
    -- Ticket 1: calidad del agua en Piscina Municipal Centro (cerrado)
    ( 1, 'CREATED',        NULL,       'OPEN',
      'pH en 8,1 y cloro libre en 0,3 mg/l en el vaso principal. Agua algo turbia.',
      '2026-09-21 09:15:00', 1, 6,    NULL, NULL, 1),
    ( 2, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-21 09:15:01', 1, NULL, NULL, 2,    NULL),
    ( 3, 'COMMENTED',      NULL,       NULL,
      'Añadido reductor de pH y cloro de choque. Mañana repito la medición.',
      '2026-09-21 12:40:00', 1, 2,    NULL, NULL, NULL),
    ( 4, 'COMMENTED',      'ASSIGNED', 'ASSIGNED',
      'Valores dentro de rango en la medición de hoy.',
      '2026-09-22 10:30:00', 1, 2,    NULL, NULL, NULL),
    (15, 'CLOSED',         'ASSIGNED', 'CLOSED',           NULL, '2026-09-22 10:30:00', 1, 2,    NULL, NULL, NULL),
    -- Ticket 2: incidencia en el Pabellón Polideportivo
    ( 5, 'CREATED',        NULL,       'OPEN',
      'Una de las canastas de la pista central tiene el aro suelto.',
      '2026-09-28 17:05:00', 2, 7,    NULL, NULL, NULL),
    ( 6, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-28 17:05:01', 2, NULL, NULL, 4,    NULL),
    -- Ticket 3: mantenimiento en Piscina de Verano Sur (pendiente de respuesta)
    ( 7, 'CREATED',        NULL,       'OPEN',
      'La bomba hace un ruido metálico al arrancar y pierde algo de agua.',
      '2026-09-29 08:20:00', 3, 4,    NULL, NULL, NULL),
    ( 8, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-29 08:20:01', 3, NULL, NULL, 5,    NULL),
    ( 9, 'STATUS_CHANGED', 'ASSIGNED', 'PENDING_RESPONSE',
      '¿El ruido es en la bomba principal o en la de la depuradora?',
      '2026-09-30 11:00:00', 3, 5,    NULL, NULL, NULL),
    -- Ticket 4: calidad del agua en Piscina Cubierta Norte (con un segundo reporte fusionado)
    (10, 'CREATED',        NULL,       'OPEN',
      'Cloro libre en 3,8 mg/l, por encima del máximo permitido.',
      '2026-10-01 08:45:00', 4, 2,    NULL, NULL, 4),
    (11, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-10-01 08:45:01', 4, NULL, NULL, 3,    NULL),
    (12, 'REPORTED',       NULL,       NULL,
      'Varios usuarios se quejan de picor de ojos y fuerte olor a cloro.',
      '2026-10-01 13:10:00', 4, 6,    NULL, NULL, NULL),
    -- Ticket 5: incidencia en Piscina Cubierta Norte
    (13, 'CREATED',        NULL,       'OPEN',
      'Una de las duchas del vestuario femenino no tiene agua caliente.',
      '2026-10-02 09:00:00', 5, 6,    NULL, NULL, NULL),
    (14, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-10-02 09:00:01', 5, NULL, NULL, 3,    NULL);

-- ---------------------------------------------------------------------
-- event (cursos)
--   active_days: mismo mapa de bits que workday (L=64 M=32 X=16 J=8 V=4 S=2)
--   1: en curso, L, X y V a las 17:00 en la Piscina Cubierta Norte (aforo 40) con solo 2 plazas:
--      llena y con lista de espera
--   2: empieza dentro de una semana, M y J a las 19:00 en las Pistas de Pádel (aforo 8) con 4 plazas
--   3: ya finalizado, sábados a las 15:00 en el Gimnasio
-- ---------------------------------------------------------------------
INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id, instructor_id) VALUES
    (1, 'Natación iniciación', 'COURSE', CURDATE() - INTERVAL 1 MONTH, CURDATE() + INTERVAL 2 MONTH, '17:00:00', 60, 84, 2, 2, 17),
    (2, 'Pádel adultos',       'COURSE', CURDATE() + INTERVAL 7 DAY,   CURDATE() + INTERVAL 3 MONTH, '19:00:00', 90, 40, 4, 6, 18),
    (3, 'Pilates',             'COURSE', CURDATE() - INTERVAL 3 MONTH, CURDATE() - INTERVAL 7 DAY,   '15:00:00', 60,  2, 20, 5, 18);

-- ---------------------------------------------------------------------
-- event_subscription
--   En el curso 1 (2 plazas) la lista de espera sigue el orden de created_at: 20 y luego 21.
--   Si 8 o 19 se dan de baja, entra automáticamente el 20.
--   La 5 es una baja: Alba se dio de baja y podría volver a inscribirse.
-- ---------------------------------------------------------------------
INSERT INTO event_subscription (id, status, created_at, cancelled_at, event_id, client_id) VALUES
    (1, 'ACTIVE',    NOW() - INTERVAL 25 DAY, NULL,                    1, 8),
    (2, 'ACTIVE',    NOW() - INTERVAL 24 DAY, NULL,                    1, 19),
    (3, 'WAITLIST',  NOW() - INTERVAL 10 DAY, NULL,                    1, 20),
    (4, 'WAITLIST',  NOW() - INTERVAL 3 DAY,  NULL,                    1, 21),
    (5, 'CANCELLED', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 15 DAY, 1, 22),
    (6, 'ACTIVE',    NOW() - INTERVAL 2 DAY,  NULL,                    2, 8),
    (7, 'ACTIVE',    NOW() - INTERVAL 1 DAY,  NULL,                    2, 20),
    (8, 'ACTIVE',    NOW() - INTERVAL 80 DAY, NULL,                    3, 19);

-- ---------------------------------------------------------------------
-- payment / pass / booking
--   Cada bono tiene remaining_uses usos para su tipo de instalación; cada reserva gasta uno.
--   * Hugo (19) tiene un bono de pista agotado (2) y otro con usos (4); Claudia (20) también tiene
--     bono de pista: pueden reservar juntos las Pistas de Pádel (uso colectivo). Iván (21) no tiene
--     bono de pista: si se le añade al grupo, nadie reserva.
--   * Hugo tiene además bonos de piscina y gimnasio; Alba (22) de piscina (uso individual).
--   * Hugo tiene una reserva del gimnasio dentro de dos días a las 10:00 (gastó un uso del bono 5):
--     no puede volver a reservarlo hasta 24 horas después.
-- ---------------------------------------------------------------------
INSERT INTO payment (id, amount, created_at) VALUES
    (1, 22.40, NOW() - INTERVAL 30 DAY),
    (2, 10.00, NOW() - INTERVAL 2 DAY),
    (3, 20.00, NOW() - INTERVAL 3 DAY),
    (4, 10.00, NOW() - INTERVAL 2 DAY),
    (5, 10.00, NOW() - INTERVAL 2 DAY),
    (6, 10.00, NOW() - INTERVAL 1 DAY),
    (7, 28.00, NOW() - INTERVAL 5 DAY),
    (8, 10.00, NOW() - INTERVAL 4 DAY);

-- Pago 1: bono de 10 usos de piscina (18 €) y de 5 de pista (10 €), con un 20 % por pack -> 22,40 €
INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES
    (1, 3, 18.00, NOW() - INTERVAL 30 DAY, 'POOL',  19, 1),
    (2, 0, 10.00, NOW() - INTERVAL 30 DAY, 'COURT', 19, 1),
    (3, 5, 10.00, NOW() - INTERVAL 2 DAY,  'POOL',  19, 2),
    (4, 5, 10.00, NOW() - INTERVAL 3 DAY,  'COURT', 19, 3),
    (5, 4, 10.00, NOW() - INTERVAL 3 DAY,  'GYM',   19, 3),
    (6, 5, 10.00, NOW() - INTERVAL 2 DAY,  'COURT', 20, 4),
    (7, 5, 10.00, NOW() - INTERVAL 2 DAY,  'GYM',   21, 5),
    (8, 5, 10.00, NOW() - INTERVAL 1 DAY,  'POOL',  22, 6),
    (9, 5, 18.00, NOW() - INTERVAL 5 DAY,  'GYM',   1,  7),
    (10, 5, 10.00, NOW() - INTERVAL 5 DAY, 'COURT', 1,  7),
    (11, 5, 10.00, NOW() - INTERVAL 4 DAY, 'POOL',  9,  8);

INSERT INTO booking (id, reserved_at, pass_id, facility_id, booked_by) VALUES
    (1, CURDATE() + INTERVAL 2 DAY + INTERVAL 10 HOUR, 5, 5, 19);

-- ---------------------------------------------------------------------
-- Casos de prueba de recibos
--   Fechas relativas a CURDATE(), con la misma cuota que invoice.monthly-fee (30,00).
--   1. Clientes de entidades distintas: Lucía (0049) y Mateo (0182) tienen ya un recibo generado de este
--      mes. Al exportar, marcar el de una bloquea el de la otra; cada uno va en su lote.
--   2. Cuota retrasada: Paula recibió el recibo del mes pasado el día 10 y el día 15 se apuntó a Spinning.
--      Aparece como no generado con 3 líneas (90,00): Yoga de este mes, cuota retroactiva de Spinning
--      del mes pasado y Spinning de este mes.
--   3. Todo correcto: Daniel tiene cobrado el mes pasado. Aparece como no generado solo con Yoga de
--      este mes (30,00); una vez generado ya no tiene cuotas pendientes.
--   Paula y Daniel son de la entidad 1465: el lote 1 es el que el banco cobró el mes pasado.
-- ---------------------------------------------------------------------
INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (26, '15151515N', 'Lucía', 'Vega Ortiz', 'lucia.vega@example.com', TRUE),
    (27, '16161616E', 'Mateo', 'Rubio Santos', 'mateo.rubio@example.com', TRUE),
    (28, '17171717D', 'Paula', 'Núñez Arias', 'paula.nunez@example.com', TRUE),
    (29, '98989898Z', 'Daniel', 'Ríos Campos', 'daniel.rios@example.com', TRUE);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (26, '1994-02-11', 'ES6000491500051234567892', NULL),
    (27, '1988-09-27', 'ES5601822370410201504321', NULL),
    (28, '1996-06-05', 'ES8014650100911000000011', NULL),
    (29, '1983-12-19', 'ES1214650100921000000022', NULL);

-- Yoga: X y V (16 + 4); Spinning: M y J (32 + 8); ambos a las 16:00 en el Pabellón con Marina
INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id, instructor_id) VALUES
    (4, 'Yoga',     'COURSE', DATE_FORMAT(CURDATE() - INTERVAL 2 MONTH, '%Y-%m-01'), CURDATE() + INTERVAL 3 MONTH, '16:00:00', 60, 20, 20, 4, 18),
    (5, 'Spinning', 'COURSE', DATE_FORMAT(CURDATE() - INTERVAL 2 MONTH, '%Y-%m-01'), CURDATE() + INTERVAL 3 MONTH, '16:00:00', 60, 40, 20, 4, 18);

INSERT INTO event_subscription (id, status, created_at, cancelled_at, event_id, client_id) VALUES
    (9,  'ACTIVE', DATE_FORMAT(CURDATE(), '%Y-%m-01 09:00:00'),                       NULL, 4, 26),
    (10, 'ACTIVE', DATE_FORMAT(CURDATE(), '%Y-%m-01 09:00:00'),                       NULL, 4, 27),
    (11, 'ACTIVE', DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-02 09:00:00'),    NULL, 4, 28),
    (12, 'ACTIVE', DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-15 09:00:00'),    NULL, 5, 28),
    (13, 'ACTIVE', DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-02 09:00:00'),    NULL, 4, 29);

INSERT INTO receipt_batch (id, created_at, bank_code) VALUES
    (1, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-11 09:00:00'), '1465');

INSERT INTO intake (id, date, bank, receipt_batch_id) VALUES
    (1, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-20'), '1465', 1);

INSERT INTO receipt (id, created_at, client_id, receipt_batch_id, status) VALUES
    (1, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-10 09:00:00'), 28, 1,    'COLLECTED'),
    (2, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-10 09:00:00'), 29, 1,    'COLLECTED'),
    (3, DATE_FORMAT(CURDATE(), '%Y-%m-01 09:00:00'),                    26, NULL, 'GENERATED'),
    (4, DATE_FORMAT(CURDATE(), '%Y-%m-01 09:00:00'),                    27, NULL, 'GENERATED');

INSERT INTO invoice (id, issue_date, value_date, period, concept, amount, activeDays, client_id, event_id, receipt_id, rejected_intake_id) VALUES
    (1, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-10'), DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-01'), DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-01'),
        CONCAT('Yoga - ', DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%M %Y', 'es_ES')), 30.00, 20, 28, 4, 1, NULL),
    (2, DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-10'), DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-01'), DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-01'),
        CONCAT('Yoga - ', DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%M %Y', 'es_ES')), 30.00, 20, 29, 4, 2, NULL),
    (3, DATE_FORMAT(CURDATE(), '%Y-%m-01'), DATE_FORMAT(CURDATE(), '%Y-%m-01'), DATE_FORMAT(CURDATE(), '%Y-%m-01'),
        CONCAT('Yoga - ', DATE_FORMAT(CURDATE(), '%M %Y', 'es_ES')), 30.00, 20, 26, 4, 3, NULL),
    (4, DATE_FORMAT(CURDATE(), '%Y-%m-01'), DATE_FORMAT(CURDATE(), '%Y-%m-01'), DATE_FORMAT(CURDATE(), '%Y-%m-01'),
        CONCAT('Yoga - ', DATE_FORMAT(CURDATE(), '%M %Y', 'es_ES')), 30.00, 20, 27, 4, 4, NULL);

COMMIT;