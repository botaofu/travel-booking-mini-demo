DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS flight;

CREATE TABLE flight (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    flight_number  VARCHAR(10)    NOT NULL,
    origin         VARCHAR(3)     NOT NULL,
    destination    VARCHAR(3)     NOT NULL,
    departure_time TIMESTAMP      NOT NULL,
    price          DECIMAL(10, 2) NOT NULL,
    seat_rows      INT            NOT NULL DEFAULT 5 CHECK (seat_rows BETWEEN 1 AND 99),
    seat_cols      INT            NOT NULL DEFAULT 4 CHECK (seat_cols BETWEEN 1 AND 26)
);

CREATE TABLE booking (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    flight_id      BIGINT       NOT NULL REFERENCES flight (id),
    seat_no        VARCHAR(4)   NOT NULL,
    passenger_name VARCHAR(100) NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_flight_seat UNIQUE (flight_id, seat_no)
);
