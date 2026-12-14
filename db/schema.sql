-- NeonBus schema (MySQL 8 / InnoDB). Run automatically on startup; safe to re-run.

CREATE TABLE IF NOT EXISTS users (
  id            CHAR(36)     PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,
  salt          VARCHAR(40)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  phone         VARCHAR(15)  NOT NULL DEFAULT '',
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS buses (
  id          VARCHAR(20)  PRIMARY KEY,
  name        VARCHAR(80)  NOT NULL,
  model       VARCHAR(80)  NOT NULL,
  reg_no      VARCHAR(20)  NOT NULL UNIQUE,
  bus_type    VARCHAR(10)  NOT NULL,
  departure   CHAR(5)      NOT NULL,          -- departure time from the FIRST stop
  base_fare   INT          NOT NULL,          -- price for the full route (before type multiplier)
  total_seats INT          NOT NULL,
  rating      DECIMAL(2,1) NOT NULL,
  color       VARCHAR(9)   NOT NULL
) ENGINE=InnoDB;

-- Ordered stops of each bus. offset_min = minutes after the first departure, km = distance from the origin.
-- A passenger can board at any stop and get off at any LATER stop; fare is proportional to the km travelled.
CREATE TABLE IF NOT EXISTS bus_stops (
  bus_id     VARCHAR(20) NOT NULL,
  position   INT         NOT NULL,
  city       VARCHAR(60) NOT NULL,
  offset_min INT         NOT NULL,
  km         INT         NOT NULL,
  point      VARCHAR(80) NOT NULL DEFAULT '',   -- pick-up / drop point inside the city
  PRIMARY KEY (bus_id, position),
  INDEX idx_city (city),
  FOREIGN KEY (bus_id) REFERENCES buses(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bus_features (
  bus_id   VARCHAR(20) NOT NULL,
  position INT         NOT NULL,
  feature  VARCHAR(60) NOT NULL,
  PRIMARY KEY (bus_id, position),
  FOREIGN KEY (bus_id) REFERENCES buses(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
  id          VARCHAR(12) PRIMARY KEY,
  user_id     CHAR(36)    NOT NULL,
  bus_id      VARCHAR(20) NOT NULL,
  travel_date DATE        NOT NULL,           -- date the passenger boards
  trip_date   DATE        NOT NULL,           -- date the bus left its first stop (the "run")
  from_pos    INT         NOT NULL,           -- boarding stop position
  to_pos      INT         NOT NULL,           -- drop-off stop position
  amount      INT         NOT NULL,
  contact_phone VARCHAR(15) NOT NULL,
  contact_email VARCHAR(150) NOT NULL,
  status      VARCHAR(12) NOT NULL DEFAULT 'CONFIRMED',
  from_point  VARCHAR(80) NOT NULL DEFAULT '',
  to_point    VARCHAR(80) NOT NULL DEFAULT '',
  created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (bus_id)  REFERENCES buses(id),
  INDEX idx_user (user_id, travel_date)
) ENGINE=InnoDB;

-- One row per seat. A seat is taken for a stretch [from_pos, to_pos). Two live rows on the same bus run and
-- seat must not overlap; the app enforces this inside a transaction that first locks the bus row (FOR UPDATE).
CREATE TABLE IF NOT EXISTS booking_seats (
  booking_id     VARCHAR(12) NOT NULL,
  bus_id         VARCHAR(20) NOT NULL,
  trip_date      DATE        NOT NULL,
  from_pos       INT         NOT NULL,
  to_pos         INT         NOT NULL,
  seat_no        INT         NOT NULL,
  passenger_name VARCHAR(60) NOT NULL,
  age            TINYINT UNSIGNED NOT NULL,
  gender         CHAR(1)     NOT NULL,
  active         TINYINT     NOT NULL DEFAULT 1,   -- 0 once the booking is cancelled
  PRIMARY KEY (booking_id, seat_no),
  INDEX idx_seat (bus_id, trip_date, seat_no, active),
  FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- One active password-reset code per user. Only a salted hash of the 6-digit code is stored.
CREATE TABLE IF NOT EXISTS password_resets (
  user_id    CHAR(36)    PRIMARY KEY,
  salt       VARCHAR(40) NOT NULL,
  code_hash  VARCHAR(100) NOT NULL,
  expires_at BIGINT      NOT NULL,           -- epoch milliseconds
  attempts   INT         NOT NULL DEFAULT 0,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
