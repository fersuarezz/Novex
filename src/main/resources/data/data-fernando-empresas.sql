-- =====================================================================
-- ALQUILERES Y DASHBOARD  (D1/D2 = próximos días abiertos, P1 = último día abierto, P2 = P1 - 7)
-- Laura 12345678Z admin | Diego 99999999R inc 19 Fútbol 7 | 480 € + 500 fianza + 3 €/reserva cancelada
-- Empresas: Eventos Astur B33123456 | Deportes Cantábrico A33987654 | Academia Norte Pádel B33555777
-- 3101 P2 Tenis 2 revisada (380 dev / 120 desc) | 3102 D2 Fútbol 7 CANCELADO, pago devuelto (confirmado 05/11/2026)
-- 3103 P1 Pabellón por revisar | 3104 P1 Tenis 1 por revisar | 3105 D1 Pádel 3 | 3106 D2 Polideportiva
-- Reservas en Tenis 2: D1 14:00 Lucas + Paula, D1 18:00 Laura, D2 10:00 Alberto
--
-- ALQUILERES (Laura)
-- Presupuesto con reservas     -> Tenis 2 · D1                  => 3 reservas: 489 € + 500 (D2: 1, 483 €)
-- Alquilar Tenis 2 · D1        -> empresa nueva                 => cancela las 3 reservas; cada bono +2 usos
--                                                                  (1 devuelto + 1 de compensación): Lucas y
--                                                                  Paula 4 -> 6, Laura 3 -> 5; Alberto (D2) igual
-- Ya alquilada                 -> Pádel 3 · D1 / Polideportiva · D2 => error
-- Choca con curso              -> Fútbol Sala · cualquier día   => "Fútbol sala adultos" (20:00)
-- Fecha no válida              -> hoy / domingo                 => error
-- CIF repetido                 -> empresa nueva · B33123456     => error, elegirla de la lista
-- Revisar fianza               -> 3103 o 3104                   => ok (3101 ya, 3105/3106 aún no, 3102 no)
-- Orden cancela alquiler       -> Laura alquila Fútbol 7 D1; Diego amplía la orden de la inc 19 hasta D1
--                                                                  => alquiler cancelado y su pago devuelto
-- Incidencia Mantenimiento     -> cualquiera reporta una         => NO cancela alquileres (solo las órdenes)
--
-- DASHBOARD (Laura, periodo Año)
-- Recaudación > Alquileres     => 1.560 € (3 x 480 + 120 descontado, sin fianzas)
-- Tarjeta Alquileres           => 5 confirmados (sin el cancelado) · Ingresos 1.440 · Fianzas 2.500 · Sin revisar 2.000
-- Barra de fianzas             => En espera 1.000 · Por revisar 1.000 · Devuelto 380 · Descontado 120
-- Revisar 3103 descontando 50  => Recaudación +50 · Por revisar -500 · Devuelto +450 · Descontado +50
-- Confirmar alquiler nuevo     => Confirmados +1 · En espera +500 · Ingresos igual hasta pasar el día
-- Orden cancela un alquiler    => Confirmados -1 · su fianza deja de contar
-- Filtro Tenis 2               => solo 3101 | filtro por actividad => sin tarjeta ni serie de alquileres
--
-- MAPA
-- Alquiladas hoy               => ninguna: solo se alquila desde mañana. El día D1, Pádel 3 sale
--                                 "Alquilada a una empresa" (con el club abierto)
-- =====================================================================
SET @d1 = IF(DAYOFWEEK(CURDATE() + INTERVAL 1 DAY) = 1, CURDATE() + INTERVAL 2 DAY, CURDATE() + INTERVAL 1 DAY);
SET @d2 = IF(DAYOFWEEK(@d1 + INTERVAL 1 DAY) = 1, @d1 + INTERVAL 2 DAY, @d1 + INTERVAL 1 DAY);
SET @p1 = IF(DAYOFWEEK(CURDATE() - INTERVAL 1 DAY) = 1, CURDATE() - INTERVAL 2 DAY, CURDATE() - INTERVAL 1 DAY);
SET @p2 = @p1 - INTERVAL 7 DAY;

