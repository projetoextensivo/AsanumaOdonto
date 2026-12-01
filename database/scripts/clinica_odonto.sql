create database asodontoconfig;

USE asodontoconfig;

CREATE TABLE clinic_users (
    id VARCHAR(64) PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    role VARCHAR(32) NOT NULL,
    password VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL
);

CREATE TABLE clinic_settings (
    id VARCHAR(64) PRIMARY KEY,
    clinic_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL DEFAULT '',
    email VARCHAR(254) NOT NULL DEFAULT '',
    address VARCHAR(255) NOT NULL DEFAULT '',
    open_time TIME NOT NULL,
    close_time TIME NOT NULL,
    demo BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_clinic_settings_hours CHECK (open_time < close_time)
);

CREATE TABLE employees (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    email VARCHAR(254) NULL UNIQUE,
    role VARCHAR(32) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE specialties (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(45) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL DEFAULT ''
);

CREATE TABLE patients (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    age SMALLINT NOT NULL,
    birth_date DATE NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(254) NOT NULL DEFAULT '',
    cpf VARCHAR(14) NOT NULL DEFAULT '',
    insurance VARCHAR(120) NOT NULL DEFAULT '',
    allergies VARCHAR(2000) NOT NULL DEFAULT '',
    notes VARCHAR(4000) NOT NULL DEFAULT '',
    status VARCHAR(32) NOT NULL,
    CONSTRAINT ck_patients_age CHECK (age BETWEEN 0 AND 120),
    CONSTRAINT ck_patients_status CHECK (status IN ('Ativo', 'Inativo', 'Em tratamento', 'Retorno'))
);

CREATE TABLE procedures (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(1000) NOT NULL DEFAULT '',
    specialty_id VARCHAR(64) NOT NULL,
    duration SMALLINT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_procedures_specialty FOREIGN KEY (specialty_id) REFERENCES specialties(id),
    CONSTRAINT ck_procedures_duration CHECK (duration BETWEEN 5 AND 480),
    CONSTRAINT ck_procedures_price CHECK (price >= 0)
);

CREATE TABLE appointments (
    id VARCHAR(64) PRIMARY KEY,
    patient_id VARCHAR(64) NOT NULL,
    procedure_id VARCHAR(64) NOT NULL,
    employee_id VARCHAR(64) NOT NULL,
    appointment_date DATE NOT NULL,
    appointment_time TIME NOT NULL,
    duration SMALLINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    payment VARCHAR(32) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    discount DECIMAL(10,2) NOT NULL DEFAULT 0,
    notes VARCHAR(4000) NOT NULL DEFAULT '',
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointments_procedure FOREIGN KEY (procedure_id) REFERENCES procedures(id),
    CONSTRAINT fk_appointments_employee FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT ck_appointments_duration CHECK (duration > 0),
    CONSTRAINT ck_appointments_values CHECK (price >= 0 AND discount >= 0 AND discount <= price)
);
CREATE INDEX idx_appointments_patient_date ON appointments(patient_id, appointment_date);
CREATE INDEX idx_appointments_employee_date ON appointments(employee_id, appointment_date, appointment_time);

CREATE TABLE clinical_records (
    id VARCHAR(64) PRIMARY KEY,
    patient_id VARCHAR(64) NOT NULL,
    record_date DATE NOT NULL,
    title VARCHAR(150) NOT NULL,
    notes VARCHAR(8000) NOT NULL,
    dentist VARCHAR(150) NOT NULL DEFAULT '',
    tooth VARCHAR(2) NOT NULL DEFAULT '',
    tooth_condition VARCHAR(32) NOT NULL,
    anamnesis VARCHAR(4000) NOT NULL DEFAULT '',
    category VARCHAR(32) NOT NULL,
    CONSTRAINT fk_records_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);
CREATE INDEX idx_records_patient_date ON clinical_records(patient_id, record_date);

CREATE TABLE app_data_migrations (
    version VARCHAR(100) PRIMARY KEY,
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
