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
INSERT INTO `user` (id, nif, name, surname, email, role, active, team_id) VALUES
                                                                              (1, '12345678Z', 'Laura',  'García López',    'laura.garcia@example.com',    'ADMIN',    TRUE,  NULL),
                                                                              (2, '11111111H', 'Carlos', 'Martínez Ruiz',   'carlos.martinez@example.com', 'EMPLOYEE', TRUE,  1),
                                                                              (3, '22222222J', 'Marta',  'Sánchez Díaz',    'marta.sanchez@example.com',   'EMPLOYEE', TRUE,  1),
                                                                              (4, '33333333P', 'Javier', 'Fernández Gil',   'javier.fernandez@example.com','EMPLOYEE', TRUE,  2),
                                                                              (5, '44444444A', 'Lucía',  'Romero Vega',     'lucia.romero@example.com',    'EMPLOYEE', TRUE,  2),
                                                                              (6, '55555555K', 'Pablo',  'Navarro Ortiz',   'pablo.navarro@example.com',   'EMPLOYEE', TRUE,  3),
                                                                              (7, '66666666Q', 'Elena',  'Torres Molina',   'elena.torres@example.com',    'EMPLOYEE', TRUE,  3),
                                                                              (8, '77777777B', 'Sergio', 'Ramos Iglesias',  'sergio.ramos@example.com',    'USER',     FALSE, NULL),
                                                                              (9,  '88888888Y', 'Ana',    'Ruiz Pérez',      'ana.ruiz@example.com',        'EMPLOYEE', TRUE,  NULL),
                                                                              (10, '99999999R', 'Diego',  'López Sanz',      'diego.lopez@example.com',     'EMPLOYEE', TRUE,  NULL),
                                                                              (11, '10101010P', 'Raúl',   'Gómez Prieto',    'raul.gomez@example.com',      'EMPLOYEE', TRUE,  NULL),
                                                                              (12, '20202020K', 'Sofía',  'Díaz Herrero',    'sofia.diaz@example.com',      'EMPLOYEE', TRUE,  NULL),
                                                                              (13, '30303030V', 'Irene',  'Castro Muñoz',    'irene.castro@example.com',    'EMPLOYEE', TRUE,  NULL),
                                                                              (14, '40404040W', 'Nuria',  'Prieto Lara',     'nuria.prieto@example.com',    'EMPLOYEE', TRUE,  4),
                                                                              (15, '50505050X', 'Óscar',  'Vidal Campos',    'oscar.vidal@example.com',     'EMPLOYEE', TRUE,  4),
                                                                              (16, '60606060Y', 'Teresa', 'Molina Rey',      'teresa.molina@example.com',   'EMPLOYEE', TRUE,  4);

-- ---------------------------------------------------------------------
-- facility_type
-- ---------------------------------------------------------------------
INSERT INTO facility_type (name) VALUES ('POOL'), ('COURT'), ('GYM'), ('OTHER');

-- ---------------------------------------------------------------------
-- facility
-- ---------------------------------------------------------------------
INSERT INTO facility (id, name, type, team_id) VALUES
                                                   (1, 'Piscina Municipal Centro', 'POOL',  1),
                                                   (2, 'Piscina Cubierta Norte',   'POOL',  1),
                                                   (3, 'Piscina de Verano Sur',    'POOL',  2),
                                                   (4, 'Pabellón Polideportivo',   'OTHER', 2),
                                                   (5, 'Gimnasio Municipal',       'OTHER', NULL),
                                                   (6, 'Pistas de Pádel',          'OTHER', NULL),
                                                   (7, 'Recepción del Club',       'OTHER', 4);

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
                                                                                                       ( 1, 'FULL_TIME', CURDATE() - INTERVAL 3 YEAR,   CURDATE() + INTERVAL 1 YEAR,                   '08:00:00', 124,  1),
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

COMMIT;