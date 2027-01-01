CREATE DATABASE IF NOT EXISTS campus_placement;
USE campus_placement;

CREATE TABLE IF NOT EXISTS students (
    student_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_name VARCHAR(120) NOT NULL,
    department VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS student_semester_marks (
    student_id INT NOT NULL,
    semester_no TINYINT NOT NULL,
    percentage DECIMAL(5,2) NOT NULL,
    PRIMARY KEY (student_id, semester_no),
    CONSTRAINT fk_marks_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,
    CONSTRAINT chk_semester_no CHECK (semester_no BETWEEN 1 AND 6),
    CONSTRAINT chk_percentage CHECK (percentage BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS student_skills (
    student_id INT NOT NULL,
    skill_name VARCHAR(80) NOT NULL,
    PRIMARY KEY (student_id, skill_name),
    CONSTRAINT fk_skills_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS jobs (
    job_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_name VARCHAR(120) NOT NULL,
    job_title VARCHAR(120) NOT NULL,
    min_percentage DECIMAL(5,2) NOT NULL,
    CONSTRAINT chk_job_min_percentage CHECK (min_percentage BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS job_applications (
    application_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    job_id INT NOT NULL,
    application_status ENUM('PENDING', 'SELECTED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_application_student_job (student_id, job_id),
    CONSTRAINT fk_application_student FOREIGN KEY (student_id) REFERENCES students(student_id),
    CONSTRAINT fk_application_job FOREIGN KEY (job_id) REFERENCES jobs(job_id)
);
USE campus_placement;
SELECT * FROM students;