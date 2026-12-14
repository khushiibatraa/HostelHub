-- Complete interlinked sample dataset for HostelHub
-- Populates: hostels, rooms, students (56), allocations, allocation_history,
--            roommate_preferences, roommate_requests, complaints,
--            room_change_requests, and leave_requests.
-- Note: Create your admin account separately via: mvn exec:java -Dexec.args="--setup-admin"
-- Demo login password for all sample student accounts: Student@123

USE hostelhub_db;

-- ============================================================
-- 1. HOSTELS (BOYS, GIRLS, ANY)
-- ============================================================
INSERT INTO hostels (name, address, gender_policy)
VALUES
('Maple House', 'North Campus, Block A', 'ANY'),
('Cedar House', 'South Campus, Block C', 'ANY'),
('Pine Boys Hostel', 'East Campus, Block B', 'BOYS'),
('Pearl Hostel', 'Campus Block H', 'BOYS'),
('Jasmine Hostel', 'Campus Block I', 'BOYS'),
('Tulip Hostel', 'Campus Block J', 'BOYS'),
('Willow Girls Hostel', 'West Campus, Block D', 'GIRLS'),
('Birch Hostel', 'Campus Block E', 'GIRLS'),
('Summit Hostel', 'Campus Block F', 'GIRLS'),
('Rose Girls Hostel', 'Campus Block G', 'GIRLS');

-- ============================================================
-- 2. ROOMS (linked to hostels)
-- ============================================================
INSERT IGNORE INTO rooms (hostel_id, room_number, room_type, capacity)
VALUES
-- MAPLE HOUSE
((SELECT id FROM hostels WHERE name='Maple House'), 'A101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Maple House'), 'A102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Maple House'), 'A201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Maple House'), 'A202', 'SINGLE', 1),

-- CEDAR HOUSE
((SELECT id FROM hostels WHERE name='Cedar House'), 'C101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Cedar House'), 'C102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Cedar House'), 'C201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Cedar House'), 'C202', 'SINGLE', 1),

-- PINE BOYS HOSTEL
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B103', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B201', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B202', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Pine Boys Hostel'), 'B203', 'DOUBLE', 2),

-- WILLOW GIRLS HOSTEL
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G103', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G201', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G202', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Willow Girls Hostel'), 'G203', 'DOUBLE', 2),

-- BIRCH HOSTEL
((SELECT id FROM hostels WHERE name='Birch Hostel'), 'D101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Birch Hostel'), 'D102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Birch Hostel'), 'D103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Birch Hostel'), 'D201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Birch Hostel'), 'D202', 'TRIPLE', 3),

-- SUMMIT HOSTEL
((SELECT id FROM hostels WHERE name='Summit Hostel'), 'E101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Summit Hostel'), 'E102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Summit Hostel'), 'E103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Summit Hostel'), 'E201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Summit Hostel'), 'E202', 'TRIPLE', 3),

-- ROSE GIRLS HOSTEL
((SELECT id FROM hostels WHERE name='Rose Girls Hostel'), 'F101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Rose Girls Hostel'), 'F102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Rose Girls Hostel'), 'F103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Rose Girls Hostel'), 'F201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Rose Girls Hostel'), 'F202', 'TRIPLE', 3),

-- PEARL HOSTEL
((SELECT id FROM hostels WHERE name='Pearl Hostel'), 'H101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Pearl Hostel'), 'H102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Pearl Hostel'), 'H103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Pearl Hostel'), 'H201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Pearl Hostel'), 'H202', 'TRIPLE', 3),

-- JASMINE HOSTEL
((SELECT id FROM hostels WHERE name='Jasmine Hostel'), 'I101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Jasmine Hostel'), 'I102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Jasmine Hostel'), 'I103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Jasmine Hostel'), 'I201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Jasmine Hostel'), 'I202', 'TRIPLE', 3),

