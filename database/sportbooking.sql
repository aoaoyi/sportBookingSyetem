-- =====================================================================
--  Campus Sports Facility Booking System  -  MySQL database script
--  Database: sportbooking   (same name as DBUtil.java)
--
--  How to use: open this file in MySQL Workbench and run it once
--  (lightning button). It drops the old database, creates all tables
--  again and inserts sample data. Re-run it after every git pull that
--  changes this file.
-- =====================================================================

DROP DATABASE IF EXISTS sportbooking;
CREATE DATABASE sportbooking CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sportbooking;

-- ---------------------------------------------------------------------
-- 1. accounts : parent table of users and admins (login data)
-- ---------------------------------------------------------------------
CREATE TABLE accounts (
    account_id   INT AUTO_INCREMENT PRIMARY KEY,
    email        VARCHAR(100) NOT NULL UNIQUE,
    password     VARCHAR(255) NOT NULL,          -- stored as a hash, never plain text
    full_name    VARCHAR(100) NOT NULL,
    phone        VARCHAR(20)  NOT NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. users : normal users (students / staff), inherit accounts (ISA)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    account_id   INT PRIMARY KEY,
    student_id   VARCHAR(20) NOT NULL UNIQUE,    -- student / staff ID
    CONSTRAINT fk_users_account FOREIGN KEY (account_id)
        REFERENCES accounts(account_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. admins : administrators, inherit accounts (ISA)
-- ---------------------------------------------------------------------
CREATE TABLE admins (
    account_id   INT PRIMARY KEY,
    staff_id     VARCHAR(20) NOT NULL UNIQUE,
    CONSTRAINT fk_admins_account FOREIGN KEY (account_id)
        REFERENCES accounts(account_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. facility_categories : Racket Sports, Team Sports, Fitness, Aquatic
-- ---------------------------------------------------------------------
CREATE TABLE facility_categories (
    category_id  INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(50) NOT NULL UNIQUE,
    description  VARCHAR(255)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. facilities : bookable facilities (courts, pool, gym ...)
-- ---------------------------------------------------------------------
CREATE TABLE facilities (
    facility_id    INT AUTO_INCREMENT PRIMARY KEY,
    category_id    INT NOT NULL,
    name           VARCHAR(100) NOT NULL,
    location       VARCHAR(150) NOT NULL,
    capacity       INT NOT NULL,
    rate_per_hour  DECIMAL(8,2) NOT NULL,                       -- RM
    status         ENUM('available','unavailable') NOT NULL DEFAULT 'available',
    open_time      TIME NOT NULL,
    close_time     TIME NOT NULL,
    facility_rules TEXT,
    graph          VARCHAR(255),                                -- image path
    description    TEXT,
    CONSTRAINT chk_facility_capacity CHECK (capacity > 0),
    CONSTRAINT chk_facility_rate     CHECK (rate_per_hour >= 0),
    CONSTRAINT chk_facility_hours    CHECK (close_time > open_time),
    CONSTRAINT fk_facility_category FOREIGN KEY (category_id)
        REFERENCES facility_categories(category_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. time_slots : fixed slots of each facility
-- ---------------------------------------------------------------------
CREATE TABLE time_slots (
    slot_id      INT AUTO_INCREMENT PRIMARY KEY,
    facility_id  INT NOT NULL,
    start_time   TIME NOT NULL,
    end_time     TIME NOT NULL,
    status       ENUM('available','unavailable') NOT NULL DEFAULT 'available',
    CONSTRAINT chk_slot_time CHECK (end_time > start_time),
    CONSTRAINT fk_slot_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. equipment : rentable items (rackets, shuttlecocks, balls ...)
-- ---------------------------------------------------------------------
CREATE TABLE equipment (
    equipment_id INT AUTO_INCREMENT PRIMARY KEY,
    category_id  INT,                                           -- category it applies to
    name         VARCHAR(100) NOT NULL,
    unit_fee     DECIMAL(8,2) NOT NULL,                         -- RM
    quantity     INT NOT NULL DEFAULT 0,                        -- loanable stock (total items owned)
    status       ENUM('available','unavailable') NOT NULL DEFAULT 'available', -- available if quantity > 0
    graph        VARCHAR(255),
    description  TEXT,
    CONSTRAINT chk_equipment_fee CHECK (unit_fee >= 0),
    CONSTRAINT chk_equipment_qty CHECK (quantity >= 0),
    CONSTRAINT fk_equipment_category FOREIGN KEY (category_id)
        REFERENCES facility_categories(category_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. bookings
--    Pending -> (paid) Confirmed -> (finished) Completed ; or Cancelled
--    "booking_date not earlier than today" is checked in Java (BookingDAO)
-- ---------------------------------------------------------------------
CREATE TABLE bookings (
    booking_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id      INT NOT NULL,
    facility_id  INT NOT NULL,
    booking_date DATE NOT NULL,
    total_fee    DECIMAL(10,2) NOT NULL,
    status       ENUM('Pending','Confirmed','Cancelled','Completed') NOT NULL DEFAULT 'Pending',
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,   -- when the booking was made
    paid_at      DATETIME NULL,                                 -- when it was paid
    CONSTRAINT chk_booking_fee CHECK (total_fee >= 0),
    CONSTRAINT fk_booking_user FOREIGN KEY (user_id)
        REFERENCES users(account_id),
    CONSTRAINT fk_booking_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. booking_slots : Booking M:N TimeSlot  (ERD "includes")
-- ---------------------------------------------------------------------
CREATE TABLE booking_slots (
    booking_id   INT NOT NULL,
    slot_id      INT NOT NULL,
    PRIMARY KEY (booking_id, slot_id),
    CONSTRAINT fk_bs_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(booking_id) ON DELETE CASCADE,
    CONSTRAINT fk_bs_slot FOREIGN KEY (slot_id)
        REFERENCES time_slots(slot_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. booking_equipment : Booking M:N Equipment  (ERD "rents")
-- ---------------------------------------------------------------------
CREATE TABLE booking_equipment (
    booking_id   INT NOT NULL,
    equipment_id INT NOT NULL,
    quantity     INT NOT NULL,
    PRIMARY KEY (booking_id, equipment_id),
    CONSTRAINT chk_be_quantity CHECK (quantity > 0),
    CONSTRAINT fk_be_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(booking_id) ON DELETE CASCADE,
    CONSTRAINT fk_be_equipment FOREIGN KEY (equipment_id)
        REFERENCES equipment(equipment_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 11. reviews
-- ---------------------------------------------------------------------
CREATE TABLE reviews (
    review_id    INT AUTO_INCREMENT PRIMARY KEY,
    user_id      INT NOT NULL,
    facility_id  INT NOT NULL,
    rating       TINYINT NOT NULL,
    comment      VARCHAR(500),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id)
        REFERENCES users(account_id) ON DELETE CASCADE,
    CONSTRAINT fk_review_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 12. announcements : homepage notices
-- ---------------------------------------------------------------------
CREATE TABLE announcements (
    announcement_id INT AUTO_INCREMENT PRIMARY KEY,
    admin_id        INT NOT NULL,
    facility_id     INT NULL,
    title           VARCHAR(150) NOT NULL,
    content         TEXT NOT NULL,
    start_date      DATE NOT NULL,
    end_date        DATE NOT NULL,
    CONSTRAINT chk_announcement_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_ann_admin FOREIGN KEY (admin_id)
        REFERENCES admins(account_id),
    CONSTRAINT fk_ann_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 13. faqs
-- ---------------------------------------------------------------------
CREATE TABLE faqs (
    faq_id       INT AUTO_INCREMENT PRIMARY KEY,
    admin_id     INT NOT NULL,
    question     VARCHAR(255) NOT NULL,
    answer       TEXT NOT NULL,
    category     VARCHAR(50) NOT NULL,
    CONSTRAINT fk_faq_admin FOREIGN KEY (admin_id)
        REFERENCES admins(account_id)
) ENGINE=InnoDB;

-- =====================================================================
--  SAMPLE DATA
--  Test accounts (password is stored as SHA-256):
--    admin : admin@xmu.edu.my       / Admin@123
--    user  : weiming.tan@xmu.edu.my / User@123   (all sample users use User@123)
-- =====================================================================

INSERT INTO accounts (account_id, email, password, full_name, phone) VALUES
  (1, 'admin@xmu.edu.my', 'e86f78a8a3caf0b60d8e74e5942aa6d86dc150cd3c03338aef25b7d2d7e3acc7', 'System Admin', '0123456789'),
  (2, 'weiming.tan@xmu.edu.my', '3e7c19576488862816f13b512cacf3e4ba97dd97243ea0bd6a2ad1642d86ba72', 'Tan Wei Ming', '0161234567'),
  (3, 'aisyah.nur@xmu.edu.my', '3e7c19576488862816f13b512cacf3e4ba97dd97243ea0bd6a2ad1642d86ba72', 'Nur Aisyah', '0172345678'),
  (4, 'jiahui.lim@xmu.edu.my', '3e7c19576488862816f13b512cacf3e4ba97dd97243ea0bd6a2ad1642d86ba72', 'Lim Jia Hui', '0183456789'),
  (5, 'rajesh.kumar@xmu.edu.my', '3e7c19576488862816f13b512cacf3e4ba97dd97243ea0bd6a2ad1642d86ba72', 'Rajesh Kumar', '0194567890'),
  (6, 'xiao.chen@xmu.edu.my', '3e7c19576488862816f13b512cacf3e4ba97dd97243ea0bd6a2ad1642d86ba72', 'Chen Xiao', '0115678901');

INSERT INTO admins (account_id, staff_id) VALUES
  (1, 'STF0001');

INSERT INTO users (account_id, student_id) VALUES
  (2, 'SWE2309001'),
  (3, 'SWE2309002'),
  (4, 'CST2309015'),
  (5, 'STF0042'),
  (6, 'SWE2309030');

INSERT INTO facility_categories (category_id, name, description) VALUES
  (1, 'Racket Sports', 'Badminton, tennis and other racket games'),
  (2, 'Team Sports', 'Futsal, basketball and other team games'),
  (3, 'Fitness', 'Gym and fitness training'),
  (4, 'Aquatic', 'Swimming and water activities');

INSERT INTO facilities (facility_id, category_id, name, location, capacity, rate_per_hour, status, open_time, close_time, facility_rules, graph, description) VALUES
  (1, 1, 'Badminton Court 1', 'Sports Complex, Level 1', 4, 10.0, 'available', '08:00:00', '22:00:00', 'Non-marking shoes only. Max 4 players per court. Arrive 5 minutes early.', 'images/badminton1.jpg', 'Indoor wooden-floor badminton court with LED lighting.'),
  (2, 1, 'Badminton Court 2', 'Sports Complex, Level 1', 4, 10.0, 'unavailable', '08:00:00', '22:00:00', 'Non-marking shoes only. Max 4 players per court. Arrive 5 minutes early.', 'images/badminton2.jpg', 'Indoor badminton court next to Court 1. Closed for floor resurfacing.'),
  (3, 1, 'Tennis Court', 'Outdoor Court Area A', 4, 15.0, 'available', '08:00:00', '22:00:00', 'Tennis shoes required. No food on court.', 'images/tennis.jpg', 'Outdoor hard court with night lighting.'),
  (4, 2, 'Futsal Court', 'Outdoor Court Area B', 12, 40.0, 'available', '08:00:00', '22:00:00', 'Futsal shoes only. No metal studs. Max 12 players.', 'images/futsal.jpg', 'Covered futsal court with synthetic surface.'),
  (5, 2, 'Basketball Court', 'Sports Complex, Level 2', 15, 30.0, 'available', '08:00:00', '22:00:00', 'Sports shoes required. No hanging on the rim.', 'images/basketball.jpg', 'Full-size indoor basketball court.'),
  (6, 3, 'Gym', 'Sports Complex, Level 2', 30, 5.0, 'available', '07:00:00', '22:00:00', 'Bring a towel. Return weights after use. No sandals.', 'images/gym.jpg', 'Fully equipped gym with cardio and weight machines.'),
  (7, 4, 'Swimming Pool', 'Aquatic Centre', 40, 5.0, 'available', '08:00:00', '20:00:00', 'Proper swimwear required. Shower before entering. No diving in the shallow end.', 'images/pool.jpg', '25-metre outdoor pool with a lifeguard on duty.');

INSERT INTO time_slots (slot_id, facility_id, start_time, end_time, status) VALUES
  (1, 1, '08:00:00', '09:00:00', 'available'),
  (2, 1, '09:00:00', '10:00:00', 'available'),
  (3, 1, '10:00:00', '11:00:00', 'available'),
  (4, 1, '11:00:00', '12:00:00', 'available'),
  (5, 1, '12:00:00', '13:00:00', 'available'),
  (6, 1, '13:00:00', '14:00:00', 'available'),
  (7, 1, '14:00:00', '15:00:00', 'available'),
  (8, 1, '15:00:00', '16:00:00', 'available'),
  (9, 1, '16:00:00', '17:00:00', 'available'),
  (10, 1, '17:00:00', '18:00:00', 'available'),
  (11, 1, '18:00:00', '19:00:00', 'available'),
  (12, 1, '19:00:00', '20:00:00', 'available'),
  (13, 1, '20:00:00', '21:00:00', 'available'),
  (14, 1, '21:00:00', '22:00:00', 'available'),
  (15, 2, '08:00:00', '09:00:00', 'available'),
  (16, 2, '09:00:00', '10:00:00', 'available'),
  (17, 2, '10:00:00', '11:00:00', 'available'),
  (18, 2, '11:00:00', '12:00:00', 'available'),
  (19, 2, '12:00:00', '13:00:00', 'available'),
  (20, 2, '13:00:00', '14:00:00', 'available'),
  (21, 2, '14:00:00', '15:00:00', 'available'),
  (22, 2, '15:00:00', '16:00:00', 'available'),
  (23, 2, '16:00:00', '17:00:00', 'available'),
  (24, 2, '17:00:00', '18:00:00', 'available'),
  (25, 2, '18:00:00', '19:00:00', 'available'),
  (26, 2, '19:00:00', '20:00:00', 'available'),
  (27, 2, '20:00:00', '21:00:00', 'available'),
  (28, 2, '21:00:00', '22:00:00', 'available'),
  (29, 3, '08:00:00', '09:00:00', 'available'),
  (30, 3, '09:00:00', '10:00:00', 'available'),
  (31, 3, '10:00:00', '11:00:00', 'available'),
  (32, 3, '11:00:00', '12:00:00', 'available'),
  (33, 3, '12:00:00', '13:00:00', 'available'),
  (34, 3, '13:00:00', '14:00:00', 'available'),
  (35, 3, '14:00:00', '15:00:00', 'available'),
  (36, 3, '15:00:00', '16:00:00', 'available'),
  (37, 3, '16:00:00', '17:00:00', 'available'),
  (38, 3, '17:00:00', '18:00:00', 'available'),
  (39, 3, '18:00:00', '19:00:00', 'available'),
  (40, 3, '19:00:00', '20:00:00', 'available'),
  (41, 3, '20:00:00', '21:00:00', 'available'),
  (42, 3, '21:00:00', '22:00:00', 'available'),
  (43, 4, '08:00:00', '09:00:00', 'available'),
  (44, 4, '09:00:00', '10:00:00', 'available'),
  (45, 4, '10:00:00', '11:00:00', 'available'),
  (46, 4, '11:00:00', '12:00:00', 'available'),
  (47, 4, '12:00:00', '13:00:00', 'available'),
  (48, 4, '13:00:00', '14:00:00', 'available'),
  (49, 4, '14:00:00', '15:00:00', 'available'),
  (50, 4, '15:00:00', '16:00:00', 'available'),
  (51, 4, '16:00:00', '17:00:00', 'available'),
  (52, 4, '17:00:00', '18:00:00', 'available'),
  (53, 4, '18:00:00', '19:00:00', 'available'),
  (54, 4, '19:00:00', '20:00:00', 'available'),
  (55, 4, '20:00:00', '21:00:00', 'available'),
  (56, 4, '21:00:00', '22:00:00', 'available'),
  (57, 5, '08:00:00', '09:00:00', 'available'),
  (58, 5, '09:00:00', '10:00:00', 'available'),
  (59, 5, '10:00:00', '11:00:00', 'available'),
  (60, 5, '11:00:00', '12:00:00', 'available'),
  (61, 5, '12:00:00', '13:00:00', 'available'),
  (62, 5, '13:00:00', '14:00:00', 'available'),
  (63, 5, '14:00:00', '15:00:00', 'available'),
  (64, 5, '15:00:00', '16:00:00', 'available'),
  (65, 5, '16:00:00', '17:00:00', 'available'),
  (66, 5, '17:00:00', '18:00:00', 'available'),
  (67, 5, '18:00:00', '19:00:00', 'available'),
  (68, 5, '19:00:00', '20:00:00', 'available'),
  (69, 5, '20:00:00', '21:00:00', 'available'),
  (70, 5, '21:00:00', '22:00:00', 'available'),
  (71, 6, '07:00:00', '08:00:00', 'available'),
  (72, 6, '08:00:00', '09:00:00', 'available'),
  (73, 6, '09:00:00', '10:00:00', 'available'),
  (74, 6, '10:00:00', '11:00:00', 'available'),
  (75, 6, '11:00:00', '12:00:00', 'available'),
  (76, 6, '12:00:00', '13:00:00', 'available'),
  (77, 6, '13:00:00', '14:00:00', 'available'),
  (78, 6, '14:00:00', '15:00:00', 'available'),
  (79, 6, '15:00:00', '16:00:00', 'available'),
  (80, 6, '16:00:00', '17:00:00', 'available'),
  (81, 6, '17:00:00', '18:00:00', 'available'),
  (82, 6, '18:00:00', '19:00:00', 'available'),
  (83, 6, '19:00:00', '20:00:00', 'available'),
  (84, 6, '20:00:00', '21:00:00', 'available'),
  (85, 6, '21:00:00', '22:00:00', 'available'),
  (86, 7, '08:00:00', '09:00:00', 'available'),
  (87, 7, '09:00:00', '10:00:00', 'available'),
  (88, 7, '10:00:00', '11:00:00', 'available'),
  (89, 7, '11:00:00', '12:00:00', 'available'),
  (90, 7, '12:00:00', '13:00:00', 'available'),
  (91, 7, '13:00:00', '14:00:00', 'available'),
  (92, 7, '14:00:00', '15:00:00', 'available'),
  (93, 7, '15:00:00', '16:00:00', 'available'),
  (94, 7, '16:00:00', '17:00:00', 'available'),
  (95, 7, '17:00:00', '18:00:00', 'available'),
  (96, 7, '18:00:00', '19:00:00', 'available'),
  (97, 7, '19:00:00', '20:00:00', 'available');

INSERT INTO equipment (equipment_id, category_id, name, unit_fee, quantity, status, graph, description) VALUES
  (1, 1, 'Badminton Racket', 5.0, 20, 'available', 'images/eq_badminton_racket.jpg', 'Yonex badminton racket.'),
  (2, 1, 'Shuttlecock (tube of 6)', 8.0, 30, 'available', 'images/eq_shuttlecock.jpg', 'Feather shuttlecocks, one tube.'),
  (3, 1, 'Tennis Racket', 8.0, 10, 'available', 'images/eq_tennis_racket.jpg', 'Adult tennis racket.'),
  (4, 1, 'Tennis Balls (can of 3)', 6.0, 15, 'available', 'images/eq_tennis_balls.jpg', 'Pressurised tennis balls.'),
  (5, 2, 'Futsal Ball', 5.0, 6, 'available', 'images/eq_futsal_ball.jpg', 'Size 4 futsal ball.'),
  (6, 2, 'Basketball', 5.0, 8, 'available', 'images/eq_basketball.jpg', 'Size 7 basketball.'),
  (7, 4, 'Swimming Goggles', 3.0, 12, 'available', 'images/eq_goggles.jpg', 'Anti-fog swimming goggles.'),
  (8, 3, 'Towel', 2.0, 25, 'available', 'images/eq_towel.jpg', 'Gym towel.');

INSERT INTO bookings (booking_id, user_id, facility_id, booking_date, total_fee, status, created_at, paid_at) VALUES
  (1, 2, 1, '2026-11-20', 38.0, 'Completed', '2026-11-18 20:10:00', '2026-11-18 20:15:00'),
  (2, 3, 4, '2026-11-22', 45.0, 'Completed', '2026-11-19 09:30:00', '2026-11-19 09:40:00'),
  (3, 4, 6, '2026-11-25', 7.0, 'Completed', '2026-11-24 22:00:00', '2026-11-24 22:05:00'),
  (4, 5, 5, '2026-11-28', 60.0, 'Cancelled', '2026-11-21 13:15:00', '2026-11-21 13:20:00'),
  (5, 6, 7, '2026-12-01', 8.0, 'Completed', '2026-11-30 18:40:00', '2026-11-30 18:45:00'),
  (6, 2, 3, '2026-12-03', 37.0, 'Completed', '2026-12-01 12:00:00', '2026-12-01 12:10:00'),
  (7, 6, 6, '2026-12-12', 5.0, 'Cancelled', '2026-12-04 10:00:00', NULL),
  (8, 3, 1, '2027-01-08', 28.0, 'Confirmed', '2026-12-05 21:00:00', '2026-12-05 21:10:00'),
  (9, 4, 4, '2027-01-09', 40.0, 'Confirmed', '2026-12-05 21:30:00', '2026-12-05 21:35:00'),
  (10, 5, 5, '2027-01-10', 65.0, 'Confirmed', '2026-12-06 09:00:00', '2026-12-06 09:05:00'),
  (11, 2, 1, '2027-01-15', 30.0, 'Confirmed', '2026-12-06 10:20:00', '2026-12-06 10:30:00'),
  (12, 3, 7, '2027-01-16', 8.0, 'Confirmed', '2026-12-06 11:00:00', '2026-12-06 11:05:00');

-- A booking that is still waiting for payment (Pending).
-- Dates use NOW() / CURDATE(), so it is always "1 hour ago, for 3 days later" whenever this script is run;
-- with fixed dates it would be older than 24 h and the scheduler would cancel it at once.
INSERT INTO bookings (booking_id, user_id, facility_id, booking_date, total_fee, status, created_at, paid_at) VALUES
  (13, 2, 3, CURDATE() + INTERVAL 3 DAY, 52.0, 'Pending', NOW() - INTERVAL 1 HOUR, NULL);

INSERT INTO booking_slots (booking_id, slot_id) VALUES
  (1, 11),
  (1, 12),
  (2, 55),
  (3, 71),
  (4, 66),
  (4, 67),
  (5, 87),
  (6, 37),
  (7, 72),
  (8, 12),
  (8, 13),
  (9, 53),
  (10, 59),
  (10, 60),
  (11, 13),
  (11, 14),
  (12, 88);

-- Pending booking 13: Tennis Court 10:00-12:00
INSERT INTO booking_slots (booking_id, slot_id) VALUES
  (13, 31),
  (13, 32);

INSERT INTO booking_equipment (booking_id, equipment_id, quantity) VALUES
  (1, 1, 2),
  (1, 2, 1),
  (2, 5, 1),
  (3, 8, 1),
  (5, 7, 1),
  (6, 3, 2),
  (6, 4, 1),
  (8, 2, 1),
  (10, 6, 1),
  (11, 1, 2),
  (12, 7, 1);

-- Pending booking 13: 2 tennis rackets + 1 can of balls  (2 h x RM15 + 2 x RM8 + 1 x RM6 = RM52)
INSERT INTO booking_equipment (booking_id, equipment_id, quantity) VALUES
  (13, 3, 2),
  (13, 4, 1);

INSERT INTO reviews (review_id, user_id, facility_id, rating, comment) VALUES
  (1, 2, 1, 5, 'Clean court and good lighting.'),
  (2, 3, 4, 4, 'Nice surface, a bit hot in the afternoon.'),
  (3, 4, 6, 5, 'Well-maintained machines.'),
  (4, 6, 7, 4, 'Pool was clean, lifeguard very helpful.'),
  (5, 2, 3, 3, 'Court is fine but one light was flickering.');

INSERT INTO announcements (announcement_id, admin_id, facility_id, title, content, start_date, end_date) VALUES
  (1, 1, 2, 'Badminton Court 2 Under Maintenance', 'Badminton Court 2 is closed for floor resurfacing. Please book Court 1 instead.', '2026-12-01', '2027-01-31'),
  (2, 1, 4, 'Inter-Faculty Futsal Tournament', 'The Futsal Court is reserved for the tournament on 20 December 2026. No bookings that day.', '2026-12-10', '2026-12-20'),
  (3, 1, NULL, 'New Year Operating Hours', 'All facilities will close at 18:00 on 31 December 2026.', '2026-12-20', '2026-12-31');

INSERT INTO faqs (faq_id, admin_id, question, answer, category) VALUES
  (1, 1, 'How do I book a facility?', 'Log in, open the Availability & Booking page, choose a facility and a date, select the available time slot(s) and any equipment, then confirm and pay.', 'Booking'),
  (2, 1, 'Can I book more than one time slot?', 'Yes. You can select several available slots for the same facility and date in one booking.', 'Booking'),
  (3, 1, 'How long do I have to pay?', 'A new booking stays Pending for 24 hours (or until the session starts, if sooner). Unpaid bookings are cancelled automatically.', 'Payment'),
  (4, 1, 'How do I cancel a booking?', 'Open My Bookings and click Cancel on an upcoming booking. Bookings can be cancelled until 24 hours before they start.', 'Booking'),
  (5, 1, 'How is the total fee calculated?', 'Total fee = number of hours x the facility rate per hour + the rental fee of any equipment you add.', 'Payment'),
  (6, 1, 'Can I rent equipment such as rackets or balls?', 'Yes. Optional equipment can be added when you make a booking.', 'Facilities'),
  (7, 1, 'Who can register an account?', 'Current students and staff can register with their student or staff ID and email.', 'Account');
