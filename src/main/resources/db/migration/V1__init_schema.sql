CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department_name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_name UNIQUE (department_name)
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(25) NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    department_id BIGINT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE INDEX idx_users_role ON users (role);
CREATE INDEX idx_users_department_id ON users (department_id);
CREATE INDEX idx_users_is_active ON users (is_active);

CREATE TABLE issue_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    default_department_id BIGINT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_issue_categories PRIMARY KEY (id),
    CONSTRAINT uk_issue_categories_name UNIQUE (category_name),
    CONSTRAINT fk_issue_categories_department FOREIGN KEY (default_department_id) REFERENCES departments (id)
);

CREATE INDEX idx_issue_categories_default_dept ON issue_categories (default_department_id);
CREATE INDEX idx_issue_categories_is_active ON issue_categories (is_active);

CREATE TABLE complaints (
    id BIGINT NOT NULL AUTO_INCREMENT,
    complaint_number VARCHAR(32) NOT NULL,
    citizen_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category_id BIGINT NOT NULL,
    department_id BIGINT NULL,
    assigned_officer_id BIGINT NULL,
    priority VARCHAR(20) NOT NULL,
    ai_suggested_category_id BIGINT NULL,
    ai_suggested_priority VARCHAR(20) NULL,
    ai_confidence DOUBLE NULL,
    ai_explanation VARCHAR(500) NULL,
    ai_analysis_source VARCHAR(30) NULL,
    status VARCHAR(30) NOT NULL,
    location_address VARCHAR(255) NOT NULL,
    area VARCHAR(120) NOT NULL,
    landmark VARCHAR(160) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    submitted_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6) NULL,
    closed_at DATETIME(6) NULL,
    CONSTRAINT pk_complaints PRIMARY KEY (id),
    CONSTRAINT uk_complaints_number UNIQUE (complaint_number),
    CONSTRAINT fk_complaints_citizen FOREIGN KEY (citizen_id) REFERENCES users (id),
    CONSTRAINT fk_complaints_category FOREIGN KEY (category_id) REFERENCES issue_categories (id),
    CONSTRAINT fk_complaints_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_complaints_officer FOREIGN KEY (assigned_officer_id) REFERENCES users (id),
    CONSTRAINT fk_complaints_ai_category FOREIGN KEY (ai_suggested_category_id) REFERENCES issue_categories (id)
);

CREATE INDEX idx_complaints_citizen_id ON complaints (citizen_id);
CREATE INDEX idx_complaints_category_id ON complaints (category_id);
CREATE INDEX idx_complaints_department_id ON complaints (department_id);
CREATE INDEX idx_complaints_assigned_officer_id ON complaints (assigned_officer_id);
CREATE INDEX idx_complaints_status ON complaints (status);
CREATE INDEX idx_complaints_priority ON complaints (priority);
CREATE INDEX idx_complaints_is_public ON complaints (is_public);
CREATE INDEX idx_complaints_submitted_at ON complaints (submitted_at);

CREATE TABLE complaint_attachments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    stored_file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    attachment_type VARCHAR(30) NOT NULL,
    uploaded_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_complaint_attachments PRIMARY KEY (id),
    CONSTRAINT uk_complaint_attachments_stored_name UNIQUE (stored_file_name),
    CONSTRAINT fk_complaint_attachments_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id),
    CONSTRAINT fk_complaint_attachments_uploader FOREIGN KEY (uploaded_by) REFERENCES users (id)
);

CREATE INDEX idx_complaint_attachments_complaint_id ON complaint_attachments (complaint_id);
CREATE INDEX idx_complaint_attachments_uploaded_by ON complaint_attachments (uploaded_by);

CREATE TABLE complaint_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    officer_id BIGINT NOT NULL,
    assigned_by BIGINT NOT NULL,
    assigned_at DATETIME(6) NOT NULL,
    assignment_remarks VARCHAR(500) NULL,
    is_current BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_complaint_assignments PRIMARY KEY (id),
    CONSTRAINT fk_complaint_assignments_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id),
    CONSTRAINT fk_complaint_assignments_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_complaint_assignments_officer FOREIGN KEY (officer_id) REFERENCES users (id),
    CONSTRAINT fk_complaint_assignments_assigned_by FOREIGN KEY (assigned_by) REFERENCES users (id)
);

CREATE INDEX idx_complaint_assignments_complaint_id ON complaint_assignments (complaint_id);
CREATE INDEX idx_complaint_assignments_officer_id ON complaint_assignments (officer_id);
CREATE INDEX idx_complaint_assignments_is_current ON complaint_assignments (is_current);

CREATE TABLE complaint_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NOT NULL,
    changed_by BIGINT NOT NULL,
    remarks VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_complaint_status_history PRIMARY KEY (id),
    CONSTRAINT fk_complaint_status_history_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id),
    CONSTRAINT fk_complaint_status_history_changed_by FOREIGN KEY (changed_by) REFERENCES users (id)
);

CREATE INDEX idx_complaint_status_history_complaint_id ON complaint_status_history (complaint_id);
CREATE INDEX idx_complaint_status_history_created_at ON complaint_status_history (created_at);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_notifications_user_id ON notifications (user_id);
CREATE INDEX idx_notifications_user_read ON notifications (user_id, is_read);
CREATE INDEX idx_notifications_created_at ON notifications (created_at);

CREATE TABLE feedback (
    id BIGINT NOT NULL AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    citizen_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comments VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_feedback PRIMARY KEY (id),
    CONSTRAINT uk_feedback_complaint UNIQUE (complaint_id),
    CONSTRAINT fk_feedback_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id),
    CONSTRAINT fk_feedback_citizen FOREIGN KEY (citizen_id) REFERENCES users (id)
);

CREATE INDEX idx_feedback_citizen_id ON feedback (citizen_id);
