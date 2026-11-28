-- V1: Original Lab Experiments 1-9 Schema Baseline
-- Preserves the existing students and course tables used by Experiments 3-6.

CREATE TABLE IF NOT EXISTS students (
    id INT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) DEFAULT NULL,
    name VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS course (
    id INT NOT NULL AUTO_INCREMENT,
    course_name VARCHAR(255) DEFAULT NULL,
    credits INT NOT NULL,
    student_id INT DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_lab_course_student FOREIGN KEY (student_id) REFERENCES students (id)
);
