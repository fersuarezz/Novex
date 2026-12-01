-- =====================================================================
--  Esquema de la base de datos ips (modelo docs/db-08.drawio)
--
--  * La jerarquia User <- {Employee, Admin, Client} {overlapping, complete}
--    se implementa con una tabla por clase: `user` guarda los atributos
--    comunes y `employee`, `admin` y `client` comparten su clave primaria.
--    Los roles de un usuario son las tablas en las que aparece; puede
--    aparecer en varias, y que aparezca en al menos una debe garantizarlo
--    la aplicacion.
--  * Las multiplicidades mínimas "2..*" (miembros de un equipo),
--    "1..*" (eventos de un ticket, miembros de una familia, pases de un
--    pago, facturas de un recibo y recibos de un lote) no se pueden
--    imponer con restricciones declarativas; deben validarse en la
--    aplicacion. Las facturas de un recibo son todas de su cliente.
--  * Recibos: los no generados se calculan a partir de las cuotas sin cobrar y
--    no se guardan. Se guardan al generarlos (GENERATED, sin lote); al exportarlos
--    en un lote pasan a ISSUED y despues, segun la respuesta del banco, a
--    COLLECTED o RETURNED. Solo los ISSUED, COLLECTED, RETURNED y RECLAIMED tienen lote;
--    MariaDB no permite un CHECK sobre `receipt_batch_id` por su clave foranea,
--    asi que lo garantiza la aplicacion, igual que que todos los recibos de un
--    lote sean de clientes de la entidad `receipt_batch.bank_code`. El banco
--    responde una sola vez a cada lote (`intake`, con el fichero recibido):
--    los recibos que aparecen en la respuesta pasan a RETURNED con su motivo
--    y sus facturas apuntan al `intake` (`rejected_intake_id`); el resto, a
--    COLLECTED. Un recibo RETURNED se puede reclamar una vez: pasa a RECLAIMED
--    (conserva su motivo) y su reemision queda sin generar. Al generarla se
--    guarda GENERATED, apuntando al reclamado (`reissue_of_id`), con un
--    recargo (`surcharge`) y una copia de sus
--    facturas con la misma fecha de valor, la fecha de emision del dia y un
--    `attempt` mas, para que la cuota se pueda volver a cobrar sin duplicar
--    un cobro en curso. `claim` cuenta las reclamaciones: 1 si reemite un
--    recibo que no era una reemision y una mas que el que reemite si lo era.
--    Solo las reemisiones tienen `reissue_of_id`, `surcharge` y `claim` > 0;
--    por la clave foranea, tambien lo garantiza la aplicacion. Entre que se
--    reclama y se genera, la reemision no se guarda: se calcula, como los
--    recibos no generados.
--  * Cursos (`event` de tipo COURSE): las plazas ocupadas (inscripciones
--    ACTIVE) no pueden superar `event.capacity`, y esta no puede superar
--    `facility.capacity`; lo garantiza la aplicacion. Varios cursos solo
--    pueden coincidir en una instalacion si su tipo tiene
--    `allows_concurrent_courses` y la suma de sus plazas no supera el aforo. Al cancelarse una
--    inscripcion ACTIVE, la aplicacion promociona a la primera en espera
--    (WAITLIST, por `created_at`).
--  * Reservas (`booking`): solo de instalaciones cuyo tipo no es NONE. Cada
--    una gasta un uso (`pass.remaining_uses`) de un bono del tipo de la
--    instalacion, asi que un bono puede estar en varias reservas. Empieza a una
--    hora en punto, dura 1 o 2 horas (`duration_hours`) y como mucho 72 h
--    despues de reservarla. En INDIVIDUAL cada socio tiene su reserva y caben a
--    la vez tantas como aforo tenga la instalacion. En COLLECTIVE el grupo usa
--    la instalacion en exclusiva, con una fila por miembro y el mismo
--    `booked_by`; tiene entre `facility.min_capacity` (aforo minimo) y
--    `facility.capacity` (aforo) socios. Que `min_capacity` solo se use en
--    instalaciones de tipo COLLECTIVE lo garantiza la aplicacion. Un socio
--    puede sumar como mucho 2 horas de un mismo tipo de instalacion en las
--    24 h antes y despues de cada reserva. No puede haber cursos y reservas a la vez: al crear un
--    curso, las reservas que coinciden con sus sesiones se cancelan
--    (`cancel_event_id`) y se devuelve el uso al bono con los usos extra de
--    compensacion (`booking.cancellation.club-extra-uses`). Todo ello lo garantiza
--    la aplicacion.
--  * Ordenes de reparacion (`repair_order`): las abre (`opened_at`) el
--    empleado asignado a una incidencia no cerrada y bloquean su instalacion
--    desde `starts_at` hasta `expected_end_at`, que es `starts_at` mas
--    `estimated_hours` de tiempo habil (solo cuenta el horario del club). Al
--    llegar a `expected_end_at` termina sola; cerrarla a mano antes
--    (`closed_at`) la termina en ese momento. Al abrirla o ampliarla se
--    cancelan las reservas de ese periodo y los alquileres de los dias que
--    ocupa, y no se puede reservar en el. Las sesiones de
--    cursos que coinciden con una orden se consideran canceladas mientras la
--    orden bloquee la instalacion: se calcula, no se guarda, asi que si la
--    orden se cierra antes esas sesiones vuelven a contar. Mientras este en
--    curso (desde `starts_at`) la incidencia se muestra "En reparacion" sin
--    cambiar `ticket.status`, y la instalacion sale "En reparacion" en el mapa. Mientras este en curso o programada la
--    incidencia no admite ningun cambio. Abrirla, ampliarla y cerrarla a mano
--    se registra en `ticket_event` (REPAIR_OPENED, REPAIR_EXTENDED,
--    REPAIR_CLOSED) con el periodo (`repair_starts_at`, `repair_ends_at`) y
--    las horas (`repair_hours`) de ese momento; su inicio y su fin sin
--    cerrarla a mano no se guardan, se calculan de `repair_order`.
--    Que no se solapen dos ordenes de una instalacion ni haya mas de una sin
--    terminar por incidencia lo garantiza la aplicacion.
--  * Baja de un socio (derecho de supresion): la fila de `client` se conserva
--    porque los recibos, facturas y bonos la referencian, pero se vacian sus
--    datos personales y se marca `deleted_at`; deja de ser socio aunque la fila
--    siga. Si solo era socio, su `user` se anonimiza y se desactiva; si ademas
--    es empleado o administrador, su `user` no se toca. Para que sus recibos
--    sigan siendo documentos validos, antes de anonimizarlo se copian su nombre
--    y NIF a `receipt.payer_name` y `receipt.payer_nif`, solo en los recibos que
--    aun no han cumplido el plazo de conservacion (`retention.invoices-years`);
--    una tarea diaria los borra al cumplirse. El IBAN no se conserva. Para que un socio se
--    pueda dar de baja no debe tener recibos pendientes ni reservas por venir.
--    Todo ello lo garantiza la aplicacion.
--  * Un entrenador (`employee.is_instructor`) no puede pertenecer a un
--    equipo; MariaDB no permite un CHECK sobre `team_id` por su clave
--    foranea, asi que lo garantiza la aplicacion.
--  * Alquileres a empresas externas (`facility_rental`): el administrador alquila
--    una instalacion reservable un dia entero de apertura, a partir del dia
--    siguiente, para una empresa (`company`, de la que solo se guardan nombre,
--    correo y CIF; se reutiliza en sus siguientes alquileres).
--    Solo puede haber un alquiler activo por instalacion y dia (`is_active`). No
--    se puede alquilar un dia con sesiones de cursos ni con una orden de
--    reparacion que ocupe ese dia en la instalacion, y no se pueden crear cursos
--    que caigan en un dia alquilado; lo garantiza la aplicacion. Al alquilar se
--    cancelan las reservas de socios de ese dia (`booking.cancel_rental_id`,
--    `cancel_reason` THIRD_PARTY_RENTAL) devolviendoles el uso del bono con los
--    usos extra de compensacion, y la empresa paga cada una a precio de uso
--    individual (`uses_charge`); la compensacion la asume el club. El dia del
--    alquiler la instalacion sale "Alquilada a una empresa" en el mapa. Se paga a la vez el alquiler, esas reservas y la
--    fianza (`payment_id`). Pasado el dia, el
--    administrador revisa la fianza: `deposit_deduction` es lo que se descuenta
--    (0 si da el visto bueno) y NULL mientras no la revisa. Abrir o ampliar una
--    orden de reparacion cancela los alquileres activos de la instalacion de los
--    dias que ocupa (`cancel_ticket_id`) y marca su pago como devuelto
--    (`payment.refunded_at`).
--  * Auditores (`auditor`): otro rol de la jerarquia de User. Solo leen el
--    registro de auditoria y sus resumenes. La cuenta la crea un
--    administrador con una fecha de caducidad (`expires_on`, ese dia incluido);
--    pasada la fecha ya no tiene el rol ni puede entrar. Sin contrasena no se
--    puede iniciar sesion con ella. Una cuenta caducada o sin contrasena se
--    puede volver a emitir. Todo ello lo garantiza la aplicacion.
--  * Registro de auditoria (`audit_log`): una fila por cada accion que cambia
--    datos, con quien la hizo tal como era en ese momento (nombre y roles se
--    copian, por si luego cambian). `actor_id` NULL es el sistema (acciones
--    automaticas). Es inmutable: los disparadores impiden modificar o borrar
--    filas, solo se pueden insertar.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS intake;
DROP TABLE IF EXISTS invoice;
DROP TABLE IF EXISTS receipt;
DROP TABLE IF EXISTS receipt_batch;
DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS facility_rental;
DROP TABLE IF EXISTS company;
DROP TABLE IF EXISTS `pass`;
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS event_subscription;
DROP TABLE IF EXISTS `event`;
DROP TABLE IF EXISTS workday;
DROP TABLE IF EXISTS absence_request;
DROP TABLE IF EXISTS pool_measurement;
DROP TABLE IF EXISTS repair_order;
DROP TABLE IF EXISTS ticket_event;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS facility;
DROP TABLE IF EXISTS facility_type;
DROP TABLE IF EXISTS client;
DROP TABLE IF EXISTS auditor;
DROP TABLE IF EXISTS admin;
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS family;
DROP TABLE IF EXISTS team;

