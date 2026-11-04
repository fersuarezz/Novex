INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '11111111H', 'Ana', 'Perez Gil', 'ana@example.com', TRUE),
    (2, '22222222J', 'Bruno', 'Vega Ruiz', 'bruno@example.com', TRUE),
    (3, '33333333P', 'Carla', 'Soto Mora', 'carla@example.com', TRUE);

-- Ana es entrenadora
INSERT INTO employee (id, team_id, is_instructor) VALUES
    (1, NULL, TRUE);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (2, '1985-03-02', 'ES7921000813610123456789', NULL),
    (3, '1990-05-14', 'ES9121000418450200051332', NULL);

INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES
    ('POOL', 'NONE', TRUE);

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (1, 'Piscina Cubierta', 'POOL', 40, NULL);

INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id, instructor_id) VALUES
    (1, 'Natacion iniciacion', 'COURSE', '2026-09-01', '2026-12-18', '17:00:00', 60, 84, 10, 1, 1);

-- Los dos clientes son de la entidad 2100
INSERT INTO receipt_batch (id, created_at, bank_code) VALUES
    (1, '2026-09-02 09:00:00', '2100');

-- Recibo 1 (Bruno, septiembre) emitido en el lote 1; los demas generados, sin exportar
INSERT INTO receipt (id, created_at, client_id, receipt_batch_id, status) VALUES
    (1, '2026-09-01 10:00:00', 2, 1,    'ISSUED'),
    (2, '2026-10-01 10:00:00', 2, NULL, 'GENERATED'),
    (3, '2026-11-01 10:00:00', 2, NULL, 'GENERATED'),
    (4, '2026-10-31 10:00:00', 3, NULL, 'GENERATED');

-- Bruno: septiembre, octubre y noviembre, cada uno en su recibo. Carla: octubre
-- activeDays: L=64 M=32 X=16 J=8 V=4 S=2 D=1
INSERT INTO invoice (id, issue_date, value_date, period, concept, amount, activeDays, client_id, event_id, receipt_id, rejected_intake_id) VALUES
    (1, '2026-09-01', '2026-09-01', '2026-09-01', 'Natacion septiembre', 30.00, 84, 2, 1, 1, NULL),
    (2, '2026-11-01', '2026-11-01', '2026-11-01', 'Natacion noviembre',  30.00, 84, 2, 1, 3, NULL),
    (3, '2026-10-01', '2026-10-01', '2026-10-01', 'Natacion octubre',    30.00, 84, 2, 1, 2, NULL),
    (4, '2026-10-31', '2026-10-01', '2026-10-01', 'Natacion octubre',    25.50, 64, 3, 1, 4, NULL);
