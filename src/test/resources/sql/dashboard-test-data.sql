-- Datos del dashboard. Los tests consultan octubre de 2026 (del 1 al 31, ambos incluidos);
-- cada tabla tiene filas justo dentro y justo fuera de ese rango.

INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (2, '11111111H', 'Carlos', 'Martinez Ruiz', 'carlos@example.com', TRUE),
    (4, '33333333P', 'Carla', 'Soto Mora', 'carla@example.com', TRUE),
    (5, '44444444A', 'Dario', 'Lara Cano', 'dario@example.com', TRUE),
    (6, '55555555K', 'Elisa', 'Rey Sanz', 'elisa@example.com', TRUE),
    (7, '66666666Q', 'Fabio', 'Gil Pardo', 'fabio@example.com', FALSE);

INSERT INTO admin (id) VALUES
    (1);

INSERT INTO employee (id, team_id, is_instructor) VALUES
    (2, NULL, FALSE);

-- Socios: 4, 5 y 6 activos; 7 dado de baja
INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (4, '1990-05-14', 'ES9121000418450200051332', NULL),
    (5, '1985-03-02', 'ES7921000813610123456789', NULL),
    (6, '1992-11-23', 'ES6621000418401234567891', NULL),
    (7, '2000-07-09', 'ES1720852066623456789011', NULL);

-- TENNIS no tiene instalaciones ni ventas
INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES
    ('OTHER',  'NONE', FALSE),
    ('POOL',   'NONE', TRUE),
    ('TENNIS', 'NONE', FALSE);

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (1, 'Piscina Cubierta', 'POOL',  40, NULL),
    (2, 'Pistas de Padel',  'OTHER', 8,  NULL),
    (3, 'Gimnasio',         'OTHER', 30, NULL);

-- ---------------------------------------------------------------------
-- Incidencias
--   Estado actual: 1 (OPEN), 4 (ASSIGNED, se abrió en septiembre y también cuenta) y 2, 3, 5, 6 (CLOSED).
--   Cerradas en octubre: 2 (506 h, el día 31), 3 (2 h) y 6 (6 h, sin eventos: cuenta desde opened_on).
--   La 5 se cerró el 1 de noviembre.
-- ---------------------------------------------------------------------
INSERT INTO ticket (id, type, status, opened_on, closed_at, facility_id, assignee_id) VALUES
    (1, 'INCIDENT',      'OPEN',     '2026-10-05', NULL,                  1, NULL),
    (2, 'MAINTENANCE',   'CLOSED',   '2026-10-10', '2026-10-31 10:00:00', 2, 2),
    (3, 'INCIDENT',      'CLOSED',   '2026-10-20', '2026-10-20 12:00:00', 1, 2),
    (4, 'INCIDENT',      'ASSIGNED', '2026-09-30', NULL,                  1, 2),
    (5, 'WATER_QUALITY', 'CLOSED',   '2026-10-31', '2026-11-01 09:00:00', 1, 2),
    (6, 'MAINTENANCE',   'CLOSED',   '2026-10-02', '2026-10-02 06:00:00', 3, 2);

INSERT INTO ticket_event (id, type, from_status, to_status, created_at, ticket_id) VALUES
    (1, 'CREATED', NULL,       'OPEN',   '2026-10-05 09:00:00', 1),
    (2, 'CREATED', NULL,       'OPEN',   '2026-10-10 08:00:00', 2),
    (3, 'CLOSED',  'ASSIGNED', 'CLOSED', '2026-10-31 10:00:00', 2),
    (4, 'CREATED', NULL,       'OPEN',   '2026-10-20 10:00:00', 3),
    (5, 'CREATED', NULL,       'OPEN',   '2026-09-30 18:00:00', 4),
    (6, 'CREATED', NULL,       'OPEN',   '2026-10-31 09:00:00', 5);

-- ---------------------------------------------------------------------
-- Bonos: cada pass es un uso y cada payment una compra
--   Pago 1 (octubre): 90 € por 2 usos POOL y 1 OTHER  -> 60 € POOL, 30 € OTHER
--   Pago 2 (31 oct, 23:30): 40 € por 4 usos OTHER
--   Pago 3 (1 nov) y pago 4 (30 sep, 23:59:59) quedan fuera
-- ---------------------------------------------------------------------
INSERT INTO payment (id, amount, created_at) VALUES
    (1,  90.00, '2026-10-03 10:00:00'),
    (2,  40.00, '2026-10-31 23:30:00'),
    (3, 100.00, '2026-11-01 00:00:00'),
    (4,  10.00, '2026-09-30 23:59:59');

