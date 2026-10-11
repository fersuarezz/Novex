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
                                (3, 'Socorristas');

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
                                                                              (13, '30303030V', 'Irene',  'Castro Muñoz',    'irene.castro@example.com',    'EMPLOYEE', TRUE,  NULL);

-- ---------------------------------------------------------------------
-- facility
-- ---------------------------------------------------------------------
INSERT INTO facility (id, name, type, team_id) VALUES
                                                   (1, 'Piscina Municipal Centro', 'POOL',  1),
                                                   (2, 'Piscina Cubierta Norte',   'POOL',  1),
                                                   (3, 'Piscina de Verano Sur',    'POOL',  2),
                                                   (4, 'Pabellón Polideportivo',   'OTHER', 2),
                                                   (5, 'Gimnasio Municipal',       'OTHER', NULL),
                                                   (6, 'Pistas de Pádel',          'OTHER', NULL);

-- ---------------------------------------------------------------------
-- workday
--   activeDays: L=64 M=32 X=16 J=8 V=4 S=2 (domingo = 1, no permitido)
--   124 = lunes a viernes | 62 = martes a sábado | 84 = L, X, V | 30 = X a S | 2 = sábado
--   Los empleados 9 a 12 no tienen equipo: juntos cubren de lunes a sábado de 07:00 a 22:00
--   (jornada completa = 8 h, media jornada = 4 h)
-- ---------------------------------------------------------------------
INSERT INTO workday (id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id) VALUES
                                                                                                       (1, 'FULL_TIME', '2023-01-09', '2024-02-09',         '08:00:00', 124, 1),
                                                                                                       (2, 'FULL_TIME', '2024-03-01', '2025-03-01',         '07:00:00', 124, 2),
                                                                                                       (3, 'PART_TIME', '2025-06-01', '2025-12-31', '09:00:00',  84, 3),
                                                                                                       (4, 'FULL_TIME', '2026-01-01', '2026-12-31',         '07:00:00', 124, 3),
                                                                                                       (5, 'FULL_TIME', '2024-09-16', '2025-09-16',         '08:00:00',  62, 4),
                                                                                                       (6, 'FULL_TIME', '2025-02-03', '2025-02-03',         '14:00:00', 124, 5),
                                                                                                       (7, 'FULL_TIME', '2026-05-15', '2026-10-31', '10:00:00',  62, 6),
                                                                                                       (8, 'PART_TIME', '2026-05-15', '2026-10-31', '10:00:00',   2, 7),
                                                                                                       ( 9, 'FULL_TIME', '2025-01-07', '2025-12-31',         '07:00:00', 124, 9),
                                                                                                       (10, 'FULL_TIME', '2025-01-07', '2025-12-31',         '14:00:00', 124, 10),
                                                                                                       (11, 'FULL_TIME', '2025-04-01', '2025-09-30',         '07:00:00',  30, 11),
                                                                                                       (12, 'FULL_TIME', '2025-04-01', '2025-09-30',         '14:00:00',  30, 12),
                                                                                                       (13, 'PART_TIME', '2026-02-01', '2026-07-31',         '09:00:00', 124, 13);

-- ---------------------------------------------------------------------
-- absence_request
-- ---------------------------------------------------------------------
INSERT INTO absence_request (id, type, startDate, days, status, requester_id, approver_id) VALUES
                                                                                               (1, 'VACATION', '2026-08-03', 10, 'APPROVED',  2, 1),
                                                                                               (2, 'PERSONAL', '2026-09-15',  2, 'APPROVED',  5, 1),
                                                                                               (3, 'PERSONAL', '2026-10-09',  1, 'PENDING',   3, NULL),
                                                                                               (4, 'VACATION', '2026-11-02',  5, 'CANCELLED', 6, NULL),
                                                                                               (5, 'VACATION', '2026-12-21',  8, 'REJECTED',  4, 1);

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
                                                                                          (5, 'INCIDENT',      'OPEN',             '2026-10-02', NULL,                  5, NULL);