CREATE TABLE team (
                      id    BIGINT        NOT NULL AUTO_INCREMENT,
                      name  VARCHAR(100)  NOT NULL,
                      PRIMARY KEY (id),
                      CONSTRAINT uq_team_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE family (
    id  BIGINT  NOT NULL AUTO_INCREMENT,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE `user` (
                        id          BIGINT        NOT NULL AUTO_INCREMENT,
                        nif         VARCHAR(16)   NOT NULL,
                        name        VARCHAR(100)  NOT NULL,
                        surname     VARCHAR(150)  NOT NULL,
                        email       VARCHAR(255)  NOT NULL,
                        active      BOOLEAN       NOT NULL DEFAULT TRUE,
                        PRIMARY KEY (id),
                        CONSTRAINT uq_user_nif   UNIQUE (nif),
                        CONSTRAINT uq_user_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE employee (
    id             BIGINT   NOT NULL,
    team_id        BIGINT   NULL,
    is_instructor  BOOLEAN  NOT NULL DEFAULT FALSE
                   COMMENT 'Entrenador: imparte cursos, no resuelve incidencias ni cubre instalaciones',
    PRIMARY KEY (id),
    CONSTRAINT fk_employee_user
        FOREIGN KEY (id) REFERENCES `user` (id)
            ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_employee_team
        FOREIGN KEY (team_id) REFERENCES team (id)
            ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE admin (
    id  BIGINT  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_user
        FOREIGN KEY (id) REFERENCES `user` (id)
            ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE auditor (
    id             BIGINT        NOT NULL,
    password_hash  VARCHAR(255)  NULL COMMENT 'Contrasena de la cuenta (PBKDF2); NULL si no se ha emitido',
    expires_on     DATE          NOT NULL COMMENT 'Ultimo dia en que la cuenta se puede usar',
    deleted_at     TIMESTAMP     NULL DEFAULT NULL
        COMMENT 'Cuando se elimino la cuenta: la fila se conserva y se recupera si se vuelve a dar de alta',
    PRIMARY KEY (id),
    CONSTRAINT fk_auditor_user
        FOREIGN KEY (id) REFERENCES `user` (id)
            ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE client (
    id          BIGINT       NOT NULL,
    birth_date  DATE         NULL COMMENT 'NULL solo si el socio se dio de baja',
    iban        VARCHAR(34)  NULL COMMENT 'NULL solo si el socio se dio de baja',
    family_id   BIGINT       NULL,
    password_hash      VARCHAR(255) NULL COMMENT 'Contrasena del socio (PBKDF2); NULL si no se registro en la aplicacion',
    terms_accepted_at  TIMESTAMP    NULL DEFAULT NULL COMMENT 'Cuando acepto los terminos y condiciones al registrarse',
    accepts_communications BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT 'Consentimiento opcional para comunicaciones del club; el socio lo puede retirar cuando quiera (oposicion)',
    deleted_at         TIMESTAMP    NULL DEFAULT NULL
        COMMENT 'Cuando se dio de baja: la fila se conserva por sus recibos, sin datos personales y sin ser ya socio',
    booking_blocked_until TIMESTAMP NULL DEFAULT NULL
        COMMENT 'Hasta cuando no puede cancelar reservas por cancelar demasiadas veces; NULL = puede cancelar',
    PRIMARY KEY (id),
    CONSTRAINT fk_client_user
        FOREIGN KEY (id) REFERENCES `user` (id)
            ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_client_family
        FOREIGN KEY (family_id) REFERENCES family (id)
            ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE facility_type (
    name       VARCHAR(50)  NOT NULL,
    book_type ENUM('NONE', 'INDIVIDUAL', 'COLLECTIVE') NOT NULL COMMENT 'NONE: no se reserva',
    allows_concurrent_courses  BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT 'Si admite varios cursos a la vez mientras sus plazas sumen como mucho el aforo',
    PRIMARY KEY (name)
) ENGINE = InnoDB;

CREATE TABLE facility (
                          id        BIGINT        NOT NULL AUTO_INCREMENT,
                          name      VARCHAR(150)  NOT NULL,
                          type      VARCHAR(50)   NOT NULL,
                          capacity  INTEGER       NOT NULL COMMENT 'Aforo maximo de la instalacion',
                          team_id   BIGINT        NULL,
                          min_capacity INTEGER    NULL COMMENT 'Aforo minimo de una reserva en grupo; NULL = 2. Solo en tipos COLLECTIVE',
                          latitude   DECIMAL(9, 6) NULL COMMENT 'Centro de la instalacion en el mapa (grados, WGS84)',
                          longitude  DECIMAL(9, 6) NULL COMMENT 'Centro de la instalacion en el mapa (grados, WGS84)',
                          outline    JSON          NULL COMMENT 'Contorno en el mapa: [[lat, lng], ...]',
                          PRIMARY KEY (id),
                          CONSTRAINT uq_facility_name UNIQUE (name),
                          CONSTRAINT chk_facility_capacity CHECK (capacity > 0),
                          CONSTRAINT chk_facility_min_capacity
                              CHECK (min_capacity IS NULL OR (min_capacity >= 2 AND min_capacity <= capacity)),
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
                            FOREIGN KEY (assignee_id) REFERENCES employee (id)
                                ON DELETE SET NULL ON UPDATE CASCADE,
                        CONSTRAINT uq_ticket_open_per_facility_type_day
                            UNIQUE (facility_id, type, opened_on, is_open)
) ENGINE = InnoDB;

CREATE TABLE ticket_event (
                              id                    BIGINT     NOT NULL AUTO_INCREMENT,
                              type                  ENUM('CREATED', 'STATUS_CHANGED', 'ASSIGNED', 'COMMENTED', 'REPORTED', 'CLOSED',
                                                         'REPAIR_OPENED', 'REPAIR_EXTENDED', 'REPAIR_CLOSED') NOT NULL,
                              from_status           ENUM('OPEN', 'ASSIGNED', 'PENDING_RESPONSE', 'CLOSED') NULL,
                              to_status             ENUM('OPEN', 'ASSIGNED', 'PENDING_RESPONSE', 'CLOSED') NULL,
                              comment               TEXT       NULL,
                              created_at            TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              ticket_id             BIGINT     NOT NULL,
                              actor_id              BIGINT     NULL,
                              previous_assignee_id  BIGINT     NULL,
                              new_assignee_id       BIGINT     NULL,
                              pool_measurement_id   BIGINT     NULL,
                              repair_starts_at      DATETIME   NULL,
                              repair_ends_at        DATETIME   NULL,
                              repair_hours          INTEGER    NULL,
                              PRIMARY KEY (id),
                              CONSTRAINT uq_ticket_event_measurement UNIQUE (pool_measurement_id),
                              CONSTRAINT fk_ticket_event_ticket
                                  FOREIGN KEY (ticket_id) REFERENCES ticket (id)
                                      ON DELETE CASCADE ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_actor
                                  FOREIGN KEY (actor_id) REFERENCES `user` (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_previous_assignee
                                  FOREIGN KEY (previous_assignee_id) REFERENCES employee (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_new_assignee
                                  FOREIGN KEY (new_assignee_id) REFERENCES employee (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE,
                              CONSTRAINT fk_ticket_event_measurement
                                  FOREIGN KEY (pool_measurement_id) REFERENCES pool_measurement (id)
                                      ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE repair_order (
    id               BIGINT    NOT NULL AUTO_INCREMENT,
    ticket_id        BIGINT    NOT NULL,
    facility_id      BIGINT    NOT NULL,
    opened_by        BIGINT    NULL,
    actions          TEXT      NOT NULL,
    estimated_hours  INTEGER   NOT NULL,
    opened_at        DATETIME  NOT NULL,
    starts_at        DATETIME  NOT NULL,
    expected_end_at  DATETIME  NOT NULL,
    closed_at        DATETIME  NULL,
    closed_by        BIGINT    NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_repair_order_ticket
        FOREIGN KEY (ticket_id) REFERENCES ticket (id)
            ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_repair_order_facility
        FOREIGN KEY (facility_id) REFERENCES facility (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_repair_order_opened_by
        FOREIGN KEY (opened_by) REFERENCES employee (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_repair_order_closed_by
        FOREIGN KEY (closed_by) REFERENCES `user` (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_repair_order_hours CHECK (estimated_hours > 0),
    CONSTRAINT chk_repair_order_end CHECK (expected_end_at > starts_at),
    CONSTRAINT chk_repair_order_closed CHECK (closed_at IS NULL OR closed_at >= opened_at),
    INDEX idx_repair_order_facility_time (facility_id, starts_at, expected_end_at)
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
                                      FOREIGN KEY (user_id) REFERENCES employee (id)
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
        FOREIGN KEY (requester_id) REFERENCES employee (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_absence_request_approver
        FOREIGN KEY (approver_id) REFERENCES admin (id)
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
                             FOREIGN KEY (user_id) REFERENCES employee (id)
                                 ON DELETE CASCADE ON UPDATE CASCADE,
                         CONSTRAINT chk_workday_active_days CHECK (activeDays <= 127),
                         CONSTRAINT chk_workday_contract_dates CHECK (
                             contractEndDate >= contractStartDate
                             )
) ENGINE = InnoDB;

CREATE TABLE `event` (
    id             BIGINT            NOT NULL AUTO_INCREMENT,
    name           VARCHAR(150)      NOT NULL,
    -- De momento solo hay cursos
    type           ENUM('COURSE') NOT NULL,
    start_date     DATE              NOT NULL,
    end_date       DATE              NOT NULL,
    start_time     TIME              NOT NULL,
    duration_min   INTEGER           NOT NULL,
    active_days    TINYINT UNSIGNED  NOT NULL,
    capacity       INTEGER           NOT NULL,
    facility_id    BIGINT            NOT NULL,
    instructor_id  BIGINT            NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_facility
        FOREIGN KEY (facility_id) REFERENCES facility (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_event_instructor
        FOREIGN KEY (instructor_id) REFERENCES employee (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_event_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_event_duration CHECK (duration_min > 0),
    CONSTRAINT chk_event_active_days CHECK (active_days > 0 AND active_days <= 126 AND (active_days & 1) = 0),
    CONSTRAINT chk_event_capacity CHECK (capacity > 0),
    INDEX idx_event_facility_dates (facility_id, start_date, end_date),
    INDEX idx_event_instructor_dates (instructor_id, start_date, end_date)
) ENGINE = InnoDB;

CREATE TABLE event_subscription (
    id            BIGINT     NOT NULL AUTO_INCREMENT,
    status        ENUM('ACTIVE', 'WAITLIST', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Orden de la lista de espera',
    cancelled_at  TIMESTAMP  NULL DEFAULT NULL,
    event_id      BIGINT     NOT NULL,
    client_id     BIGINT     NOT NULL,
    is_current    TINYINT AS (IF(status <> 'CANCELLED', 1, NULL)) PERSISTENT,
    PRIMARY KEY (id),
    CONSTRAINT uq_event_subscription_current UNIQUE (event_id, client_id, is_current),
    CONSTRAINT fk_event_subscription_event
        FOREIGN KEY (event_id) REFERENCES `event` (id)
            ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_event_subscription_client
        FOREIGN KEY (client_id) REFERENCES client (id)
            ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_event_subscription_cancelled CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
    INDEX idx_event_subscription_queue (event_id, status, created_at, id)
) ENGINE = InnoDB;

CREATE TABLE payment (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    amount      DECIMAL(10, 2) NOT NULL,
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    refunded_at TIMESTAMP      NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_payment_amount CHECK (amount >= 0)
) ENGINE = InnoDB;

CREATE TABLE `pass` (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    remaining_uses INT          NOT NULL,
    price          DECIMAL(10, 2) NOT NULL COMMENT 'Precio base al comprarlo, sin descuentos: reparte el pago entre sus bonos',
    bought_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    facility_type  VARCHAR(50)  NOT NULL,
    client_id      BIGINT       NOT NULL,
    payment_id     BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pass_facility_type
        FOREIGN KEY (facility_type) REFERENCES facility_type (name)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pass_client
        FOREIGN KEY (client_id) REFERENCES client (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pass_payment
        FOREIGN KEY (payment_id) REFERENCES payment (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_pass_remaining_uses CHECK (remaining_uses >= 0),
    CONSTRAINT chk_pass_price CHECK (price >= 0)
) ENGINE = InnoDB;

CREATE TABLE company (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150)  NOT NULL,
    email       VARCHAR(255)  NOT NULL,
    cif         VARCHAR(16)   NOT NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_company_cif UNIQUE (cif)
) ENGINE = InnoDB;

CREATE TABLE facility_rental (
    id                   BIGINT          NOT NULL AUTO_INCREMENT,
    rental_date          DATE            NOT NULL COMMENT 'Dia alquilado, entero',
    facility_id          BIGINT          NOT NULL,
    company_id           BIGINT          NOT NULL,
    price                DECIMAL(10, 2)  NOT NULL COMMENT 'Precio del alquiler del dia, sin las reservas canceladas',
    uses_charge          DECIMAL(10, 2)  NOT NULL COMMENT 'Reservas de socios canceladas, a precio de uso individual',
    deposit              DECIMAL(10, 2)  NOT NULL COMMENT 'Fianza',
    deposit_deduction    DECIMAL(10, 2)  NULL COMMENT 'Lo que se descuenta de la fianza; NULL mientras no se revisa',
    deposit_resolved_at  TIMESTAMP       NULL DEFAULT NULL,
    status               ENUM('ACTIVE', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    cancelled_at         TIMESTAMP       NULL DEFAULT NULL,
    cancel_ticket_id     BIGINT          NULL COMMENT 'Incidencia cuya orden de reparacion provoco la cancelacion',
    payment_id           BIGINT          NOT NULL,
    created_at           TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_active            TINYINT AS (IF(status = 'ACTIVE', 1, NULL)) PERSISTENT,
    PRIMARY KEY (id),
    CONSTRAINT uq_facility_rental_active_day UNIQUE (facility_id, rental_date, is_active),
    CONSTRAINT fk_facility_rental_facility
        FOREIGN KEY (facility_id) REFERENCES facility (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_facility_rental_company
        FOREIGN KEY (company_id) REFERENCES company (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_facility_rental_ticket
        FOREIGN KEY (cancel_ticket_id) REFERENCES ticket (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_facility_rental_payment
        FOREIGN KEY (payment_id) REFERENCES payment (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_facility_rental_amounts CHECK (price >= 0 AND uses_charge >= 0 AND deposit >= 0),
    CONSTRAINT chk_facility_rental_deduction
        CHECK (deposit_deduction IS NULL OR (deposit_deduction >= 0 AND deposit_deduction <= deposit)),
    CONSTRAINT chk_facility_rental_resolved CHECK ((deposit_deduction IS NULL) = (deposit_resolved_at IS NULL)),
    CONSTRAINT chk_facility_rental_cancelled CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
    INDEX idx_facility_rental_facility_date (facility_id, status, rental_date)
) ENGINE = InnoDB;

CREATE TABLE booking (
    id               BIGINT     NOT NULL AUTO_INCREMENT,
    reserved_at      TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Inicio de la franja reservada',
    duration_hours   TINYINT    NOT NULL DEFAULT 1 COMMENT 'Horas que dura la reserva',
    pass_id          BIGINT     NOT NULL,
    facility_id      BIGINT     NOT NULL,
    booked_by        BIGINT     NULL COMMENT 'Socio que hizo la reserva; en grupo es el mismo para todos los miembros',
    status           ENUM('ACTIVE', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    cancelled_at     TIMESTAMP  NULL DEFAULT NULL,
    cancel_event_id  BIGINT     NULL COMMENT 'Curso que provoco la cancelacion',
    cancel_reason    ENUM('COURSE', 'REPAIR', 'THIRD_PARTY_RENTAL') NULL
        COMMENT 'Motivo por el que la cancelo el club; NULL si no la cancelo el club',
    cancelled_by_client BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Si la cancelo el propio socio; cuenta para la penalizacion',
    pass_refunded    BOOLEAN    NOT NULL DEFAULT FALSE COMMENT 'Si al cancelarla se devolvio el uso del bono',
    cancel_requested_at TIMESTAMP NULL DEFAULT NULL
        COMMENT 'En grupo: el socio pidio cancelar, pero sin el el grupo no llega al aforo minimo. Sigue activa',
    cancel_rental_id BIGINT     NULL COMMENT 'Alquiler a una empresa que provoco la cancelacion',
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_pass
        FOREIGN KEY (pass_id) REFERENCES `pass` (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_facility
        FOREIGN KEY (facility_id) REFERENCES facility (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_booked_by
        FOREIGN KEY (booked_by) REFERENCES client (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_booking_cancel_event
        FOREIGN KEY (cancel_event_id) REFERENCES `event` (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_booking_cancel_rental
        FOREIGN KEY (cancel_rental_id) REFERENCES facility_rental (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_booking_cancelled CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
    CONSTRAINT chk_booking_duration CHECK (duration_hours BETWEEN 1 AND 2),
    INDEX idx_booking_facility_time (facility_id, status, reserved_at)
) ENGINE = InnoDB;

CREATE TABLE receipt_batch (
    id          BIGINT     NOT NULL AUTO_INCREMENT COMMENT 'Numero de lote que identifica la exportacion ante el banco',
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Cuando se exporto',
    bank_code   CHAR(4)    NOT NULL COMMENT 'Entidad (digitos 5 a 8 del IBAN) de todos los clientes del lote',
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE receipt (
    id                BIGINT     NOT NULL AUTO_INCREMENT,
    created_at        TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    client_id         BIGINT     NOT NULL,
    receipt_batch_id  BIGINT     NULL COMMENT 'Lote con el que se exporto; NULL mientras no se haya exportado',
    status            ENUM('GENERATED', 'ISSUED', 'COLLECTED', 'RETURNED', 'RECLAIMED') NOT NULL
                      DEFAULT 'GENERATED',
    return_reason     VARCHAR(255) NULL COMMENT 'Motivo por el que el banco no pudo cobrarlo',
    reissue_of_id     BIGINT     NULL COMMENT 'Recibo devuelto que reemite; NULL si no es una reemision',
    claim             TINYINT UNSIGNED NOT NULL DEFAULT 0
                      COMMENT 'Reclamacion: 0 si no es una reemision, 1 la primera y una mas si reemite una reemision',
    surcharge         DECIMAL(10, 2) NULL COMMENT 'Recargo por devolucion de la reemision; NULL si no es una reemision',
    payer_name        VARCHAR(255) NULL
                      COMMENT 'Nombre del pagador al darse de baja el socio: es lo unico que identifica el recibo conservado',
    payer_nif         VARCHAR(16)  NULL COMMENT 'NIF del pagador al darse de baja el socio',
    PRIMARY KEY (id),
    CONSTRAINT uq_receipt_reissue_of UNIQUE (reissue_of_id),
    CONSTRAINT chk_receipt_return_reason
        CHECK ((status IN ('RETURNED', 'RECLAIMED')) = (return_reason IS NOT NULL)),
    CONSTRAINT chk_receipt_surcharge CHECK (surcharge >= 0),
    CONSTRAINT fk_receipt_client
        FOREIGN KEY (client_id) REFERENCES client (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_receipt_receipt_batch
        FOREIGN KEY (receipt_batch_id) REFERENCES receipt_batch (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_receipt_reissue_of
        FOREIGN KEY (reissue_of_id) REFERENCES receipt (id)
            ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE intake (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Respuesta del banco a un lote',
    date              DATE          NOT NULL COMMENT 'Cuando se cargo la respuesta: fecha de cobro o de devolucion',
    bank              VARCHAR(100)  NOT NULL,
    receipt_batch_id  BIGINT        NOT NULL,
    file_name         VARCHAR(255)  NOT NULL COMMENT 'Nombre del fichero de respuesta del banco',
    file_content      MEDIUMBLOB    NOT NULL COMMENT 'Fichero de respuesta del banco, tal como se cargo',
    PRIMARY KEY (id),
    CONSTRAINT uq_intake_receipt_batch UNIQUE (receipt_batch_id),
    CONSTRAINT fk_intake_receipt_batch
        FOREIGN KEY (receipt_batch_id) REFERENCES receipt_batch (id)
            ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE invoice (
    id                  BIGINT            NOT NULL AUTO_INCREMENT,
    issue_date          DATE              NOT NULL,
    value_date          DATE              NOT NULL,
    period              DATE              NOT NULL COMMENT 'Dia 1 del mes que se cobra',
    concept             VARCHAR(255)      NOT NULL,
    amount              DECIMAL(10, 2)    NOT NULL,
    activeDays          TINYINT UNSIGNED  NOT NULL
                        COMMENT 'Mapa de bits de dias activos, como en workday',
    client_id           BIGINT            NOT NULL,
    event_id            BIGINT            NOT NULL,
    receipt_id          BIGINT            NOT NULL,
    rejected_intake_id  BIGINT            NULL COMMENT 'Intake que rechaza la factura',
    attempt             TINYINT UNSIGNED  NOT NULL DEFAULT 1
                        COMMENT 'Vez que se cobra la cuota: 1 al generarla y una mas en cada reemision',
    PRIMARY KEY (id),
    CONSTRAINT uq_invoice_period UNIQUE (client_id, event_id, period, attempt),
    CONSTRAINT fk_invoice_client
        FOREIGN KEY (client_id) REFERENCES client (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_invoice_event
        FOREIGN KEY (event_id) REFERENCES `event` (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_invoice_receipt
        FOREIGN KEY (receipt_id) REFERENCES receipt (id)
            ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_invoice_rejected_intake
        FOREIGN KEY (rejected_intake_id) REFERENCES intake (id)
            ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_invoice_active_days CHECK (activeDays <= 127)
) ENGINE = InnoDB;

CREATE TABLE audit_log (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    occurred_at  DATETIME      NOT NULL,
    actor_id     BIGINT        NULL COMMENT 'Usuario que hizo la accion; NULL = sistema',
    actor_name   VARCHAR(255)  NULL COMMENT 'Nombre y apellidos del usuario al hacerla; NULL = sistema',
    actor_roles  VARCHAR(100)  NOT NULL COMMENT 'Roles del usuario al hacerla, separados por comas, o SYSTEM',
    module       ENUM('ECONOMIC', 'BOOKINGS', 'COURSES', 'INCIDENTS', 'FACILITIES', 'STAFF', 'CLIENTS', 'AUDIT') NOT NULL,
    action       VARCHAR(50)   NOT NULL,
    entity_type  VARCHAR(50)   NOT NULL,
    entity_id    BIGINT        NULL COMMENT 'NULL si la entidad no tiene id numerico (p. ej. un tipo de instalacion)',
    details      JSON          NULL COMMENT 'Datos de la accion: {clave: valor}',
    PRIMARY KEY (id),
    -- RESTRICT tambien al actualizar: el registro no cambia nunca (y MariaDB no admite el CHECK con CASCADE)
    CONSTRAINT fk_audit_log_actor
        FOREIGN KEY (actor_id) REFERENCES `user` (id)
            ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_audit_log_system
        CHECK ((actor_id IS NULL) = (actor_roles = 'SYSTEM')),
    INDEX idx_audit_log_occurred (occurred_at, id),
    INDEX idx_audit_log_actor (actor_id, occurred_at),
    INDEX idx_audit_log_module (module, occurred_at)
) ENGINE = InnoDB;

-- Cada disparador es una sola sentencia (sin BEGIN ... END) porque los scripts se ejecutan separando por ";"
CREATE TRIGGER trg_audit_log_no_update BEFORE UPDATE ON audit_log FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El registro de auditoria no se puede modificar';

CREATE TRIGGER trg_audit_log_no_delete BEFORE DELETE ON audit_log FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El registro de auditoria no se puede borrar';

SET FOREIGN_KEY_CHECKS = 1;
