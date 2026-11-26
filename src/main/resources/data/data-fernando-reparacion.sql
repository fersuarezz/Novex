-- Datos para probar las órdenes de reparación y su historial en la incidencia.
-- D1 es el próximo día abierto (mañana, o el lunes si mañana es domingo) y D2 el siguiente.
SET @d1 = IF(DAYOFWEEK(CURDATE() + INTERVAL 1 DAY) = 1, CURDATE() + INTERVAL 2 DAY, CURDATE() + INTERVAL 1 DAY);
SET @d2 = IF(DAYOFWEEK(@d1 + INTERVAL 1 DAY) = 1, @d1 + INTERVAL 2 DAY, @d1 + INTERVAL 1 DAY);

-- Reservas de Hugo en el gimnasio: D1 y D2 a las 10:00
UPDATE booking SET reserved_at = TIMESTAMP(@d1, '10:00:00') WHERE id = 21;
UPDATE booking SET reserved_at = TIMESTAMP(@d2, '10:00:00') WHERE id = 20;

-- Orden de la 14: en curso, termina sola unos 20 minutos después de cargar
UPDATE repair_order
SET starts_at = NOW() - INTERVAL 3 HOUR, expected_end_at = NOW() + INTERVAL 20 MINUTE
WHERE id = 1;

-- Orden de la 19: en curso durante 4 horas más
UPDATE repair_order
SET estimated_hours = 6, starts_at = NOW() - INTERVAL 2 HOUR, expected_end_at = NOW() + INTERVAL 4 HOUR
WHERE id = 2;

-- Apertura de esas dos órdenes en el historial de su incidencia. Su inicio y su fin no se guardan: se
-- calculan de la orden.
INSERT INTO `ticket_event` (`id`, `type`, `from_status`, `to_status`, `comment`, `created_at`, `ticket_id`, `actor_id`, `previous_assignee_id`, `new_assignee_id`, `pool_measurement_id`, `repair_starts_at`, `repair_ends_at`, `repair_hours`)
SELECT 3000 + o.id, 'REPAIR_OPENED', t.status, t.status, o.actions, o.opened_at, o.ticket_id, o.opened_by, NULL, NULL, NULL,
       o.starts_at, o.expected_end_at, o.estimated_hours
FROM repair_order o
JOIN ticket t ON t.id = o.ticket_id
WHERE o.id IN (1, 2);

-- Cursos para comprobar las sesiones afectadas por las órdenes
INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES
(3001, 'Prueba órdenes: gimnasio', 'COURSE', CURDATE() - INTERVAL 30 DAY, CURDATE() + INTERVAL 90 DAY, '12:00:00', 60, 126, 20, 5, 36),
(3002, 'Prueba órdenes: piscina', 'COURSE', CURDATE() - INTERVAL 30 DAY, CURDATE() + INTERVAL 90 DAY, '19:00:00', 60, 126, 20, 2, 34);
