-- V2: CampusFlow Enterprise Schema Migration
-- Expands student-management cleanly without altering or deleting existing lab records.

CREATE TABLE departments (
    id INT NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500) DEFAULT NULL,
    head_of_department VARCHAR(150) DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_departments_code UNIQUE (code),
    CONSTRAINT uk_departments_name UNIQUE (name)
);

CREATE TABLE roles (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
);

INSERT INTO roles (name) VALUES ('ROLE_ADMIN'), ('ROLE_FACULTY'), ('ROLE_STUDENT');

CREATE TABLE users (
    id INT NOT NULL AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_roles (
    user_id INT NOT NULL,
    role_id INT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
);

CREATE TABLE faculty (
    id INT NOT NULL AUTO_INCREMENT,
    employee_code VARCHAR(40) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(25) DEFAULT NULL,
    department_id INT NOT NULL,
    designation VARCHAR(100) NOT NULL,
    specialization VARCHAR(150) DEFAULT NULL,
    joining_date DATE DEFAULT NULL,
    employment_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    user_id INT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_faculty_employee_code UNIQUE (employee_code),
    CONSTRAINT uk_faculty_email UNIQUE (email),
    CONSTRAINT uk_faculty_user UNIQUE (user_id),
    CONSTRAINT fk_faculty_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);

ALTER TABLE students ADD COLUMN roll_number VARCHAR(40) DEFAULT NULL;
ALTER TABLE students ADD COLUMN phone VARCHAR(25) DEFAULT NULL;
ALTER TABLE students ADD COLUMN date_of_birth DATE DEFAULT NULL;
ALTER TABLE students ADD COLUMN gender VARCHAR(20) DEFAULT NULL;
ALTER TABLE students ADD COLUMN department_id INT DEFAULT NULL;
ALTER TABLE students ADD COLUMN program VARCHAR(100) DEFAULT NULL;
ALTER TABLE students ADD COLUMN semester INT DEFAULT NULL;
ALTER TABLE students ADD COLUMN academic_year VARCHAR(20) DEFAULT NULL;
ALTER TABLE students ADD COLUMN admission_date DATE DEFAULT NULL;
ALTER TABLE students ADD COLUMN address VARCHAR(500) DEFAULT NULL;
ALTER TABLE students ADD COLUMN guardian_name VARCHAR(150) DEFAULT NULL;
ALTER TABLE students ADD COLUMN guardian_contact VARCHAR(25) DEFAULT NULL;
ALTER TABLE students ADD COLUMN enrollment_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE students ADD COLUMN user_id INT DEFAULT NULL;
ALTER TABLE students ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE students ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE students ADD CONSTRAINT uk_students_roll_number UNIQUE (roll_number);
ALTER TABLE students ADD CONSTRAINT uk_students_user UNIQUE (user_id);
ALTER TABLE students ADD CONSTRAINT fk_students_department FOREIGN KEY (department_id) REFERENCES departments (id);
ALTER TABLE students ADD CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX idx_students_name ON students (name);
CREATE INDEX idx_students_email ON students (email);
CREATE INDEX idx_students_status ON students (enrollment_status);

CREATE TABLE academic_courses (
    id INT NOT NULL AUTO_INCREMENT,
    course_code VARCHAR(30) NOT NULL,
    course_name VARCHAR(150) NOT NULL,
    description VARCHAR(500) DEFAULT NULL,
    department_id INT NOT NULL,
    faculty_id INT DEFAULT NULL,
    credits INT NOT NULL,
    semester INT NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    max_capacity INT NOT NULL DEFAULT 60,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_academic_courses_code UNIQUE (course_code),
    CONSTRAINT fk_academic_courses_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_academic_courses_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE SET NULL
);

CREATE TABLE enrollments (
    id INT NOT NULL AUTO_INCREMENT,
    student_id INT NOT NULL,
    academic_course_id INT NOT NULL,
    semester INT NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    enrollment_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_enrollment_unique UNIQUE (student_id, academic_course_id, semester, academic_year),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_enrollments_course FOREIGN KEY (academic_course_id) REFERENCES academic_courses (id)
);

CREATE INDEX idx_enrollments_course_status ON enrollments (academic_course_id, status);

CREATE TABLE class_sessions (
    id INT NOT NULL AUTO_INCREMENT,
    academic_course_id INT NOT NULL,
    faculty_id INT DEFAULT NULL,
    session_date DATE NOT NULL,
    topic VARCHAR(200) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_class_session_course_date UNIQUE (academic_course_id, session_date),
    CONSTRAINT fk_class_sessions_course FOREIGN KEY (academic_course_id) REFERENCES academic_courses (id),
    CONSTRAINT fk_class_sessions_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE SET NULL
);

CREATE TABLE attendance_records (
    id INT NOT NULL AUTO_INCREMENT,
    class_session_id INT NOT NULL,
    student_id INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    remarks VARCHAR(255) DEFAULT NULL,
    marked_by_user_id INT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_attendance_session_student UNIQUE (class_session_id, student_id),
    CONSTRAINT fk_attendance_session FOREIGN KEY (class_session_id) REFERENCES class_sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_attendance_user FOREIGN KEY (marked_by_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_attendance_student ON attendance_records (student_id);

CREATE TABLE examinations (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    exam_type VARCHAR(30) NOT NULL,
    academic_course_id INT NOT NULL,
    semester INT NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    exam_date DATE NOT NULL,
    max_marks DECIMAL(6, 2) NOT NULL,
    passing_marks DECIMAL(6, 2) NOT NULL,
    weightage DECIMAL(5, 2) DEFAULT NULL,
    results_published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_examinations_course FOREIGN KEY (academic_course_id) REFERENCES academic_courses (id)
);

CREATE TABLE grades (
    id INT NOT NULL AUTO_INCREMENT,
    examination_id INT NOT NULL,
    student_id INT NOT NULL,
    marks_obtained DECIMAL(6, 2) NOT NULL,
    percentage DECIMAL(5, 2) NOT NULL,
    letter_grade VARCHAR(10) NOT NULL,
    passed BOOLEAN NOT NULL,
    remarks VARCHAR(255) DEFAULT NULL,
    graded_by_user_id INT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_grades_exam_student UNIQUE (examination_id, student_id),
    CONSTRAINT fk_grades_exam FOREIGN KEY (examination_id) REFERENCES examinations (id) ON DELETE CASCADE,
    CONSTRAINT fk_grades_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_grades_user FOREIGN KEY (graded_by_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE timetable_entries (
    id INT NOT NULL AUTO_INCREMENT,
    academic_course_id INT NOT NULL,
    faculty_id INT DEFAULT NULL,
    department_id INT NOT NULL,
    semester INT NOT NULL,
    academic_term VARCHAR(40) NOT NULL,
    day_of_week VARCHAR(20) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    classroom VARCHAR(60) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_timetable_course FOREIGN KEY (academic_course_id) REFERENCES academic_courses (id),
    CONSTRAINT fk_timetable_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE SET NULL,
    CONSTRAINT fk_timetable_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE TABLE fee_records (
    id INT NOT NULL AUTO_INCREMENT,
    student_id INT NOT NULL,
    fee_category VARCHAR(30) NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    semester INT NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    paid_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'UNPAID',
    notes VARCHAR(300) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_fee_records_student FOREIGN KEY (student_id) REFERENCES students (id)
);

CREATE TABLE payment_records (
    id INT NOT NULL AUTO_INCREMENT,
    fee_record_id INT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_reference VARCHAR(80) NOT NULL,
    payment_method VARCHAR(40) NOT NULL,
    payment_date DATE NOT NULL,
    recorded_by_user_id INT DEFAULT NULL,
    notes VARCHAR(255) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_reference UNIQUE (payment_reference),
    CONSTRAINT fk_payment_fee_record FOREIGN KEY (fee_record_id) REFERENCES fee_records (id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_user FOREIGN KEY (recorded_by_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE announcements (
    id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    target_audience VARCHAR(30) NOT NULL DEFAULT 'ALL',
    department_id INT DEFAULT NULL,
    created_by_user_id INT DEFAULT NULL,
    publish_date DATE DEFAULT NULL,
    expiry_date DATE DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_announcements_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
    CONSTRAINT fk_announcements_user FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE notifications (
    id INT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(40) NOT NULL,
    link VARCHAR(255) DEFAULT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_read ON notifications (user_id, is_read);

CREATE TABLE activity_logs (
    id INT NOT NULL AUTO_INCREMENT,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80) DEFAULT NULL,
    actor_username VARCHAR(80) NOT NULL,
    actor_role VARCHAR(60) DEFAULT NULL,
    description VARCHAR(500) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE INDEX idx_activity_logs_created ON activity_logs (created_at);

CREATE TABLE application_settings (
    id INT NOT NULL AUTO_INCREMENT,
    setting_key VARCHAR(100) NOT NULL,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_application_settings_key UNIQUE (setting_key)
);

INSERT INTO application_settings (setting_key, setting_value, description) VALUES
    ('institution.name', 'CampusFlow Institute of Technology', 'Institution display name'),
    ('academic.current_year', '2026-27', 'Active academic year'),
    ('attendance.min_threshold', '75', 'Minimum required attendance percentage'),
    ('grading.policy_name', 'Configurable Percentage Scale (A+ >=90, A >=80, B+ >=70, B >=60, C >=50, D >=40, F <40)', 'Grading scale policy'),
    ('grading.pass_percentage', '40', 'Default minimum pass percentage');
