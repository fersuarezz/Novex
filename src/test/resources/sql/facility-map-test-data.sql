-- Datos para los tests del plano de instalaciones.
-- Día de referencia: 2026-11-10.

INSERT INTO facility_type (name, book_type, type_usage) VALUES
    ('GYM',   'PASS',    'INDIVIDUAL'),
    ('PADEL', 'BOOKING', 'COLLECTIVE'),
    ('POOL',  'NONE',    'INDIVIDUAL');

INSERT INTO facility (id, name, type, team_id, latitude, longitude) VALUES
    (1, 'Piscina Municipal Centro', 'POOL',  NULL, 43.531576, -5.638463),
    (5, 'Gimnasio Municipal',       'GYM',   NULL, 43.531263, -5.642769),
    (6, 'Pistas de Padel',          'PADEL', NULL, 43.533104, -5.638934);

-- 1 y 2 son cursillos que se imparten el 2026-11-10; 2 empieza antes que 1.
-- 3 empieza después, 4 ya terminó y 5 es una competición: no deben salir ese día.
INSERT INTO `event` (id, name, type, hora_inicio, start_date, end_date, duration_min, facility_id) VALUES
    (1, 'Cursillo de natacion', 'COURSE',      '2026-11-02 17:00:00', '2026-11-02', '2026-11-30', 60,  1),
    (2, 'Aquagym',              'COURSE',      '2026-11-10 10:00:00', '2026-11-10', '2026-11-10', 45,  1),
    (3, 'Iniciacion al padel',  'COURSE',      '2026-11-11 18:00:00', '2026-11-11', '2026-11-20', 90,  6),
    (4, 'Spinning',             'COURSE',      '2026-10-01 19:00:00', '2026-10-01', '2026-11-09', 60,  5),
    (5, 'Torneo de padel',      'COMPETITION', '2026-11-10 16:00:00', '2026-11-10', '2026-11-10', 300, 6);

-- 6 se imparte lunes, miercoles y viernes (64 + 16 + 4 = 84): el dia 10 es martes, no debe salir.
-- Los demas usan el valor por defecto, de lunes a sabado (126).
INSERT INTO `event` (id, name, type, hora_inicio, start_date, end_date, duration_min, activeDays, facility_id) VALUES
    (6, 'Pilates L-X-V',        'COURSE',      '2026-11-02 12:00:00', '2026-11-02', '2026-11-30', 60,  84, 5);

-- Clientes: 20 tiene dos reservas en la piscina (1) y una en el padel (6);
-- 21 tiene una en el gimnasio (5) el dia de referencia y otras en los bordes del dia
-- (el 9 a las 10:00, el 10 a las 23:59:59 y el 11 a las 00:00);
-- 22 tiene un bono sin usar y ninguna reserva.
INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (20, '70707070R', 'Alberto', 'Suarez Blanco', 'alberto@example.com', TRUE),
    (21, '71717171S', 'Beatriz', 'Leon Mora',     'beatriz@example.com', TRUE),
    (22, '72727272T', 'Hugo',    'Pena Vidal',    'hugo@example.com',    TRUE);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (20, '1985-03-22', 'ES7921000813610123456789', NULL),
    (21, '1992-07-08', 'ES1000492352082414205416', NULL),
    (22, '2000-01-30', 'ES1720852066623456789011', NULL);

INSERT INTO payment (id, amount, created_at) VALUES
    (1, 20.00, '2026-11-01 10:00:00'),
    (2,  5.00, '2026-11-02 10:00:00'),
    (3,  5.00, '2026-11-03 10:00:00');

INSERT INTO `pass` (id, used, bought_at, facility_type, client_id, payment_id) VALUES
    (1, TRUE,  '2026-11-01 10:00:00', 'POOL',  20, 1),
    (2, TRUE,  '2026-11-01 10:00:00', 'POOL',  20, 1),
    (3, TRUE,  '2026-11-01 10:00:00', 'PADEL', 20, 1),
    (4, TRUE,  '2026-11-02 10:00:00', 'GYM',   21, 2),
    (5, FALSE, '2026-11-03 10:00:00', 'GYM',   22, 3),
    (6, TRUE,  '2026-11-02 10:00:00', 'GYM',   21, 2),
    (7, TRUE,  '2026-11-02 10:00:00', 'PADEL', 21, 2),
    (8, TRUE,  '2026-11-02 10:00:00', 'GYM',   21, 2);

INSERT INTO booking (id, reserved_at, pass_id, facility_id) VALUES
    (1, '2026-11-10 09:00:00', 1, 1),
    (2, '2026-11-12 09:00:00', 2, 1),
    (3, '2026-11-11 18:00:00', 3, 6),
    (4, '2026-11-10 12:00:00', 4, 5),
    (5, '2026-11-09 10:00:00', 6, 5),
    (6, '2026-11-10 23:59:59', 7, 6),
    (7, '2026-11-11 00:00:00', 8, 5);
