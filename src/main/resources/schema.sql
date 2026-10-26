-- =====================================================================
--  * Las multiplicidades mínimas "2..*" (miembros de un equipo) y
--    "1..*" (eventos de un ticket) no se pueden imponer con
--    restricciones declarativas; deben validarse en la aplicacion.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS workday;
DROP TABLE IF EXISTS absence_request;
DROP TABLE IF EXISTS pool_measurement;
DROP TABLE IF EXISTS ticket_event;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS facility;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS team;
DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS pass;
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS facility_type;

CREATE TABLE team (
                      id    BIGINT        NOT NULL AUTO_INCREMENT,
                      name  VARCHAR(100)  NOT NULL,
                      PRIMARY KEY (id),
                      CONSTRAINT uq_team_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE `user` (
                        id       BIGINT        NOT NULL AUTO_INCREMENT,
                        nif      VARCHAR(16)   NOT NULL,
                        name     VARCHAR(100)  NOT NULL,
                        surname  VARCHAR(150)  NOT NULL,
                        email    VARCHAR(255)  NOT NULL,
                        role     ENUM('ADMIN', 'USER', 'EMPLOYEE') NOT NULL,
                        active   BOOLEAN       NOT NULL DEFAULT TRUE,
                        team_id  BIGINT        NULL,
                        PRIMARY KEY (id),
                        CONSTRAINT uq_user_nif   UNIQUE (nif),
                        CONSTRAINT uq_user_email UNIQUE (email),
                        CONSTRAINT fk_user_team
                            FOREIGN KEY (team_id) REFERENCES team (id)
                                ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE facility_type (
                               name    VARCHAR(50) NOT NULL,
                               PRIMARY KEY (name)
) ENGINE = InnoDB;

CREATE TABLE facility (
                          id       BIGINT        NOT NULL AUTO_INCREMENT,
                          name     VARCHAR(150)  NOT NULL,
                          type     VARCHAR(50)   NOT NULL,
                          team_id  BIGINT        NULL,
                          PRIMARY KEY (id),
                          CONSTRAINT uq_facility_name UNIQUE (name),
                          CONSTRAINT fk_facility_type
                              FOREIGN KEY (type) REFERENCES facility_type (name)
                                  ON DELETE RESTRICT ON UPDATE CASCADE,
                          CONSTRAINT fk_facility_team
                              FOREIGN KEY (team_id) REFERENCES team (id)
                                  ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;


CREATE TABLE ticket (
                        id           BIGINT     NOT NULL AUTO_INCREMENT,
                        type         ENUM('INCIDENT', 'MAINTENANCE', 'WATER_QUALITY') NOT NULL,
                        status       ENUM('OPEN', 'ASSIGNED', 'PENDING_RESPONSE', 'CLOSED') NOT NULL DEFAULT 'OPEN',
                        opened_on    DATE       NOT NULL DEFAULT (CURDATE()),
                        closed_at    TIMESTAMP  NULL DEFAULT NULL,
                        facility_id  BIGINT     NOT NULL,
                        assignee_id  BIGINT     NULL,
                        is_open      TINYINT AS (IF(status <> 'CLOSED', 1, NULL)) PERSISTENT,
                        PRIMARY KEY (id),
                        CONSTRAINT fk_ticket_facility
                            FOREIGN KEY (facility_id) REFERENCES facility (id)
                                ON DELETE RESTRICT ON UPDATE CASCADE,
                        CONSTRAINT fk_ticket_assignee
                            FOREIGN KEY (assignee_id) REFERENCES `user` (id)
                                ON DELETE SET NULL ON UPDATE CASCADE,
                        CONSTRAINT uq_ticket_open_per_facility_type_day
                            UNIQUE (facility_id, type, opened_on, is_open)
) ENGINE = InnoDB;

CREATE TABLE ticket_event (
                              id                    BIGINT     NOT NULL AUTO_INCREMENT,
                              type                  ENUM('CREATED', 'STATUS_CHANGED', 'ASSIGNED', 'COMMENTED', 'REPORTED', 'CLOSED') NOT NULL,
                              from_status           ENUM('OPEN', 'ASSIGNED', 'PENDING_RESPONSE', 'CLOSED') NULL,
                              to_status             ENUM('OPEN', 'ASSIGNED', 'PENDING_RESPONSE', 'CLOSED') NULL,
                              comment               TEXT       NULL,
                              created_at            TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              ticket_id             BIGINT     NOT NULL,
                              actor_id              BIGINT     NULL,
                              previous_assignee_id  BIGINT     NULL,
                              new_assignee_id       BIGINT     NULL,
                              pool_measurement_id   BIGINT     NULL,
                              PRIMARY KEY (id),
                              CONSTRAINT fk_ticket_event_ticket
                                  FOREIGN KEY (ticket_id) REFERENCES ticket (id)
                                      ON DELETE CASCADE ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_actor
                                  FOREIGN KEY (actor_id) REFERENCES `user` (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_previous_assignee
                                  FOREIGN KEY (previous_assignee_id) REFERENCES `user` (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_new_assignee
                                  FOREIGN KEY (new_assignee_id) REFERENCES `user` (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_measurement
                                  FOREIGN KEY (pool_measurement_id) REFERENCES pool_measurement (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE pool_measurement (
                                  id                BIGINT         NOT NULL AUTO_INCREMENT,
                                  ph                DECIMAL(4, 2)  NOT NULL,
                                  free_chlorine     DECIMAL(5, 2)  NOT NULL,
                                  alcalinity        DECIMAL(6, 2)  NOT NULL,
                                  cyanuric_acid     DECIMAL(6, 2)  NOT NULL,
                                  calcium_hardness  DECIMAL(6, 2)  NOT NULL,
                                  measured_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  facility_id       BIGINT         NOT NULL,
                                  user_id           BIGINT         NOT NULL,
                                  PRIMARY KEY (id),
                                  CONSTRAINT fk_pool_measurement_facility
                                      FOREIGN KEY (facility_id) REFERENCES facility (id)
                                          ON DELETE RESTRICT ON UPDATE CASCADE,
                                  CONSTRAINT fk_pool_measurement_user
                                      FOREIGN KEY (user_id) REFERENCES `user` (id)
                                          ON DELETE RESTRICT ON UPDATE CASCADE,
                                  CONSTRAINT chk_pool_measurement_ph CHECK (ph BETWEEN 0 AND 14),
                                  CONSTRAINT chk_pool_measurement_non_negative CHECK (
                                      free_chlorine >= 0 AND alcalinity >= 0
                                          AND cyanuric_acid >= 0 AND calcium_hardness >= 0
                                      )
) ENGINE = InnoDB;

CREATE TABLE absence_request (
    id                 BIGINT    NOT NULL AUTO_INCREMENT,
    type               ENUM('VACATION', 'PERSONAL') NOT NULL,
    startDate          DATE      NOT NULL,
    endDate            DATE      NOT NULL,
    days               INTEGER   NOT NULL,
    status             ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED') NOT NULL
                       DEFAULT 'PENDING',
    resolution_reason  TEXT      NULL,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at        TIMESTAMP NULL DEFAULT NULL,
    requester_id       BIGINT    NOT NULL,
    approver_id        BIGINT    NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_absence_request_requester
        FOREIGN KEY (requester_id) REFERENCES `user` (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_absence_request_approver
        FOREIGN KEY (approver_id) REFERENCES `user` (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_absence_request_days CHECK (days > 0),
    CONSTRAINT chk_absence_request_dates CHECK (endDate >= startDate),
    CONSTRAINT chk_absence_request_reason CHECK (
        status <> 'REJECTED' OR resolution_reason IS NOT NULL
    ),
    INDEX idx_absence_requester_dates (requester_id, startDate, endDate)
) ENGINE = InnoDB;

CREATE TABLE workday (
                         id                 BIGINT            NOT NULL AUTO_INCREMENT,
                         type               ENUM('FULL_TIME', 'PART_TIME') NOT NULL,
                         contractStartDate  DATE              NOT NULL,
                         contractEndDate    DATE              NOT NULL,
                         startHour          TIME              NOT NULL,
                         activeDays         TINYINT UNSIGNED  NOT NULL
                     COMMENT 'Mapa de bits de dias activos. Lunes a viernes: 01111100 = 124',
                         user_id            BIGINT            NOT NULL,
                         PRIMARY KEY (id),
                         CONSTRAINT fk_workday_user
                             FOREIGN KEY (user_id) REFERENCES `user` (id)
                                 ON DELETE CASCADE ON UPDATE CASCADE,
                         CONSTRAINT chk_workday_active_days CHECK (activeDays <= 127),
                         CONSTRAINT chk_workday_contract_dates CHECK (
                             contractEndDate >= contractStartDate
                             )
) ENGINE = InnoDB;

CREATE TABLE payment (
                         id          BIGINT         NOT NULL AUTO_INCREMENT,
                         amount      DECIMAL(10, 2) NOT NULL,
                         created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         PRIMARY KEY (id),
                         CONSTRAINT chk_payment_amount CHECK (amount >= 0)
) ENGINE = InnoDB;

CREATE TABLE pass (
                      id             BIGINT       NOT NULL AUTO_INCREMENT,
                      used           BOOLEAN      NOT NULL DEFAULT FALSE,
                      bought_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                      facility_type  VARCHAR(50)  NOT NULL,
                      user_id        BIGINT       NOT NULL,
                      payment_id     BIGINT       NOT NULL,
                      PRIMARY KEY (id),
                      CONSTRAINT fk_pass_facility_type
                          FOREIGN KEY (facility_type) REFERENCES facility_type (name)
                              ON DELETE RESTRICT ON UPDATE CASCADE,
                      CONSTRAINT fk_pass_user
                          FOREIGN KEY (user_id) REFERENCES `user` (id)
                              ON DELETE RESTRICT ON UPDATE CASCADE,
                      CONSTRAINT fk_pass_payment
                          FOREIGN KEY (payment_id) REFERENCES payment (id)
                              ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE booking (
                         id           BIGINT     NOT NULL AUTO_INCREMENT,
                         reserved_at  TIMESTAMP  NOT NULL,
                         pass_id      BIGINT     NOT NULL,
                         facility_id  BIGINT     NOT NULL,
                         PRIMARY KEY (id),
                         CONSTRAINT uq_booking_pass UNIQUE (pass_id),
                         CONSTRAINT fk_booking_pass
                             FOREIGN KEY (pass_id) REFERENCES pass (id)
                                 ON DELETE RESTRICT ON UPDATE CASCADE,
                         CONSTRAINT fk_booking_facility
                             FOREIGN KEY (facility_id) REFERENCES facility (id)
                                 ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

SET FOREIGN_KEY_CHECKS = 1;
