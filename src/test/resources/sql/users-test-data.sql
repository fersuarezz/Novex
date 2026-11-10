INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (2, '11111111H', 'Carlos', 'Martinez Ruiz', 'carlos@example.com', TRUE),
    (8, '77777777B', 'Sergio', 'Ramos Iglesias', 'sergio@example.com', FALSE);

INSERT INTO admin (id) VALUES
    (1);

INSERT INTO employee (id, team_id) VALUES
    (2, NULL);

INSERT INTO client (id, birth_date, iban, family_id) VALUES
    (8, '1990-05-14', 'ES9121000418450200051332', NULL);
