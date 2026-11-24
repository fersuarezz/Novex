SET @d1 = IF(DAYOFWEEK(CURDATE() + INTERVAL 1 DAY) = 1, CURDATE() + INTERVAL 2 DAY, CURDATE() + INTERVAL 1 DAY);
SET @d2 = IF(DAYOFWEEK(@d1 + INTERVAL 1 DAY) = 1, @d1 + INTERVAL 2 DAY, @d1 + INTERVAL 1 DAY);

UPDATE booking SET reserved_at = TIMESTAMP(@d1, '10:00:00') WHERE id = 21;
UPDATE booking SET reserved_at = TIMESTAMP(@d2, '10:00:00') WHERE id = 20;

UPDATE repair_order
SET starts_at = NOW() - INTERVAL 3 HOUR, expected_end_at = NOW() + INTERVAL 20 MINUTE
WHERE id = 1;

UPDATE repair_order
SET estimated_hours = 6, starts_at = NOW() - INTERVAL 2 HOUR, expected_end_at = NOW() + INTERVAL 4 HOUR
WHERE id = 2;

INSERT INTO `event` (`id`, `name`, `type`, `start_date`, `end_date`, `start_time`, `duration_min`, `active_days`, `capacity`, `facility_id`, `instructor_id`) VALUES
(3001, 'Prueba órdenes: gimnasio', 'COURSE', CURDATE() - INTERVAL 30 DAY, CURDATE() + INTERVAL 90 DAY, '12:00:00', 60, 126, 20, 5, 36),
(3002, 'Prueba órdenes: piscina', 'COURSE', CURDATE() - INTERVAL 30 DAY, CURDATE() + INTERVAL 90 DAY, '19:00:00', 60, 126, 20, 2, 34);
