INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (4, '33333333P', 'Carla', 'Soto Mora', 'carla@example.com', TRUE),
    (5, '44444444A', 'Dario', 'Lara Cano', 'dario@example.com', TRUE);

INSERT INTO admin (id) VALUES
    (1);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (4, '1990-05-14', 'ES9121000418450200051332', NULL),
    (5, '1985-03-02', 'ES7921000813610123456789', NULL);

INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES
    ('OTHER', 'NONE', FALSE),
    ('POOL',  'PASS', TRUE);

INSERT INTO pass_type (id, uses, base_price) VALUES
    (1, 10, 18.00),
    (2, 5,  10.00);

INSERT INTO payment (id, amount, created_at) VALUES
    (1, 22.40, '2026-09-01 10:00:00'),
    (2, 10.00, '2026-10-20 18:30:00');

-- Carla tiene un pack de dos (uno ya agotado) y un bono suelto más reciente; Dario uno suyo
INSERT INTO `pass` (id, remaining_uses, bought_at, facility_type, client_id, payment_id) VALUES
    (1, 3, '2026-09-01 10:00:00', 'POOL', 4, 1),
    (2, 0, '2026-09-01 10:00:00', 'POOL', 4, 1),
    (3, 5, '2026-10-20 18:30:00', 'POOL', 4, 2),
    (4, 5, '2026-10-20 18:30:00', 'POOL', 5, 2);
