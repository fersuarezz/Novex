INSERT INTO team (id, name) VALUES
                                (1, 'Mantenimiento Norte');

INSERT INTO `user` (id, nif, name, surname, email, role, active, team_id) VALUES
                                                                              (1, '12345678Z', 'Laura',  'Garcia Lopez',   'laura@example.com',  'ADMIN',    TRUE,  NULL),
                                                                              (2, '11111111H', 'Carlos', 'Martinez Ruiz',  'carlos@example.com', 'EMPLOYEE', TRUE,  1),
                                                                              (3, '22222222J', 'Marta',  'Sanchez Diaz',   'marta@example.com',  'EMPLOYEE', TRUE,  1),
                                                                              (8, '77777777B', 'Sergio', 'Ramos Iglesias', 'sergio@example.com', 'USER',     FALSE, NULL),
                                                                              (9, '88888888Y', 'Ana',    'Ruiz Perez',     'ana@example.com',    'EMPLOYEE', TRUE,  NULL),
                                                                              (10, '99999999R', 'Diego', 'Lopez Sanz',     'diego@example.com',  'EMPLOYEE', TRUE,  NULL),
                                                                              (11, '10101010P', 'Raul',  'Gomez Prieto',   'raul@example.com',   'EMPLOYEE', FALSE, NULL);

INSERT INTO facility_type (name) VALUES ('POOL'), ('COURT'), ('GYM'), ('OTHER');

INSERT INTO facility (id, name, type, team_id) VALUES
                                                   (1, 'Piscina Municipal Centro', 'POOL',  1),
                                                   (5, 'Gimnasio Municipal',       'OTHER', NULL),
                                                   (6, 'Pistas de Padel',          'OTHER', NULL);

-- activeDays: L=64 M=32 X=16 J=8 V=4 S=2 D=1
INSERT INTO workday (id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id) VALUES
                                                                                                       (1, 'FULL_TIME', '2025-01-07', '2025-12-31',         '07:00:00', 124, 9),
                                                                                                       (2, 'PART_TIME', '2025-06-01', '2025-12-31', '09:00:00',  84, 10),
                                                                                                       (3, 'FULL_TIME', '2026-01-01', '2026-12-31',         '14:00:00',  30, 10),
                                                                                                       (4, 'FULL_TIME', '2027-01-01', '2027-12-31',         '08:00:00', 124, 9);