INSERT INTO `pass` (id, used, bought_at, facility_type, client_id, payment_id) VALUES
    (1,  TRUE,  '2026-10-03 10:00:00', 'POOL',  4, 1),
    (2,  TRUE,  '2026-10-03 10:00:00', 'POOL',  4, 1),
    (3,  FALSE, '2026-10-03 10:00:00', 'OTHER', 4, 1),
    (4,  TRUE,  '2026-10-31 23:30:00', 'OTHER', 5, 2),
    (5,  FALSE, '2026-10-31 23:30:00', 'OTHER', 5, 2),
    (6,  FALSE, '2026-10-31 23:30:00', 'OTHER', 5, 2),
    (7,  FALSE, '2026-10-31 23:30:00', 'OTHER', 5, 2),
    (8,  TRUE,  '2026-11-01 00:00:00', 'POOL',  6, 3),
    (9,  FALSE, '2026-11-01 00:00:00', 'POOL',  6, 3),
    (10, FALSE, '2026-09-30 23:59:59', 'POOL',  6, 4);

-- Reservas en octubre: 2 en la piscina (una el día 31) y 1 en el pádel; la del 1 de noviembre queda fuera
INSERT INTO booking (id, reserved_at, pass_id, facility_id) VALUES
    (1, '2026-10-05 10:00:00', 1, 1),
    (2, '2026-10-31 20:00:00', 2, 1),
    (3, '2026-10-15 10:00:00', 4, 2),
    (4, '2026-11-01 10:00:00', 8, 1);

-- ---------------------------------------------------------------------
-- Cursos
--   1 (piscina) y 2 (pádel) se imparten en octubre; 3 terminó en septiembre; 4 es una competición
-- ---------------------------------------------------------------------
INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id, instructor_id) VALUES
    (1, 'Natacion', 'COURSE',      '2026-09-15', '2026-12-15', '17:00:00', 60, 84, 10, 1, NULL),
    (2, 'Padel',    'COURSE',      '2026-10-20', '2026-11-30', '19:00:00', 90, 40, 4,  2, NULL),
    (3, 'Pilates',  'COURSE',      '2026-06-01', '2026-09-30', '15:00:00', 60, 2,  5,  3, NULL),
    (4, 'Torneo',   'COMPETITION', '2026-10-10', '2026-10-10', '10:00:00', 120, 2, 8,  2, NULL);

-- Nuevas en octubre: 2, 3 y 4. La 5 se canceló, la 7 es de la competición y la 1 y la 6 son anteriores
INSERT INTO event_subscription (id, status, created_at, cancelled_at, event_id, client_id) VALUES
    (1, 'ACTIVE',    '2026-09-20 10:00:00', NULL,                  1, 4),
    (2, 'ACTIVE',    '2026-10-02 10:00:00', NULL,                  1, 5),
    (3, 'WAITLIST',  '2026-10-03 10:00:00', NULL,                  1, 6),
    (4, 'ACTIVE',    '2026-10-25 10:00:00', NULL,                  2, 4),
    (5, 'CANCELLED', '2026-10-26 10:00:00', '2026-10-27 10:00:00', 2, 5),
    (6, 'ACTIVE',    '2026-06-01 10:00:00', NULL,                  3, 6),
    (7, 'ACTIVE',    '2026-10-05 10:00:00', NULL,                  4, 4);

INSERT INTO receipt_batch (id, created_at) VALUES
    (1, '2026-10-01 08:00:00');

INSERT INTO intake (id, date, bank, receipt_batch_id) VALUES
    (1, '2026-10-20', 'Banco de prueba', 1);

-- Recibos con fecha de valor en octubre: 1, 2 (día 31) y 6 -> 85,50 €. La 3 la devolvió el banco,
-- la 4 es de noviembre y la 5 es de la competición
INSERT INTO invoice (id, issue_date, value_date, concept, amount, activeDays, client_id, event_id, receipt_batch_id, rejected_intake_id) VALUES
    (1, '2026-09-25', '2026-10-01', 'Natacion octubre', 30.00, 84, 4, 1, 1,    NULL),
    (2, '2026-10-25', '2026-10-31', 'Natacion octubre', 30.00, 84, 5, 1, 1,    NULL),
    (3, '2026-10-10', '2026-10-15', 'Padel octubre',    25.50, 40, 4, 2, 1,    1),
    (4, '2026-10-28', '2026-11-01', 'Natacion noviembre', 30.00, 84, 6, 1, NULL, NULL),
    (5, '2026-10-05', '2026-10-10', 'Torneo',           15.00, 2,  4, 4, NULL, NULL),
    (6, '2026-10-12', '2026-10-16', 'Padel octubre',    25.50, 40, 5, 2, 1,    NULL);
