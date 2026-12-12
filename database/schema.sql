CREATE DATABASE IF NOT EXISTS hostelhub_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hostelhub_db;

CREATE TABLE IF NOT EXISTS students (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, full_name VARCHAR(120) NOT NULL,
 registration_no VARCHAR(40) NOT NULL UNIQUE, email VARCHAR(160) NOT NULL UNIQUE,
 phone VARCHAR(30), hostel_eligibility VARCHAR(20) NOT NULL DEFAULT 'ANY',
 password_hash VARCHAR(512) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS admins (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(60) NOT NULL UNIQUE,
 password_hash VARCHAR(512) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS hostels (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(120) NOT NULL UNIQUE, address VARCHAR(255) NOT NULL,
 gender_policy VARCHAR(30) NOT NULL DEFAULT 'ANY', created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS rooms (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, hostel_id BIGINT NOT NULL, room_number VARCHAR(30) NOT NULL,
 room_type VARCHAR(40) NOT NULL, capacity INT NOT NULL CHECK(capacity > 0),
 UNIQUE(hostel_id, room_number), FOREIGN KEY(hostel_id) REFERENCES hostels(id) ON DELETE RESTRICT
);
CREATE TABLE IF NOT EXISTS allocations (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, room_id BIGINT NOT NULL,
 status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','VACATED') NOT NULL DEFAULT 'PENDING',
 open_student_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING','APPROVED') THEN student_id ELSE NULL END) STORED,
 requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, decided_at TIMESTAMP NULL,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE RESTRICT,
 FOREIGN KEY(room_id) REFERENCES rooms(id) ON DELETE RESTRICT,
 UNIQUE KEY uq_one_open_allocation_per_student(open_student_id),
 INDEX idx_allocation_status(status), INDEX idx_allocation_room(room_id,status)
);
CREATE TABLE IF NOT EXISTS roommate_preferences (
 student_id BIGINT PRIMARY KEY, sleep_schedule VARCHAR(30) NOT NULL, study_habits VARCHAR(30) NOT NULL,
 wake_time VARCHAR(30) NOT NULL, cleanliness VARCHAR(30) NOT NULL, noise_preference VARCHAR(30) NOT NULL,
 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS roommate_requests (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, sender_id BIGINT NOT NULL, receiver_id BIGINT NOT NULL,
 sender_status ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING',
 receiver_status ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING',
 status ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING',
 pending_pair_low BIGINT GENERATED ALWAYS AS (CASE WHEN status='PENDING' THEN LEAST(sender_id,receiver_id) ELSE NULL END) STORED,
 pending_pair_high BIGINT GENERATED ALWAYS AS (CASE WHEN status='PENDING' THEN GREATEST(sender_id,receiver_id) ELSE NULL END) STORED,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(sender_id) REFERENCES students(id) ON DELETE CASCADE,
 FOREIGN KEY(receiver_id) REFERENCES students(id) ON DELETE CASCADE,
 CHECK(sender_id <> receiver_id), INDEX idx_roommate_pair(sender_id,receiver_id,status),
 UNIQUE KEY uq_pending_roommate_pair(pending_pair_low,pending_pair_high)
);
CREATE TABLE IF NOT EXISTS complaints (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL,
 category ENUM('Maintenance','Electrical','Plumbing','Cleanliness','Wi-Fi','Other') NOT NULL,
 description TEXT NOT NULL, status ENUM('SUBMITTED','IN_PROGRESS','RESOLVED','REJECTED') NOT NULL DEFAULT 'SUBMITTED',
 admin_response TEXT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE RESTRICT
);
CREATE TABLE IF NOT EXISTS room_change_requests (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, current_room_id BIGINT NOT NULL,
 requested_room_id BIGINT NOT NULL, reason TEXT NOT NULL,
 status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING', admin_remarks TEXT,
 pending_student_id BIGINT GENERATED ALWAYS AS (CASE WHEN status='PENDING' THEN student_id ELSE NULL END) STORED,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, decided_at TIMESTAMP NULL,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE RESTRICT,
 FOREIGN KEY(current_room_id) REFERENCES rooms(id) ON DELETE RESTRICT,
 FOREIGN KEY(requested_room_id) REFERENCES rooms(id) ON DELETE RESTRICT,
 CHECK(current_room_id <> requested_room_id), UNIQUE KEY uq_pending_room_change_student(pending_student_id)
);
CREATE TABLE IF NOT EXISTS allocation_history (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, allocation_id BIGINT NOT NULL, student_id BIGINT NOT NULL, room_id BIGINT NOT NULL,
 action VARCHAR(30) NOT NULL, changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(allocation_id) REFERENCES allocations(id) ON DELETE RESTRICT,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE RESTRICT,
 FOREIGN KEY(room_id) REFERENCES rooms(id) ON DELETE RESTRICT
);
CREATE TABLE IF NOT EXISTS leave_requests (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL,
 start_date DATE NOT NULL, end_date DATE NOT NULL,
 destination VARCHAR(200) NOT NULL, reason TEXT NOT NULL,
 status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'PENDING',
 admin_remarks TEXT, actual_return_date DATE NULL,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, decided_at TIMESTAMP NULL,
 FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE RESTRICT,
 CHECK(end_date >= start_date),
 INDEX idx_leave_student(student_id, status),
 INDEX idx_leave_status_end(status, end_date)
);

INSERT IGNORE INTO hostels(name,address,gender_policy) VALUES
 ('Maple House','North Campus, Block A','ANY'),
 ('Cedar House','South Campus, Block C','ANY'),
 ('Pine Boys Hostel','East Campus, Block B','BOYS'),
 ('Willow Girls Hostel','West Campus, Block D','GIRLS');
INSERT IGNORE INTO rooms(hostel_id,room_number,room_type,capacity)
 SELECT h.id,'101','DOUBLE',2 FROM hostels h WHERE h.name='Maple House';
INSERT IGNORE INTO rooms(hostel_id,room_number,room_type,capacity)
 SELECT h.id,'102','TRIPLE',3 FROM hostels h WHERE h.name='Maple House';
INSERT IGNORE INTO rooms(hostel_id,room_number,room_type,capacity)
 SELECT h.id,'201','DOUBLE',2 FROM hostels h WHERE h.name='Cedar House';
INSERT IGNORE INTO rooms(hostel_id,room_number,room_type,capacity)
 SELECT h.id,'B101','DOUBLE',2 FROM hostels h WHERE h.name='Pine Boys Hostel';
INSERT IGNORE INTO rooms(hostel_id,room_number,room_type,capacity)
 SELECT h.id,'G101','DOUBLE',2 FROM hostels h WHERE h.name='Willow Girls Hostel';