INSERT INTO `company` (`id`, `name`, `email`, `cif`, `created_at`) VALUES
(3101, 'Eventos Astur S.L.', 'eventos.astur@example.com', 'B33123456', @p2 - INTERVAL 10 DAY),
(3102, 'Deportes Cantábrico S.A.', 'deportes.cantabrico@example.com', 'A33987654', '2026-11-05 10:00:00'),
(3103, 'Academia Norte Pádel S.L.', 'academia.norte@example.com', 'B33555777', @p1 - INTERVAL 6 DAY);

INSERT INTO `payment` (`id`, `amount`, `created_at`) VALUES
(3101, 980.00, @p2 - INTERVAL 10 DAY),
(3102, 980.00, '2026-11-05 10:00:00'),
(3103, 980.00, @p1 - INTERVAL 6 DAY),
(3104, 980.00, @p1 - INTERVAL 5 DAY),
(3105, 980.00, CURDATE() - INTERVAL 2 DAY + INTERVAL 11 HOUR),
(3106, 980.00, CURDATE() - INTERVAL 1 DAY + INTERVAL 12 HOUR);
UPDATE `payment` SET `refunded_at` = '2026-11-06 11:20:00' WHERE `id` = 3102;

INSERT INTO `facility_rental` (`id`, `rental_date`, `facility_id`, `company_id`, `price`, `uses_charge`, `deposit`, `deposit_deduction`, `deposit_resolved_at`, `status`, `cancelled_at`, `cancel_ticket_id`, `payment_id`, `created_at`) VALUES
(3101, @p2, 11, 3101, 480.00, 0.00, 500.00, 120.00, @p2 + INTERVAL 1 DAY + INTERVAL 10 HOUR, 'ACTIVE', NULL, NULL, 3101, @p2 - INTERVAL 10 DAY),
(3102, @d2, 8, 3102, 480.00, 0.00, 500.00, NULL, NULL, 'CANCELLED', '2026-11-06 11:20:00', 19, 3102, '2026-11-05 10:00:00'),
(3103, @p1, 4, 3103, 480.00, 0.00, 500.00, NULL, NULL, 'ACTIVE', NULL, NULL, 3103, @p1 - INTERVAL 6 DAY),
(3104, @p1, 10, 3101, 480.00, 0.00, 500.00, NULL, NULL, 'ACTIVE', NULL, NULL, 3104, @p1 - INTERVAL 5 DAY),
(3105, @d1, 9, 3101, 480.00, 0.00, 500.00, NULL, NULL, 'ACTIVE', NULL, NULL, 3105, CURDATE() - INTERVAL 2 DAY + INTERVAL 11 HOUR),
(3106, @d2, 12, 3102, 480.00, 0.00, 500.00, NULL, NULL, 'ACTIVE', NULL, NULL, 3106, CURDATE() - INTERVAL 1 DAY + INTERVAL 12 HOUR);

UPDATE booking SET reserved_at = TIMESTAMP(@d1, '14:00:00') WHERE id IN (11, 12);
INSERT INTO `booking` (`id`, `reserved_at`, `duration_hours`, `pass_id`, `facility_id`, `booked_by`, `status`, `cancelled_at`, `cancel_event_id`) VALUES
(3101, TIMESTAMP(@d1, '18:00:00'), 1, 6, 11, 1, 'ACTIVE', NULL, NULL),
(3102, TIMESTAMP(@d2, '10:00:00'), 1, 15, 11, 10, 'ACTIVE', NULL, NULL);
UPDATE `pass` SET remaining_uses = 3 WHERE id IN (6, 15);

INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES
(3101, 'Fútbol sala adultos', 'COURSE', CURDATE() - INTERVAL 30 DAY, CURDATE() + INTERVAL 90 DAY, '20:00:00', 60, 126, 14, 13, 34);
