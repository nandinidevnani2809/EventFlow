-- =====================================================
-- Smart Event Approval Workflow System - MySQL Schema
-- =====================================================

CREATE DATABASE IF NOT EXISTS project;
USE project;

-- Drop tables in reverse FK order
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS approvals;
DROP TABLE IF EXISTS workflow_steps;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS users;

-- =====================================================
-- USERS TABLE
-- =====================================================
CREATE TABLE users (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100)  NOT NULL,
    email      VARCHAR(100)  NOT NULL UNIQUE,
    password   VARCHAR(255)  NOT NULL,            -- BCrypt hash
    role       ENUM(
                 'CLUB_HEAD',
                 'STUDENT_COUNCIL',
                 'TREASURER',
                 'FACULTY_MENTOR',
                 'PROGRAM_CHAIR',
                 'ADMIN_OFFICE',
                 'ACCOUNTS',
                 'RECTOR',
                 'SECURITY_OFFICER',
                 'DEPUTY_REGISTRAR',
                 'DIRECTOR'
               ) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- EVENTS TABLE
-- =====================================================
CREATE TABLE events (
    id                    INT AUTO_INCREMENT PRIMARY KEY,
    title                 VARCHAR(200) NOT NULL,
    description           TEXT,
    date                  DATE         NOT NULL,
    start_time            TIME         NOT NULL,
    end_time              TIME         NOT NULL,
    venue                 VARCHAR(200) NOT NULL,
    expected_participants INT          DEFAULT 0,
    budget                DECIMAL(10,2) DEFAULT 0.00,
    event_type            ENUM('NORMAL','HOSTEL','LATE_NIGHT') DEFAULT 'NORMAL',
    status                ENUM(
                            'DRAFT',
                            'PENDING_APPROVAL',
                            'APPROVED',
                            'REJECTED',
                            'CHANGES_REQUESTED'
                          ) DEFAULT 'DRAFT',
    created_by            INT,
    current_step          INT DEFAULT 0,           -- current workflow step order
    created_at            DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (created_by) REFERENCES users(id)
);

-- =====================================================
-- WORKFLOW STEPS TABLE
-- =====================================================
-- condition_type:
--   NULL              => always included
--   'BUDGET_GT_ZERO'  => only if event budget > 0
--   'LATE_OR_HOSTEL'  => only if late-night OR hostel event
-- =====================================================
CREATE TABLE workflow_steps (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    role_name      VARCHAR(50) NOT NULL,
    step_order     INT         NOT NULL UNIQUE,
    condition_type VARCHAR(50) DEFAULT NULL,
    description    VARCHAR(200)
);

-- =====================================================
-- APPROVALS TABLE
-- =====================================================
CREATE TABLE approvals (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    event_id    INT NOT NULL,
    approver_id INT NOT NULL,
    role        VARCHAR(50) NOT NULL,
    status      ENUM('PENDING','APPROVED','REJECTED','CHANGES_REQUESTED') DEFAULT 'PENDING',
    comments    TEXT,
    timestamp   DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (event_id)    REFERENCES events(id) ON DELETE CASCADE,
    FOREIGN KEY (approver_id) REFERENCES users(id)
);

