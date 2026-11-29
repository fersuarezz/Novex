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
