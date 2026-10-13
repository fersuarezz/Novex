-- Se carga despues de teams-test-data.sql
-- La 1 cubre del 2026-08-03 al 2026-08-12 y la 2 del 2026-08-05 al 2026-08-06
INSERT INTO absence_request (id, type, startDate, days, status, requester_id, approver_id) VALUES
                                                                                               (1, 'VACATION', '2026-08-03', 10, 'APPROVED',  2,  1),
                                                                                               (2, 'PERSONAL', '2026-08-05',  2, 'APPROVED',  3,  1),
                                                                                               (3, 'PERSONAL', '2026-10-09',  1, 'PENDING',   3,  NULL),
                                                                                               (4, 'VACATION', '2026-11-02',  5, 'CANCELLED', 9,  NULL),
                                                                                               (5, 'VACATION', '2026-12-21',  8, 'REJECTED',  10, 1);
