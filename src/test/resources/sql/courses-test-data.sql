INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (2, '11111111H', 'Ana', 'Perez Gil', 'ana@example.com', TRUE),
    (3, '22222222J', 'Bruno', 'Vega Ruiz', 'bruno@example.com', TRUE),
    (4, '33333333P', 'Carla', 'Soto Mora', 'carla@example.com', TRUE),
    (5, '44444444A', 'Dario', 'Lara Cano', 'dario@example.com', TRUE),
    (6, '55555555K', 'Elisa', 'Rey Sanz', 'elisa@example.com', TRUE),
    (7, '66666666Q', 'Fabio', 'Gil Pardo', 'fabio@example.com', TRUE);

INSERT INTO admin (id) VALUES
    (1);

-- Ana y Bruno son entrenadores
INSERT INTO employee (id, team_id, is_instructor) VALUES
    (2, NULL, TRUE),
    (3, NULL, TRUE);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (4, '1990-05-14', 'ES9121000418450200051332', NULL),
    (5, '1985-03-02', 'ES7921000813610123456789', NULL),
    (6, '1992-11-23', 'ES6621000418401234567891', NULL),
    (7, '2000-07-09', 'ES1720852066623456789011', NULL);

INSERT INTO facility_type (name, type_usage, allows_concurrent_courses) VALUES
    ('OTHER', 'INDIVIDUAL', FALSE),
    ('POOL',  'INDIVIDUAL', TRUE);

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (1, 'Piscina Cubierta', 'POOL',  40, NULL),
    (2, 'Pistas de Padel',  'OTHER', 8,  NULL);

-- active_days: L=64 M=32 X=16 J=8 V=4 S=2
INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id, instructor_id) VALUES
    (1, 'Natacion iniciacion', 'COURSE',      '2026-11-02', '2026-12-18', '17:00:00', 60,  84, 2, 1, 2),
    (2, 'Padel adultos',       'COURSE',      '2026-11-03', '2027-01-29', '19:00:00', 90,  40, 4, 2, 3),
    (3, 'Torneo de padel',     'COMPETITION', '2026-11-07', '2026-11-07', '10:00:00', 120,  2, 8, 2, NULL);

-- En el curso 1 (2 plazas) esperan Elisa y Fabio con la misma marca de tiempo; decide el orden de insercion
INSERT INTO event_subscription (id, status, created_at, cancelled_at, event_id, client_id) VALUES
    (1, 'ACTIVE',    '2026-10-01 10:00:00', NULL,                  1, 4),
    (2, 'ACTIVE',    '2026-10-02 10:00:00', NULL,                  1, 5),
    (3, 'WAITLIST',  '2026-10-03 10:00:00', NULL,                  1, 6),
    (4, 'WAITLIST',  '2026-10-03 10:00:00', NULL,                  1, 7),
    (5, 'CANCELLED', '2026-09-20 10:00:00', '2026-09-30 10:00:00', 1, 6),
    (6, 'ACTIVE',    '2026-10-05 10:00:00', NULL,                  2, 4);
