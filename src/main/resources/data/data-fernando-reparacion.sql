-- =====================================================================
-- ÓRDENES DE REPARACIÓN  (D1 = próximo día abierto, D2 = el siguiente)
-- Laura 12345678Z admin | Raúl 10101010P inc 14 Pádel | Diego 99999999R inc 19 Fútbol 7
-- Carlos 11111111H inc 21 Gimnasio | Marta 22222222J inc 9 y 20 Piscina Norte | Hugo 91919191T socio
-- Reservas de Hugo: Gimnasio D1 10:00 y D2 10:00 | Cursos: Gimnasio 12:00, Piscina Norte 19:00 (L-S)
--
-- Incidencia bloqueada         -> Diego · inc 19 · ya            => "En reparación" (4 h más)
-- Orden que termina sola       -> Raúl · inc 14 · ~20 min        => vuelve a Asignado
-- Cerrar orden                 -> Diego · inc 19                 => solo él (Laura no)
-- Ampliar orden                -> Diego · inc 19 · más horas     => preview cuenta el tramo nuevo
-- Orden cancela reserva        -> Carlos · inc 21 · D1 10:00 1 h => cancela Hugo D1 (D2 sigue); su bono +2 usos
--                                                                   (1 devuelto + 1 de compensación)
-- Orden reserva + curso        -> Carlos · inc 21 · D1 10:00 3 h => preview 2
-- Orden cancela sesión         -> Marta · inc 9 · D1 18:00 2 h   => sesión de las 19:00
-- Orden solapada               -> Marta · inc 20 · D1 18:00      => error (tras la anterior)
-- Reservar con orden           -> Hugo · Gimnasio · D1 10:00     => no sale libre (tras orden de Carlos)
-- Orden cancela alquiler       -> Laura alquila Gimnasio D2; Carlos · inc 21 · D2 10:00 => alquiler cancelado y su pago devuelto
-- Alquilar con orden           -> Diego amplía inc 19 a 30 h; Laura alquila Fútbol 7 D1 => error
-- Incidencia Mantenimiento     -> cualquiera reporta una         => ya NO cancela alquileres
-- Mapa con orden en curso      -> Pádel (inc 14) y Fútbol 7 (inc 19) => "En reparación" (Pádel deja de estarlo
--                                                                   unos 20 min después de cargar)
-- Mapa con orden programada    -> Carlos · inc 21 · D1          => hoy el gimnasio sale con su estado normal
-- =====================================================================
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
