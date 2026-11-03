INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (2, '11111111H', 'Carlos', 'Martinez Ruiz', 'carlos@example.com', TRUE),
    (3, '22222222J', 'Marta', 'Sanchez Diaz', 'marta@example.com', TRUE),
    (4, '88888888Y', 'Ana', 'Ruiz Perez', 'ana@example.com', TRUE),
    (5, '99999999R', 'Diego', 'Lopez Sanz', 'diego@example.com', TRUE),
    (8, '77777777B', 'Sergio', 'Ramos Iglesias', 'sergio@example.com', TRUE);

INSERT INTO admin (id) VALUES
    (1);

INSERT INTO employee (id, team_id) VALUES
    (2, NULL),
    (3, NULL),
    (4, NULL),
    (5, NULL);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (8, '1990-05-14', 'ES9121000418450200051332', NULL);

INSERT INTO facility_type (name, type_usage) VALUES
    ('OTHER', 'INDIVIDUAL'),
    ('POOL',  'INDIVIDUAL');

INSERT INTO facility (id, name, type, capacity, team_id) VALUES
                                                   (1, 'Piscina Municipal Centro', 'POOL',  60, NULL),
                                                   (2, 'Gimnasio Municipal',       'OTHER', 30, NULL);

INSERT INTO pool_measurement (id, ph, free_chlorine, alcalinity, cyanuric_acid, calcium_hardness, facility_id, user_id) VALUES
    (1, 7.20, 1.00, 100.00, 30.00, 250.00, 1, 2),
    (2, 7.30, 1.10, 100.00, 30.00, 250.00, 1, 2);

INSERT INTO ticket (id, type, status, opened_on, closed_at, facility_id, assignee_id) VALUES
                                                                                          (1, 'INCIDENT',      'ASSIGNED',         CURDATE(),                     NULL,  1, 5),
                                                                                          (2, 'MAINTENANCE',   'ASSIGNED',         CURDATE(),                     NULL,  1, 3),
                                                                                          (3, 'WATER_QUALITY', 'CLOSED',           CURDATE(),                     NOW(), 1, 3),
                                                                                          (4, 'INCIDENT',      'ASSIGNED',         CURDATE() - INTERVAL 1 DAY,    NULL,  2, 5),
                                                                                          (5, 'MAINTENANCE',   'PENDING_RESPONSE', CURDATE(),                     NULL,  2, 2);

INSERT INTO ticket_event (id, type, from_status, to_status, comment, created_at, ticket_id, actor_id, previous_assignee_id, new_assignee_id, pool_measurement_id) VALUES
                                                                                                                                                                       (1,  'CREATED',        NULL,       'OPEN',             'Fuga en el vestuario', NOW() - INTERVAL 60 MINUTE, 1, 2, NULL, NULL, NULL),
                                                                                                                                                                       (2,  'REPORTED',       'ASSIGNED', 'ASSIGNED',         'Sigue goteando',      NOW() - INTERVAL 50 MINUTE, 1, 3, NULL, NULL, NULL),
                                                                                                                                                                       (3,  'CREATED',        NULL,       'OPEN',             'Revisar depuradora',   NOW() - INTERVAL 60 MINUTE, 2, 1, NULL, NULL, NULL),
                                                                                                                                                                       (4,  'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL,                   NOW() - INTERVAL 40 MINUTE, 2, 1, NULL, 3,    NULL),
                                                                                                                                                                       (5,  'CREATED',        NULL,       'OPEN',             'pH fuera de rango',    NOW() - INTERVAL 60 MINUTE, 3, 2, NULL, NULL, 1),
                                                                                                                                                                       (6,  'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL,                   NOW() - INTERVAL 50 MINUTE, 3, 1, NULL, 3,    NULL),
                                                                                                                                                                       (7,  'CLOSED',         'ASSIGNED', 'CLOSED',           NULL,                   NOW() - INTERVAL 30 MINUTE, 3, 3, NULL, NULL, NULL),
                                                                                                                                                                       (8,  'CREATED',        NULL,       'OPEN',             'Maquina rota',         NOW() - INTERVAL 1 DAY,     4, 8, NULL, NULL, NULL),
                                                                                                                                                                       (10, 'CREATED',        NULL,       'OPEN',             'Cambiar luces',        NOW() - INTERVAL 60 MINUTE, 5, 1, NULL, NULL, NULL),
                                                                                                                                                                       (11, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL,                   NOW() - INTERVAL 50 MINUTE, 5, 1, NULL, 2,    NULL),
                                                                                                                                                                       (12, 'COMMENTED',      'ASSIGNED', 'PENDING_RESPONSE', 'Falta la pieza',       NOW() - INTERVAL 40 MINUTE, 5, 2, NULL, NULL, NULL),
                                                                                                                                                                       (13, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL,                   NOW() - INTERVAL 60 MINUTE, 1, NULL, NULL, 5,    NULL),
                                                                                                                                                                       (14, 'ASSIGNED',       'OPEN',     'ASSIGNED',         NULL,                   NOW() - INTERVAL 1 DAY,     4, NULL, NULL, 5,    NULL);
