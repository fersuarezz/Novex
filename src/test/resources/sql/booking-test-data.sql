-- Datos para los tests de reservas. Día de referencia: 2026-11-10 (martes).

INSERT INTO facility_type (name, book_type) VALUES
    ('GYM',   'INDIVIDUAL'),
    ('PADEL', 'COLLECTIVE'),
    ('POOL',  'INDIVIDUAL');

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (1, 'Piscina Municipal Centro', 'POOL',  60, NULL),
    (5, 'Gimnasio Municipal',       'GYM',   30, NULL),
    (6, 'Pistas de Padel',          'PADEL', 8,  NULL);

INSERT INTO `event` (id, name, type, start_date, end_date, start_time, duration_min, active_days, capacity, facility_id) VALUES
    (1, 'Cursillo de natacion', 'COURSE', '2026-11-02', '2026-11-30', '17:00:00', 60, 126, 10, 1);

-- 20 tiene dos reservas en la piscina (1) y una en el padel (6), en distintos días;
-- 21 tiene en el gimnasio (5) reservas el 9 a las 10:00, el 10 a las 12:00 y el 11 a las 00:00,
-- y una en el padel el 10 a las 23:00; 22 tiene un bono de gimnasio sin usar y ninguna reserva.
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

INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES
    (1, 0, 10.00, '2026-11-01 10:00:00', 'POOL',  20, 1),
    (2, 0, 10.00, '2026-11-01 10:00:00', 'POOL',  20, 1),
    (3, 0, 10.00, '2026-11-01 10:00:00', 'PADEL', 20, 1),
    (4, 0, 10.00, '2026-11-02 10:00:00', 'GYM',   21, 2),
    (5, 1, 10.00, '2026-11-03 10:00:00', 'GYM',   22, 3),
    (6, 0, 10.00, '2026-11-02 10:00:00', 'GYM',   21, 2),
    (7, 0, 10.00, '2026-11-02 10:00:00', 'PADEL', 21, 2),
    (8, 0, 10.00, '2026-11-02 10:00:00', 'GYM',   21, 2);

INSERT INTO booking (id, reserved_at, pass_id, facility_id) VALUES
    (1, '2026-11-10 09:00:00', 1, 1),
    (2, '2026-11-12 09:00:00', 2, 1),
    (3, '2026-11-11 18:00:00', 3, 6),
    (4, '2026-11-10 12:00:00', 4, 5),
    (5, '2026-11-09 10:00:00', 6, 5),
    (6, '2026-11-10 23:00:00', 7, 6),
    (7, '2026-11-11 00:00:00', 8, 5);
