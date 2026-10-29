INSERT INTO team (id, name) VALUES
                                (1, 'Mantenimiento Norte');

INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (2, '11111111H', 'Carlos', 'Martinez Ruiz', 'carlos@example.com', TRUE),
    (3, '22222222J', 'Marta', 'Sanchez Diaz', 'marta@example.com', TRUE),
    (8, '77777777B', 'Sergio', 'Ramos Iglesias', 'sergio@example.com', FALSE),
    (9, '88888888Y', 'Ana', 'Ruiz Perez', 'ana@example.com', TRUE),
    (10, '99999999R', 'Diego', 'Lopez Sanz', 'diego@example.com', TRUE),
    (11, '10101010P', 'Raul', 'Gomez Prieto', 'raul@example.com', FALSE);

INSERT INTO admin (id) VALUES
    (1);

INSERT INTO employee (id, team_id) VALUES
    (2, 1),
    (3, 1),
    (9, NULL),
    (10, NULL),
    (11, NULL);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (8, '1990-05-14', 'ES9121000418450200051332', NULL);

INSERT INTO facility_type (name, type_usage) VALUES
    ('OTHER', 'INDIVIDUAL'),
    ('POOL',  'INDIVIDUAL');

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
                                                   (1, 'Piscina Municipal Centro', 'POOL',  60, 1),
                                                   (5, 'Gimnasio Municipal',       'OTHER', 30, NULL),
                                                   (6, 'Pistas de Padel',          'OTHER', 8,  NULL);

-- activeDays: L=64 M=32 X=16 J=8 V=4 S=2 D=1
INSERT INTO workday (id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id) VALUES
                                                                                                       (1, 'FULL_TIME', '2025-01-07', '2025-12-31',         '07:00:00', 124, 9),
                                                                                                       (2, 'PART_TIME', '2025-06-01', '2025-12-31', '09:00:00',  84, 10),
                                                                                                       (3, 'FULL_TIME', '2026-01-01', '2026-12-31',         '14:00:00',  30, 10),
                                                                                                       (4, 'FULL_TIME', '2027-01-01', '2027-12-31',         '08:00:00', 124, 9);
