-- School Management System: PostgreSQL schema
-- Modules: Students & Enrollment | Attendance & Grades | Fees & Payments | Timetables & Announcements

-- ========== AUTH & USERS ==========
CREATE TABLE roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(30) UNIQUE NOT NULL  -- ADMIN, TEACHER, STUDENT, PARENT, ACCOUNTANT
);

CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    email VARCHAR(150) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    role_id INT NOT NULL REFERENCES roles(id),
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ========== ACADEMIC STRUCTURE ==========
CREATE TABLE academic_years (
    id SERIAL PRIMARY KEY,
    name VARCHAR(20) NOT NULL,          -- e.g. 2026/2027
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN DEFAULT FALSE
);

CREATE TABLE terms (
    id SERIAL PRIMARY KEY,
    academic_year_id INT NOT NULL REFERENCES academic_years(id),
    name VARCHAR(30) NOT NULL,          -- Term 1, Term 2, Term 3
    start_date DATE NOT NULL,
    end_date DATE NOT NULL
);

CREATE TABLE classes (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,          -- e.g. Senior 4 A
    level VARCHAR(30),
    academic_year_id INT NOT NULL REFERENCES academic_years(id),
    class_teacher_id INT REFERENCES users(id)
);

CREATE TABLE subjects (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20) UNIQUE
);

CREATE TABLE class_subjects (
    id SERIAL PRIMARY KEY,
    class_id INT NOT NULL REFERENCES classes(id),
    subject_id INT NOT NULL REFERENCES subjects(id),
    teacher_id INT REFERENCES users(id),
    UNIQUE (class_id, subject_id)
);

-- ========== MODULE 1: STUDENTS & ENROLLMENT ==========
CREATE TABLE students (
    id SERIAL PRIMARY KEY,
    user_id INT UNIQUE REFERENCES users(id),
    admission_no VARCHAR(30) UNIQUE NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    gender VARCHAR(10),
    date_of_birth DATE,
    address TEXT,
    photo_url TEXT,
    status VARCHAR(20) DEFAULT 'ACTIVE',  -- ACTIVE, GRADUATED, TRANSFERRED, SUSPENDED
    admitted_on DATE DEFAULT CURRENT_DATE
);

CREATE TABLE parents (
    id SERIAL PRIMARY KEY,
    user_id INT UNIQUE REFERENCES users(id),
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(150),
    occupation VARCHAR(100)
);

CREATE TABLE student_parents (
    student_id INT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    parent_id INT NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    relationship VARCHAR(30),             -- Mother, Father, Guardian
    PRIMARY KEY (student_id, parent_id)
);

CREATE TABLE enrollments (
    id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES students(id),
    class_id INT NOT NULL REFERENCES classes(id),
    academic_year_id INT NOT NULL REFERENCES academic_years(id),
    enrolled_on DATE DEFAULT CURRENT_DATE,
    UNIQUE (student_id, academic_year_id)
);

-- ========== MODULE 2: ATTENDANCE & GRADES ==========
CREATE TABLE attendance (
    id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES students(id),
    class_id INT NOT NULL REFERENCES classes(id),
    subject_id INT REFERENCES subjects(id),  -- NULL = daily attendance
    date DATE NOT NULL,
    status VARCHAR(10) NOT NULL,             -- PRESENT, ABSENT, LATE, EXCUSED
    remarks TEXT,
    marked_by INT REFERENCES users(id),
    UNIQUE (student_id, date, subject_id)
);

CREATE TABLE assessments (
    id SERIAL PRIMARY KEY,
    class_subject_id INT NOT NULL REFERENCES class_subjects(id),
    term_id INT NOT NULL REFERENCES terms(id),
    title VARCHAR(100) NOT NULL,             -- Quiz 1, Midterm, Exam
    type VARCHAR(20),                        -- QUIZ, ASSIGNMENT, EXAM
    max_score NUMERIC(6,2) NOT NULL,
    weight NUMERIC(5,2) DEFAULT 100,
    date DATE
);

CREATE TABLE grades (
    id SERIAL PRIMARY KEY,
    assessment_id INT NOT NULL REFERENCES assessments(id) ON DELETE CASCADE,
    student_id INT NOT NULL REFERENCES students(id),
    score NUMERIC(6,2) NOT NULL,
    comment TEXT,
    entered_by INT REFERENCES users(id),
    UNIQUE (assessment_id, student_id)
);

-- ========== MODULE 3: FEES & PAYMENTS ==========
CREATE TABLE fee_structures (
    id SERIAL PRIMARY KEY,
    class_id INT NOT NULL REFERENCES classes(id),
    term_id INT NOT NULL REFERENCES terms(id),
    name VARCHAR(100) NOT NULL,              -- Tuition, Boarding, Uniform
    amount NUMERIC(12,2) NOT NULL
);

CREATE TABLE invoices (
    id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES students(id),
    term_id INT NOT NULL REFERENCES terms(id),
    total_amount NUMERIC(12,2) NOT NULL,
    due_date DATE,
    status VARCHAR(15) DEFAULT 'UNPAID',     -- UNPAID, PARTIAL, PAID
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE payments (
    id SERIAL PRIMARY KEY,
    invoice_id INT NOT NULL REFERENCES invoices(id),
    amount NUMERIC(12,2) NOT NULL,
    method VARCHAR(20),                      -- CASH, BANK, MOBILE_MONEY
    reference VARCHAR(100),                  -- bank slip / MoMo transaction ID
    paid_on TIMESTAMP DEFAULT NOW(),
    received_by INT REFERENCES users(id)
);

-- ========== MODULE 4: TIMETABLES & ANNOUNCEMENTS ==========
CREATE TABLE rooms (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    capacity INT
);

CREATE TABLE timetable_slots (
    id SERIAL PRIMARY KEY,
    class_subject_id INT NOT NULL REFERENCES class_subjects(id),
    room_id INT REFERENCES rooms(id),
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    CHECK (end_time > start_time)
);

CREATE TABLE announcements (
    id SERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    audience VARCHAR(20) DEFAULT 'ALL',      -- ALL, TEACHERS, STUDENTS, PARENTS, CLASS
    class_id INT REFERENCES classes(id),     -- used when audience = CLASS
    posted_by INT NOT NULL REFERENCES users(id),
    posted_at TIMESTAMP DEFAULT NOW(),
    expires_on DATE
);

-- ========== SEED DATA ==========
INSERT INTO roles (name) VALUES ('ADMIN'), ('TEACHER'), ('STUDENT'), ('PARENT'), ('ACCOUNTANT');

-- Check: lists every table created (should be 20)
SELECT table_name FROM information_schema.tables
WHERE table_schema = 'public' ORDER BY table_name;