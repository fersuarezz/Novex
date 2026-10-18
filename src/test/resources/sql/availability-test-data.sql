-- Se carga despues de teams-test-data.sql
-- La 1 cubre del 2026-08-03 al 2026-08-12 y la 2 del 2026-08-05 al 2026-08-06
INSERT INTO absence_request (id, type, startDate, endDate, days, status, resolution_reason, requester_id, approver_id) VALUES
                                                                                               (1, 'VACATION', '2026-08-03', '2026-08-12', 10, 'APPROVED',  NULL,                          2,  1),
                                                                                               (2, 'PERSONAL', '2026-08-05', '2026-08-06',  2, 'APPROVED',  NULL,                          3,  1),
                                                                                               (3, 'PERSONAL', '2026-10-09', '2026-10-09',  1, 'PENDING',   NULL,                          3,  NULL),
                                                                                               (4, 'VACATION', '2026-11-02', '2026-11-06',  5, 'CANCELLED', NULL,                          9,  NULL),
                                                                                               (5, 'VACATION', '2026-12-21', '2026-12-28',  8, 'REJECTED',  'absencerequest.noCoverage', 10, NULL);