-- TULIP HOSTEL
((SELECT id FROM hostels WHERE name='Tulip Hostel'), 'J101', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Tulip Hostel'), 'J102', 'TRIPLE', 3),
((SELECT id FROM hostels WHERE name='Tulip Hostel'), 'J103', 'SINGLE', 1),
((SELECT id FROM hostels WHERE name='Tulip Hostel'), 'J201', 'DOUBLE', 2),
((SELECT id FROM hostels WHERE name='Tulip Hostel'), 'J202', 'TRIPLE', 3);

-- ============================================================
-- 3. STUDENTS (56 students: 26 BOYS, 26 GIRLS, 4 ANY; 2 inactive)
-- ============================================================
INSERT IGNORE INTO students (full_name, registration_no, email, phone, hostel_eligibility, password_hash, active) VALUES
 ('Aarav Mehta', '2026CS101', 'aarav.mehta@campus.edu', '9810010101', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Vivaan Malhotra', '2026CS102', 'vivaan.malhotra@campus.edu', '9810010102', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Aditya Nair', '2026CS103', 'aditya.nair@campus.edu', '9810010103', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Rohan Kulkarni', '2026CS104', 'rohan.kulkarni@campus.edu', '9810010104', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Arjun Deshmukh', '2026CS105', 'arjun.deshmukh@campus.edu', '9810010105', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Kabir Singhania', '2026CS106', 'kabir.singhania@campus.edu', '9810010106', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Siddharth Iyer', '2026CS107', 'siddharth.iyer@campus.edu', '9810010107', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Karanveer Gill', '2026CS108', 'karanveer.gill@campus.edu', '9810010108', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Devansh Bansal', '2026CS109', 'devansh.bansal@campus.edu', '9810010109', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Pranav Joshi', '2026CS110', 'pranav.joshi@campus.edu', '9810010110', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Ishaan Tiwari', '2026EC111', 'ishaan.tiwari@campus.edu', '9810010111', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Manav Khanna', '2026EC112', 'manav.khanna@campus.edu', '9810010112', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Nikhil Rao', '2026EC113', 'nikhil.rao@campus.edu', '9810010113', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Harshvardhan Roy', '2026EC114', 'harsh.roy@campus.edu', '9810010114', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Yashwant Sinha', '2026EC115', 'yashwant.sinha@campus.edu', '9810010115', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Aryan Kapoor', '2026ME116', 'aryan.kapoor@campus.edu', '9810010116', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Tanmay Saxena', '2026ME117', 'tanmay.saxena@campus.edu', '9810010117', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Varun Menon', '2026ME118', 'varun.menon@campus.edu', '9810010118', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Rishabh Jain', '2026ME119', 'rishabh.jain@campus.edu', '9810010119', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Omkar Patil', '2026ME120', 'omkar.patil@campus.edu', '9810010120', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Samarth Gokhale', '2026CE121', 'samarth.gokhale@campus.edu', '9810010121', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Dhruv Bhatia', '2026CE122', 'dhruv.bhatia@campus.edu', '9810010122', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Kunal Chatterjee', '2026CE123', 'kunal.chatterjee@campus.edu', '9810010123', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Naman Agarwal', '2026CE124', 'naman.agarwal@campus.edu', '9810010124', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Tushar Chauhan', '2026CE125', 'tushar.chauhan@campus.edu', '9810010125', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Gaurav Mishra', '2026AI126', 'gaurav.mishra@campus.edu', '9810010126', 'BOYS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', FALSE),

 ('Ananya Sharma', '2026CS127', 'ananya.sharma@campus.edu', '9810020101', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Diya Patel', '2026CS128', 'diya.patel@campus.edu', '9810020102', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Ishita Verma', '2026CS129', 'ishita.verma@campus.edu', '9810020103', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Kavya Reddy', '2026CS130', 'kavya.reddy@campus.edu', '9810020104', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Meera Krishnan', '2026CS131', 'meera.krishnan@campus.edu', '9810020105', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Nandini Gupta', '2026CS132', 'nandini.gupta@campus.edu', '9810020106', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Priya Deshpande', '2026CS133', 'priya.deshpande@campus.edu', '9810020107', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Riya Sengupta', '2026CS134', 'riya.sengupta@campus.edu', '9810020108', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Sanya Malhotra', '2026CS135', 'sanya.malhotra@campus.edu', '9810020109', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Tanvi Kulkarni', '2026CS136', 'tanvi.kulkarni@campus.edu', '9810020110', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Aishwarya Menon', '2026EC137', 'aishwarya.menon@campus.edu', '9810020111', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Bhavna Choudhary', '2026EC138', 'bhavna.choudhary@campus.edu', '9810020112', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Charvi Bhat', '2026EC139', 'charvi.bhat@campus.edu', '9810020113', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Deepika Joshi', '2026EC140', 'deepika.joshi@campus.edu', '9810020114', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Esha Banerjee', '2026EC141', 'esha.banerjee@campus.edu', '9810020115', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Gauri Ahuja', '2026ME142', 'gauri.ahuja@campus.edu', '9810020116', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Harshita Kaur', '2026ME143', 'harshita.kaur@campus.edu', '9810020117', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Jhanvi Parekh', '2026ME144', 'jhanvi.parekh@campus.edu', '9810020118', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Kritika Bose', '2026ME145', 'kritika.bose@campus.edu', '9810020119', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Lavanya Rao', '2026ME146', 'lavanya.rao@campus.edu', '9810020120', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Mansi Trivedi', '2026CE147', 'mansi.trivedi@campus.edu', '9810020121', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Neha Kulkarni', '2026CE148', 'neha.kulkarni@campus.edu', '9810020122', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Pallavi Nair', '2026CE149', 'pallavi.nair@campus.edu', '9810020123', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Roshni Kapoor', '2026CE150', 'roshni.kapoor@campus.edu', '9810020124', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Shruti Hegde', '2026CE151', 'shruti.hegde@campus.edu', '9810020125', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Zoya Khan', '2026AI152', 'zoya.khan@campus.edu', '9810020126', 'GIRLS', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', FALSE),

 ('Kshitij Verma', '2026AI153', 'kshitij.verma@campus.edu', '9810030101', 'ANY', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Niharika Das', '2026AI154', 'niharika.das@campus.edu', '9810030102', 'ANY', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Raghavendra Rao', '2026AI155', 'raghav.rao@campus.edu', '9810030103', 'ANY', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE),
 ('Swati Mishra', '2026AI156', 'swati.mishra@campus.edu', '9810030104', 'ANY', '210000:j+4EKioExmE/GEkibpbF6w==:lZxnC11dW0KYFlI84SIED/meSBoh90eM0q+YtCReqCM=', TRUE);

-- ============================================================
-- 4. ALLOCATIONS (APPROVED, PENDING, VACATED, REJECTED, CANCELLED)
--    Respects hostel separation & uq_one_open_allocation_per_student
-- ============================================================
-- Approved BOYS in Pine Boys Hostel
INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'B101' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no IN ('2026CS101', '2026CS102');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'B102' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no IN ('2026CS103', '2026CS104');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'B201' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no IN ('2026CS105', '2026CS106', '2026CS107');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'B202' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no = '2026ME116';

-- Approved GIRLS in Willow Girls Hostel
INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'G101' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no IN ('2026CS127', '2026CS128');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'G102' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no IN ('2026CS129', '2026CS130');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'G201' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no IN ('2026CS131', '2026CS132', '2026CS133');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'G202' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no = '2026ME142';

-- Approved ANY in Maple House / Cedar House
INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = '101' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Maple House'
 WHERE s.registration_no IN ('2026AI153', '2026AI154');

INSERT IGNORE INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'APPROVED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = '201' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Cedar House'
 WHERE s.registration_no = '2026AI155';

-- Pending allocation requests
INSERT IGNORE INTO allocations (student_id, room_id, status)
 SELECT s.id, r.id, 'PENDING'
 FROM students s JOIN rooms r ON r.room_number = 'B103' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no IN ('2026CS108', '2026CS109');

INSERT IGNORE INTO allocations (student_id, room_id, status)
 SELECT s.id, r.id, 'PENDING'
 FROM students s JOIN rooms r ON r.room_number = 'G103' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no IN ('2026CS134', '2026CS135');

-- Historical closed allocations (VACATED, REJECTED, CANCELLED)
INSERT INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'VACATED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'B103' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no = '2026ME117'
   AND NOT EXISTS (SELECT 1 FROM allocations a WHERE a.student_id = s.id);

INSERT INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'REJECTED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = 'G202' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no = '2026ME143'
   AND NOT EXISTS (SELECT 1 FROM allocations a WHERE a.student_id = s.id);

INSERT INTO allocations (student_id, room_id, status, decided_at)
 SELECT s.id, r.id, 'CANCELLED', CURRENT_TIMESTAMP
 FROM students s JOIN rooms r ON r.room_number = '202' JOIN hostels h ON h.id = r.hostel_id AND h.name = 'Cedar House'
 WHERE s.registration_no = '2026AI156'
   AND NOT EXISTS (SELECT 1 FROM allocations a WHERE a.student_id = s.id);

-- ============================================================
-- 5. ALLOCATION HISTORY (linked to allocations)
-- ============================================================
INSERT INTO allocation_history (allocation_id, student_id, room_id, action)
 SELECT a.id, a.student_id, a.room_id, a.status
 FROM allocations a
 WHERE a.status IN ('APPROVED', 'VACATED', 'REJECTED', 'CANCELLED')
   AND NOT EXISTS (SELECT 1 FROM allocation_history ah WHERE ah.allocation_id = a.id);

-- ============================================================
-- 6. ROOMMATE PREFERENCES (HarmonyMatch)
-- ============================================================
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'early sleeper', 'silent study', 'early', 'very clean', 'silence' FROM students WHERE registration_no = '2026CS110';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'early sleeper', 'silent study', 'moderate', 'very clean', 'silence' FROM students WHERE registration_no = '2026EC111';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'moderate', 'occasional group study', 'moderate', 'moderately clean', 'low noise' FROM students WHERE registration_no = '2026EC112';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'night owl', 'frequent group study', 'late', 'relaxed', 'comfortable with noise' FROM students WHERE registration_no = '2026EC113';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'moderate', 'silent study', 'early', 'very clean', 'low noise' FROM students WHERE registration_no = '2026EC114';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'night owl', 'occasional group study', 'late', 'moderately clean', 'low noise' FROM students WHERE registration_no = '2026EC115';

INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'early sleeper', 'silent study', 'early', 'very clean', 'silence' FROM students WHERE registration_no = '2026CS136';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'moderate', 'silent study', 'early', 'very clean', 'low noise' FROM students WHERE registration_no = '2026EC137';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'moderate', 'occasional group study', 'moderate', 'moderately clean', 'low noise' FROM students WHERE registration_no = '2026EC138';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'night owl', 'frequent group study', 'late', 'relaxed', 'comfortable with noise' FROM students WHERE registration_no = '2026EC139';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'early sleeper', 'occasional group study', 'moderate', 'very clean', 'low noise' FROM students WHERE registration_no = '2026EC140';
INSERT IGNORE INTO roommate_preferences (student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference)
 SELECT id, 'night owl', 'silent study', 'late', 'moderately clean', 'silence' FROM students WHERE registration_no = '2026EC141';

-- ============================================================
-- 7. ROOMMATE REQUESTS (same-eligibility pairs only)
-- ============================================================
INSERT IGNORE INTO roommate_requests (sender_id, receiver_id, sender_status, receiver_status, status)
 SELECT s1.id, s2.id, 'ACCEPTED', 'PENDING', 'PENDING'
 FROM students s1 JOIN students s2 ON s1.registration_no = '2026CS110' AND s2.registration_no = '2026EC111';

INSERT IGNORE INTO roommate_requests (sender_id, receiver_id, sender_status, receiver_status, status)
 SELECT s1.id, s2.id, 'ACCEPTED', 'ACCEPTED', 'ACCEPTED'
 FROM students s1 JOIN students s2 ON s1.registration_no = '2026CS136' AND s2.registration_no = '2026EC137'
 WHERE NOT EXISTS (SELECT 1 FROM roommate_requests rr WHERE rr.sender_id = s1.id AND rr.receiver_id = s2.id);

INSERT IGNORE INTO roommate_requests (sender_id, receiver_id, sender_status, receiver_status, status)
 SELECT s1.id, s2.id, 'ACCEPTED', 'REJECTED', 'REJECTED'
 FROM students s1 JOIN students s2 ON s1.registration_no = '2026EC112' AND s2.registration_no = '2026EC113'
 WHERE NOT EXISTS (SELECT 1 FROM roommate_requests rr WHERE rr.sender_id = s1.id AND rr.receiver_id = s2.id);

INSERT IGNORE INTO roommate_requests (sender_id, receiver_id, sender_status, receiver_status, status)
 SELECT s1.id, s2.id, 'ACCEPTED', 'PENDING', 'PENDING'
 FROM students s1 JOIN students s2 ON s1.registration_no = '2026EC138' AND s2.registration_no = '2026EC140';

-- ============================================================
-- 8. COMPLAINTS (all categories & statuses)
-- ============================================================
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Wi-Fi', 'Weak Wi-Fi signal on 2nd floor Pine Boys Hostel', 'SUBMITTED', NULL FROM students WHERE registration_no = '2026CS101'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Plumbing', 'Bathroom tap leaking in room B102', 'IN_PROGRESS', 'Plumber assigned for tomorrow morning' FROM students WHERE registration_no = '2026CS103'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Electrical', 'Study lamp socket not working in G101', 'RESOLVED', 'Replaced faulty socket' FROM students WHERE registration_no = '2026CS127'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Cleanliness', 'Corridor dustbin needs daily clearing', 'RESOLVED', 'Housekeeping schedule updated' FROM students WHERE registration_no = '2026CS131'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Maintenance', 'Window latch loose in Maple 101', 'SUBMITTED', NULL FROM students WHERE registration_no = '2026AI153'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Other', 'Request for extra study chair in common room', 'REJECTED', 'Common room already at seating limit' FROM students WHERE registration_no = '2026CS105'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Electrical', 'Ceiling fan making noise in G102', 'IN_PROGRESS', 'Electrician scheduled today' FROM students WHERE registration_no = '2026CS129'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);
INSERT INTO complaints (student_id, category, description, status, admin_response)
 SELECT id, 'Wi-Fi', 'Router disconnects every evening in Willow Girls Hostel', 'SUBMITTED', NULL FROM students WHERE registration_no = '2026CS132'
 AND NOT EXISTS (SELECT 1 FROM complaints WHERE student_id = students.id);

-- ============================================================
-- 9. ROOM CHANGE REQUESTS (linked to current APPROVED rooms)
-- ============================================================
INSERT IGNORE INTO room_change_requests (student_id, current_room_id, requested_room_id, reason, status, admin_remarks)
 SELECT s.id, cur.id, req.id, 'Prefer quieter single/double room for final year project', 'PENDING', NULL
 FROM students s
 JOIN allocations a ON a.student_id = s.id AND a.status = 'APPROVED'
 JOIN rooms cur ON cur.id = a.room_id
 JOIN rooms req ON req.room_number = 'B203'
 JOIN hostels h ON h.id = req.hostel_id AND h.name = 'Pine Boys Hostel'
 WHERE s.registration_no = '2026CS104';

INSERT IGNORE INTO room_change_requests (student_id, current_room_id, requested_room_id, reason, status, admin_remarks)
 SELECT s.id, cur.id, req.id, 'Want to shift closer to study group on 2nd floor', 'PENDING', NULL
 FROM students s
 JOIN allocations a ON a.student_id = s.id AND a.status = 'APPROVED'
 JOIN rooms cur ON cur.id = a.room_id
 JOIN rooms req ON req.room_number = 'G203'
 JOIN hostels h ON h.id = req.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no = '2026CS130';

INSERT INTO room_change_requests (student_id, current_room_id, requested_room_id, reason, status, admin_remarks, decided_at)
 SELECT s.id, cur.id, req.id, 'Need ground floor room due to ankle sprain', 'REJECTED', 'Requested room already full', CURRENT_TIMESTAMP
 FROM students s
 JOIN allocations a ON a.student_id = s.id AND a.status = 'APPROVED'
 JOIN rooms cur ON cur.id = a.room_id
 JOIN rooms req ON req.room_number = 'G101'
 JOIN hostels h ON h.id = req.hostel_id AND h.name = 'Willow Girls Hostel'
 WHERE s.registration_no = '2026CS133'
   AND NOT EXISTS (SELECT 1 FROM room_change_requests rcr WHERE rcr.student_id = s.id);

-- ============================================================
-- 10. LEAVE REQUESTS (all 5 statuses + overdue APPROVED leaves)
-- ============================================================
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-01', '2026-12-04', 'Pune', 'Family wedding', 'APPROVED', 'Approved by warden', NULL FROM students WHERE registration_no = '2026CS101'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-03', '2026-12-06', 'Jaipur', 'Sister convocation', 'APPROVED', 'Approved by warden', NULL FROM students WHERE registration_no = '2026CS127'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-10', '2026-12-18', 'Bengaluru', 'Hackathon participation', 'APPROVED', 'Carry college ID', NULL FROM students WHERE registration_no = '2026CS103'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-15', '2026-12-20', 'Chandigarh', 'Winter break travel', 'PENDING', NULL, NULL FROM students WHERE registration_no = '2026CS129'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-16', '2026-12-19', 'Lucknow', 'Medical checkup', 'PENDING', NULL, NULL FROM students WHERE registration_no = '2026CS105'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-11-20', '2026-11-23', 'Hyderabad', 'Technical symposium', 'COMPLETED', 'Approved', '2026-11-23' FROM students WHERE registration_no = '2026CS131'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-11-25', '2026-11-27', 'Delhi', 'Personal work', 'REJECTED', 'Mid-term exams scheduled', NULL FROM students WHERE registration_no = '2026CS104'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-14', '2026-12-15', 'Noida', 'Weekend trip', 'CANCELLED', NULL, NULL FROM students WHERE registration_no = '2026CS128'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-11-10', '2026-11-12', 'Kochi', 'Family function', 'COMPLETED', 'Approved', '2026-11-12' FROM students WHERE registration_no = '2026CS102'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);
INSERT INTO leave_requests (student_id, start_date, end_date, destination, reason, status, admin_remarks, actual_return_date)
 SELECT id, '2026-12-17', '2026-12-22', 'Kolkata', 'Home visit', 'PENDING', NULL, NULL FROM students WHERE registration_no = '2026AI153'
 AND NOT EXISTS (SELECT 1 FROM leave_requests WHERE student_id = students.id);