-- ---------------------------------------------------------------------
-- ticket_event
--   actor_id NULL = acción automática del sistema (asignación)
-- ---------------------------------------------------------------------
INSERT INTO ticket_event
(id, type, from_status, to_status, comment, created_at, ticket_id, actor_id, previous_assignee_id, new_assignee_id) VALUES
                                                                                                                        -- Ticket 1: calidad del agua en Piscina Municipal Centro (cerrado)
                                                                                                                        ( 1, 'CREATED',        NULL,       'OPEN',             NULL, '2026-09-21 09:15:00', 1, 6,    NULL, NULL),
                                                                                                                        ( 2, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-21 09:15:01', 1, NULL, NULL, 2),
                                                                                                                        ( 3, 'COMMENTED',      NULL,       NULL,
                                                                                                                          'Añadido reductor de pH y cloro de choque. Mañana repito la medición.',
                                                                                                                          '2026-09-21 12:40:00', 1, 2,    NULL, NULL),
                                                                                                                        ( 4, 'STATUS_CHANGED', 'ASSIGNED', 'CLOSED',
                                                                                                                          'Valores dentro de rango en la medición de hoy.',       '2026-09-22 10:30:00', 1, 2,    NULL, NULL),
                                                                                                                        -- Ticket 2: incidencia en el Pabellón Polideportivo
                                                                                                                        ( 5, 'CREATED',        NULL,       'OPEN',             NULL, '2026-09-28 17:05:00', 2, 7,    NULL, NULL),
                                                                                                                        ( 6, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-28 17:05:01', 2, NULL, NULL, 4),
                                                                                                                        -- Ticket 3: mantenimiento en Piscina de Verano Sur (pendiente de respuesta)
                                                                                                                        ( 7, 'CREATED',        NULL,       'OPEN',             NULL, '2026-09-29 08:20:00', 3, 4,    NULL, NULL),
                                                                                                                        ( 8, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-09-29 08:20:01', 3, NULL, NULL, 5),
                                                                                                                        ( 9, 'STATUS_CHANGED', 'ASSIGNED', 'PENDING_RESPONSE',
                                                                                                                          '¿El ruido es en la bomba principal o en la de la depuradora?',
                                                                                                                          '2026-09-30 11:00:00', 3, 5,    NULL, NULL),
                                                                                                                        -- Ticket 4: calidad del agua en Piscina Cubierta Norte (con un segundo reporte fusionado)
                                                                                                                        (10, 'CREATED',        NULL,       'OPEN',             NULL, '2026-10-01 08:45:00', 4, 2,    NULL, NULL),
                                                                                                                        (11, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL, '2026-10-01 08:45:01', 4, NULL, NULL, 3),
                                                                                                                        (12, 'REPORTED',       NULL,       NULL,               NULL, '2026-10-01 13:10:00', 4, 6,    NULL, NULL),
                                                                                                                        -- Ticket 5: incidencia en el Gimnasio Municipal (sin equipo, sigue abierta)
                                                                                                                        (13, 'CREATED',        NULL,       'OPEN',             NULL, '2026-10-02 09:00:00', 5, 6,    NULL, NULL);

-- ---------------------------------------------------------------------
-- ticket_report
-- ---------------------------------------------------------------------
INSERT INTO ticket_report
(id, description, created_at, ticket_id, reporter_id, ticket_event_id, pool_measurement_id) VALUES
                                                                                                (1, 'pH en 8,1 y cloro libre en 0,3 mg/l en el vaso principal. Agua algo turbia.',
                                                                                                 '2026-09-21 09:15:00', 1, 6,  1, 1),
                                                                                                (2, 'Una de las canastas de la pista central tiene el aro suelto.',
                                                                                                 '2026-09-28 17:05:00', 2, 7,  5, NULL),
                                                                                                (3, 'La bomba hace un ruido metálico al arrancar y pierde algo de agua.',
                                                                                                 '2026-09-29 08:20:00', 3, 4,  7, NULL),
                                                                                                (4, 'Cloro libre en 3,8 mg/l, por encima del máximo permitido.',
                                                                                                 '2026-10-01 08:45:00', 4, 2, 10, 4),
                                                                                                (5, 'Varios usuarios se quejan de picor de ojos y fuerte olor a cloro.',
                                                                                                 '2026-10-01 13:10:00', 4, 6, 12, NULL),
                                                                                                (6, 'La cinta de correr número 3 se para sola a los pocos minutos.',
                                                                                                 '2026-10-02 09:00:00', 5, 6, 13, NULL);

COMMIT;