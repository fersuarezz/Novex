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

-- TENNIS no tiene ventas y no se reserva: su pista no aparece en el uso de las instalaciones
INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES
    ('OTHER',  'COLLECTIVE', FALSE),
    ('POOL',   'INDIVIDUAL', TRUE),
    ('TENNIS', 'NONE',       FALSE);

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (1, 'Piscina Cubierta', 'POOL',   40, NULL),
    (2, 'Pistas de Padel',  'OTHER',  8,  NULL),
    (3, 'Gimnasio',         'OTHER',  30, NULL),
    (4, 'Pista de Tenis',   'TENNIS', 4,  NULL);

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
-- Bonos: cada pass es un bono con varios usos y cada payment una compra de uno o varios bonos
--   Pago 1 (octubre): bono POOL de 5 usos (10 €) y OTHER de 20 (32 €), con un 20 % por pack -> 33,60 €
--     Se reparte por precio base: 8,00 € POOL (10/42) y 25,60 € OTHER (32/42)
--   Pago 2 (31 oct, 23:30): bono OTHER de 10 usos, 18 €
--   Pago 3 (1 nov) y pago 4 (30 sep, 23:59:59) quedan fuera
-- ---------------------------------------------------------------------
INSERT INTO payment (id, amount, created_at) VALUES
    (1, 33.60, '2026-10-03 10:00:00'),
    (2, 18.00, '2026-10-31 23:30:00'),
    (3, 10.00, '2026-11-01 00:00:00'),
    (4, 10.00, '2026-09-30 23:59:59');

INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES
    (1, 3,  10.00, '2026-10-03 10:00:00', 'POOL',  4, 1),
    (2, 19, 32.00, '2026-10-03 10:00:00', 'OTHER', 4, 1),
    (3, 10, 18.00, '2026-10-31 23:30:00', 'OTHER', 5, 2),
    (4, 4,  10.00, '2026-11-01 00:00:00', 'POOL',  6, 3),
    (5, 5,  10.00, '2026-09-30 23:59:59', 'POOL',  6, 4);

-- Reservas que empiezan en octubre: 2 en la piscina con el mismo bono (una el día 31) y 1 en el pádel;
-- la del 1 de noviembre queda fuera y la 5 está cancelada
INSERT INTO booking (id, reserved_at, pass_id, facility_id, status, cancelled_at) VALUES
    (1, '2026-10-05 10:00:00', 1, 1, 'ACTIVE',    NULL),
    (2, '2026-10-31 20:00:00', 1, 1, 'ACTIVE',    NULL),
    (3, '2026-10-15 10:00:00', 2, 2, 'ACTIVE',    NULL),
    (4, '2026-11-01 10:00:00', 4, 1, 'ACTIVE',    NULL),
    (5, '2026-10-20 10:00:00', 2, 2, 'CANCELLED', '2026-10-18 09:00:00');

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

-- ---------------------------------------------------------------------
-- Recibos: solo cuentan las cuotas de recibos cobrados (COLLECTED) con fecha de valor en octubre:
--   1, 2 (día 31) y 6 -> 85,50 €.
--   No cuentan: la 3 (recibo devuelto), la 4 (noviembre), la 5 (competición), la 7 (recibo emitido,
--   pendiente del banco) y la 8 (recibo generado, sin exportar).
-- ---------------------------------------------------------------------
INSERT INTO receipt_batch (id, created_at, bank_code) VALUES
    (1, '2026-10-01 08:00:00', '2100');

INSERT INTO intake (id, date, bank, receipt_batch_id) VALUES
    (1, '2026-10-20', 'Banco de prueba', 1);

INSERT INTO receipt (id, created_at, client_id, receipt_batch_id, status, return_reason) VALUES
    (1, '2026-09-25 09:00:00', 4, 1,    'COLLECTED', NULL),
    (2, '2026-10-12 09:00:00', 5, 1,    'COLLECTED', NULL),
    (3, '2026-10-10 09:00:00', 4, 1,    'RETURNED',  'Saldo insuficiente'),
    (4, '2026-10-28 09:00:00', 6, 1,    'COLLECTED', NULL),
    (5, '2026-10-18 09:00:00', 6, 1,    'ISSUED',    NULL),
    (6, '2026-10-20 09:00:00', 5, NULL, 'GENERATED', NULL);

INSERT INTO invoice (id, issue_date, value_date, period, concept, amount, activeDays, client_id, event_id, receipt_id, rejected_intake_id) VALUES
    (1, '2026-09-25', '2026-10-01', '2026-10-01', 'Natacion octubre',    30.00, 84, 4, 1, 1, NULL),
    (2, '2026-10-25', '2026-10-31', '2026-10-01', 'Natacion octubre',    30.00, 84, 5, 1, 2, NULL),
    (3, '2026-10-10', '2026-10-15', '2026-10-01', 'Padel octubre',       25.50, 40, 4, 2, 3, 1),
    (4, '2026-10-28', '2026-11-01', '2026-11-01', 'Natacion noviembre',  30.00, 84, 6, 1, 4, NULL),
    (5, '2026-10-05', '2026-10-10', '2026-10-01', 'Torneo',              15.00, 2,  4, 4, 1, NULL),
    (6, '2026-10-12', '2026-10-16', '2026-10-01', 'Padel octubre',       25.50, 40, 5, 2, 2, NULL),
    (7, '2026-10-18', '2026-10-20', '2026-10-01', 'Natacion octubre',    30.00, 84, 6, 1, 5, NULL),
    (8, '2026-10-20', '2026-10-22', '2026-09-01', 'Natacion septiembre', 30.00, 84, 5, 1, 6, NULL);
