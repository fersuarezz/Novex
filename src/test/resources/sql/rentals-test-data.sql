-- Datos para los tests de alquileres a empresas. Día de referencia: 2026-11-23 (lunes).

INSERT INTO facility_type (name, book_type) VALUES
    ('COURT', 'COLLECTIVE'),
    ('GYM',   'INDIVIDUAL');

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
    (5, 'Gimnasio Municipal', 'GYM',   30, NULL),
    (6, 'Pistas de Padel',    'COURT', 4,  NULL);

INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (20, '70707070R', 'Alberto', 'Suarez Blanco', 'alberto@example.com', TRUE),
    (21, '71717171S', 'Beatriz', 'Leon Mora',     'beatriz@example.com', TRUE);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (20, '1985-03-22', 'ES7921000813610123456789', NULL),
    (21, '1992-07-08', 'ES1000492352082414205416', NULL);

INSERT INTO payment (id, amount, created_at) VALUES
    (1,  20.00, '2026-11-01 10:00:00'),
    (2, 980.00, '2026-11-10 09:00:00'),
    (3, 986.00, '2026-11-20 12:00:00');

INSERT INTO payment (id, amount, created_at, refunded_at) VALUES
    (4, 980.00, '2026-11-21 12:00:00', '2026-11-22 09:00:00');

INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES
    (1, 3, 10.00, '2026-11-01 10:00:00', 'COURT', 20, 1),
    (2, 3, 10.00, '2026-11-01 10:00:00', 'COURT', 21, 1);

INSERT INTO company (id, name, email, cif) VALUES
    (1, 'Deportes Norte S.L.', 'info@norte.es', 'B12345678'),
    (2, 'Eventos Sur S.A.',    'hola@sur.es',   'A87654321'),
    (3, 'Gimnasios Este',      'este@este.es',  'B11111111');

-- Incidencias a las que apuntan los alquileres cancelados por una orden de reparación
INSERT INTO ticket (id, type, status, opened_on, facility_id) VALUES
    (1, 'MAINTENANCE', 'OPEN',   '2026-11-22', 5),
    (2, 'MAINTENANCE', 'CLOSED', '2026-11-02', 6),
    (3, 'INCIDENT',    'OPEN',   '2026-11-22', 6);

-- 1: pádel el sábado 21 (ya pasó), fianza sin revisar; 2: pádel el martes 1 de diciembre, con 2 reservas canceladas;
-- 3: gimnasio el miércoles 25, cancelado por la orden de reparación de la incidencia 1
INSERT INTO facility_rental (id, rental_date, facility_id, company_id,
                             price, uses_charge, deposit, status, cancelled_at, cancel_ticket_id, payment_id, created_at) VALUES
    (1, '2026-11-21', 6, 1, 480.00, 0.00, 500.00, 'ACTIVE', NULL, NULL, 2, '2026-11-10 09:00:00'),
    (2, '2026-12-01', 6, 2, 480.00, 6.00, 500.00, 'ACTIVE', NULL, NULL, 3, '2026-11-20 12:00:00'),
    (3, '2026-11-25', 5, 3, 480.00, 0.00, 500.00, 'CANCELLED', '2026-11-22 09:00:00', 1, 4, '2026-11-21 12:00:00');

-- Grupo de 2 en el pádel el jueves 26 a las 10
INSERT INTO booking (id, reserved_at, pass_id, facility_id, booked_by) VALUES
    (1, '2026-11-26 10:00:00', 1, 6, 20),
    (2, '2026-11-26 10:00:00', 2, 6, 20);