-- =====================================================
-- NOTIFICATIONS TABLE
-- =====================================================
CREATE TABLE notifications (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    user_id    INT     NOT NULL,
    message    TEXT    NOT NULL,
    is_read    BOOLEAN DEFAULT FALSE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- =====================================================
-- INDEXES FOR PERFORMANCE
-- =====================================================
CREATE INDEX idx_events_date    ON events(date);
CREATE INDEX idx_events_venue   ON events(venue);
CREATE INDEX idx_events_status  ON events(status);
CREATE INDEX idx_events_created ON events(created_by);
CREATE INDEX idx_approvals_event ON approvals(event_id);
CREATE INDEX idx_approvals_approver ON approvals(approver_id);
CREATE INDEX idx_notifications_user ON notifications(user_id);

-- =====================================================
-- SAMPLE DATA: WORKFLOW STEPS
-- =====================================================
INSERT INTO workflow_steps (role_name, step_order, condition_type, description) VALUES
('STUDENT_COUNCIL',  1, NULL,             'Student Council President/VP approval'),
('TREASURER',        2, 'BUDGET_GT_ZERO', 'Treasurer approval (if budget > 0)'),
('FACULTY_MENTOR',   3, NULL,             'Faculty Mentor approval'),
('PROGRAM_CHAIR',    4, NULL,             'Program Chair / Dean approval'),
('ADMIN_OFFICE',     5, NULL,             'Admin Office approval'),
('ACCOUNTS',         6, 'BUDGET_GT_ZERO', 'Accounts Department (if budget > 0)'),
('RECTOR',           7, 'LATE_OR_HOSTEL', 'Rector approval (late-night or hostel events)'),
('SECURITY_OFFICER', 8, NULL,             'Security Officer clearance'),
('DEPUTY_REGISTRAR', 9, NULL,             'Deputy Registrar approval'),
('DIRECTOR',        10, NULL,             'Director final approval');

-- =====================================================
-- SAMPLE DATA: USERS (passwords are BCrypt of 'password123')
-- =====================================================
INSERT INTO users (name, email, password, role) VALUES
('Alice Johnson',    'alice@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'CLUB_HEAD'),
('Bob Smith',        'bob@college.edu',      '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'STUDENT_COUNCIL'),
('Carol White',      'carol@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'TREASURER'),
('David Brown',      'david@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'FACULTY_MENTOR'),
('Eva Davis',        'eva@college.edu',      '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'PROGRAM_CHAIR'),
('Frank Garcia',     'frank@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'ADMIN_OFFICE'),
('Grace Lee',        'grace@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'ACCOUNTS'),
('Henry Wilson',     'henry@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'RECTOR'),
('Iris Martinez',    'iris@college.edu',     '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'SECURITY_OFFICER'),
('Jack Thompson',    'jack@college.edu',     '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DEPUTY_REGISTRAR'),
('Karen Anderson',   'karen@college.edu',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DIRECTOR'),
('Liam Robinson',    'liam@college.edu',     '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'CLUB_HEAD');

-- =====================================================
-- SAMPLE DATA: EVENTS
-- =====================================================
INSERT INTO events (title, description, date, start_time, end_time, venue, expected_participants, budget, event_type, status, created_by, current_step) VALUES
('Annual Tech Fest',    'Annual technology festival showcasing student projects', '2026-05-10', '09:00:00', '17:00:00', 'Main Auditorium',    500, 50000.00, 'NORMAL',     'APPROVED',          1, 10),
('Cultural Night',      'Evening cultural performances by students',             '2026-05-15', '18:00:00', '22:00:00', 'Open Air Stage',      300, 30000.00, 'LATE_NIGHT', 'PENDING_APPROVAL',  1, 3),
('Hostel Sports Day',   'Annual sports competition for hostel students',         '2026-05-20', '08:00:00', '18:00:00', 'Sports Ground',       200, 15000.00, 'HOSTEL',     'PENDING_APPROVAL',  1, 2),
('Coding Hackathon',    '24-hour coding competition',                            '2026-06-01', '10:00:00', '14:00:00', 'Computer Lab Block',  150,  5000.00, 'NORMAL',     'DRAFT',             1, 0),
('Alumni Meet',         'Annual alumni gathering and networking event',          '2026-06-05', '10:00:00', '16:00:00', 'Conference Hall',     400, 80000.00, 'NORMAL',     'APPROVED',          1, 10),
('Zero Budget Seminar', 'Free seminar on career opportunities',                  '2026-06-10', '14:00:00', '16:00:00', 'Seminar Hall',         80,     0.00, 'NORMAL',     'APPROVED',          1, 10),
('Art Exhibition',      'Showcase of student artwork',                           '2026-06-12', '11:00:00', '17:00:00', 'Gallery Room',        120,  8000.00, 'NORMAL',     'CHANGES_REQUESTED', 1, 0);

-- =====================================================
-- SAMPLE DATA: APPROVALS (for Tech Fest - fully approved)
-- =====================================================
INSERT INTO approvals (event_id, approver_id, role, status, comments) VALUES
(1, 2,  'STUDENT_COUNCIL',  'APPROVED', 'Great initiative, fully support!'),
(1, 3,  'TREASURER',        'APPROVED', 'Budget reviewed and approved.'),
(1, 4,  'FACULTY_MENTOR',   'APPROVED', 'Faculty coordination confirmed.'),
(1, 5,  'PROGRAM_CHAIR',    'APPROVED', 'Approved by Dean office.'),
(1, 6,  'ADMIN_OFFICE',     'APPROVED', 'Admin logistics sorted.'),
(1, 7,  'ACCOUNTS',         'APPROVED', 'Accounts verified.'),
(1, 9,  'SECURITY_OFFICER', 'APPROVED', 'Security arrangements confirmed.'),
(1, 10, 'DEPUTY_REGISTRAR', 'APPROVED', 'All paperwork in order.'),
(1, 11, 'DIRECTOR',         'APPROVED', 'Approved by Director.');

-- Approvals for Cultural Night (at step 3 - Faculty Mentor)
INSERT INTO approvals (event_id, approver_id, role, status, comments) VALUES
(2, 2, 'STUDENT_COUNCIL', 'APPROVED', 'Love the cultural program!'),
(2, 3, 'TREASURER',       'APPROVED', 'Budget is reasonable.'),
(2, 4, 'FACULTY_MENTOR',  'PENDING',  NULL);

-- Approvals for Alumni Meet (fully approved, no Rector needed)
INSERT INTO approvals (event_id, approver_id, role, status, comments) VALUES
(5, 2,  'STUDENT_COUNCIL',  'APPROVED', 'Important college event.'),
(5, 3,  'TREASURER',        'APPROVED', 'Large budget approved.'),
(5, 4,  'FACULTY_MENTOR',   'APPROVED', 'Faculty support confirmed.'),
(5, 5,  'PROGRAM_CHAIR',    'APPROVED', 'Approved.'),
(5, 6,  'ADMIN_OFFICE',     'APPROVED', 'Logistics handled.'),
(5, 7,  'ACCOUNTS',         'APPROVED', 'Finance cleared.'),
(5, 9,  'SECURITY_OFFICER', 'APPROVED', 'Security arranged.'),
(5, 10, 'DEPUTY_REGISTRAR', 'APPROVED', 'Registered.'),
(5, 11, 'DIRECTOR',         'APPROVED', 'Director approved.');

-- Approvals for Zero Budget Seminar (Treasurer and Accounts skipped)
INSERT INTO approvals (event_id, approver_id, role, status, comments) VALUES
(6, 2,  'STUDENT_COUNCIL',  'APPROVED', 'Good initiative'),
(6, 4,  'FACULTY_MENTOR',   'APPROVED', 'Resource persons arranged'),
(6, 5,  'PROGRAM_CHAIR',    'APPROVED', 'Relevant topic'),
(6, 6,  'ADMIN_OFFICE',     'APPROVED', 'Hall booked'),
(6, 9,  'SECURITY_OFFICER', 'APPROVED', 'Noted'),
(6, 10, 'DEPUTY_REGISTRAR', 'APPROVED', 'Registered'),
(6, 11, 'DIRECTOR',         'APPROVED', 'Approved');

-- =====================================================
-- SAMPLE NOTIFICATIONS
-- =====================================================
INSERT INTO notifications (user_id, message, is_read) VALUES
(1,  'Your event "Annual Tech Fest" has been APPROVED!',                            TRUE),
(4,  'New event "Cultural Night" requires your approval.',                           FALSE),
(1,  'Your event "Art Exhibition" has been sent back with change requests.',         FALSE),
(2,  'New event "Hostel Sports Day" requires your approval.',                        FALSE),
(1,  'Your event "Alumni Meet" has been APPROVED!',                                  TRUE),
(1,  'Your event "Zero Budget Seminar" has been APPROVED!',                          TRUE);
