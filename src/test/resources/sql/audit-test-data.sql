-- Datos del registro de auditoría. Noviembre de 2026:
--   1 (día 2, 09:00)  Carla (socia) compra bonos
--   2 (día 2, 09:00)  Carla reserva el pádel (mismo instante que la 1: desempata el id)
--   3 (día 3, 18:00)  el sistema pasa a Dario de la lista de espera
--   4 (día 10, 12:00) Laura (administradora y socia) cierra una incidencia
--   5 (día 30, 23:59) Elisa (auditora) exporta el registro
-- Dario (5) no ha hecho nada: no aparece entre los usuarios del registro.

INSERT INTO `user` (id, nif, name, surname, email, active) VALUES
    (1, '12345678Z', 'Laura', 'Garcia Lopez', 'laura@example.com', TRUE),
    (4, '33333333P', 'Carla', 'Soto Mora', 'carla@example.com', TRUE),
    (5, '44444444A', 'Dario', 'Lara Cano', 'dario@example.com', TRUE),
    (6, '55555555K', 'Elisa', 'Rey Sanz', 'elisa@example.com', TRUE);

INSERT INTO admin (id) VALUES (1);
INSERT INTO auditor (id, expires_on) VALUES (6, '2099-12-31');

INSERT INTO audit_log (id, occurred_at, actor_id, actor_name, actor_roles, module, action, entity_type, entity_id, details) VALUES
    (1, '2026-11-02 09:00:00', 4,    'Carla Soto Mora',  'CLIENT',       'ECONOMIC',  'PASSES_PURCHASED',         'PAYMENT',   10,   '{"passes": ["POOL x2", "OTHER x1"], "total": 33.60}'),
    (2, '2026-11-02 09:00:00', 4,    'Carla Soto Mora',  'CLIENT',       'BOOKINGS',  'BOOKING_CREATED',          'BOOKING',   20,   '{"facility": "Pistas de Padel", "partnerNifs": ["44444444A"]}'),
    (3, '2026-11-03 18:00:00', NULL, NULL,               'SYSTEM',       'COURSES',   'COURSE_WAITLIST_PROMOTED', 'COURSE',    30,   '{"courseId": 2}'),
    (4, '2026-11-10 12:00:00', 1,    'Laura Garcia Lopez','ADMIN,CLIENT','INCIDENTS', 'TICKET_CLOSED',            'TICKET',    40,   NULL),
    (5, '2026-11-30 23:59:59', 6,    'Elisa Rey Sanz',   'AUDITOR',      'AUDIT',     'AUDIT_LOG_EXPORTED',       'AUDIT_LOG', NULL, '{"format": "CSV", "entries": 4}');
