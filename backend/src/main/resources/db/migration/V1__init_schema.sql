-- PlaceGrid Enterprise Placement Management Portal
-- MySQL 8.4 LTS & H2-MySQL-mode compatible DDL

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(160) NOT NULL,
    role VARCHAR(32) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE candidate_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    phone VARCHAR(40),
    department VARCHAR(120),
    degree VARCHAR(120),
    graduation_year INT,
    cgpa DECIMAL(4,2),
    years_of_experience DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    skills_json LONGTEXT,
    headline VARCHAR(240),
    linkedin_url VARCHAR(255),
    github_url VARCHAR(255),
    portfolio_url VARCHAR(255),
    location VARCHAR(140),
    placement_status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    active_resume_id BIGINT,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_candidate_user UNIQUE (user_id),
    CONSTRAINT fk_candidate_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE recruiter_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    company_name VARCHAR(180) NOT NULL,
    industry VARCHAR(120),
    company_website VARCHAR(255),
    designation VARCHAR(120),
    phone VARCHAR(40),
    verified BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_recruiter_user UNIQUE (user_id),
    CONSTRAINT fk_recruiter_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE resumes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    candidate_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(140) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    parse_status VARCHAR(32) NOT NULL,
    parse_confidence INT NOT NULL DEFAULT 0,
    parse_error VARCHAR(500),
    uploaded_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_resume_candidate FOREIGN KEY (candidate_id) REFERENCES candidate_profiles(id) ON DELETE CASCADE
);

CREATE TABLE parsed_resume_data (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    resume_id BIGINT NOT NULL,
    extracted_name VARCHAR(180),
    extracted_email VARCHAR(190),
    extracted_phone VARCHAR(60),
    linkedin_url VARCHAR(255),
    github_url VARCHAR(255),
    portfolio_url VARCHAR(255),
    summary_text LONGTEXT,
    raw_text LONGTEXT,
    skills_json LONGTEXT,
    education_json LONGTEXT,
    experience_json LONGTEXT,
    projects_json LONGTEXT,
    certifications_json LONGTEXT,
    warnings_json LONGTEXT,
    estimated_experience_months INT NOT NULL DEFAULT 0,
    detected_cgpa DECIMAL(4,2),
    parsed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_parsed_resume UNIQUE (resume_id),
    CONSTRAINT fk_parsed_resume FOREIGN KEY (resume_id) REFERENCES resumes(id) ON DELETE CASCADE
);

CREATE TABLE job_postings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recruiter_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    company_name VARCHAR(180) NOT NULL,
    job_type VARCHAR(32) NOT NULL,
    work_mode VARCHAR(32) NOT NULL,
    location VARCHAR(160) NOT NULL,
    ctc_min_lpa DECIMAL(6,2),
    ctc_max_lpa DECIMAL(6,2),
    min_cgpa DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    min_experience_years DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    eligible_departments_json LONGTEXT,
    required_skills_json LONGTEXT,
    preferred_skills_json LONGTEXT,
    interview_rounds_json LONGTEXT,
    description LONGTEXT NOT NULL,
    application_deadline TIMESTAMP(6),
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_job_recruiter FOREIGN KEY (recruiter_id) REFERENCES recruiter_profiles(id) ON DELETE CASCADE
);

CREATE TABLE job_applications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    candidate_id BIGINT NOT NULL,
    resume_id BIGINT,
    status VARCHAR(32) NOT NULL,
    match_score INT NOT NULL DEFAULT 0,
    matched_skills_json LONGTEXT,
    missing_skills_json LONGTEXT,
    eligibility_passed BOOLEAN NOT NULL DEFAULT TRUE,
    eligibility_notes VARCHAR(500),
    recruiter_notes LONGTEXT,
    applied_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_job_candidate UNIQUE (job_id, candidate_id),
    CONSTRAINT fk_app_job FOREIGN KEY (job_id) REFERENCES job_postings(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_candidate FOREIGN KEY (candidate_id) REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_resume FOREIGN KEY (resume_id) REFERENCES resumes(id) ON DELETE SET NULL
);

CREATE TABLE interviews (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    round_number INT NOT NULL DEFAULT 1,
    round_type VARCHAR(40) NOT NULL,
    interviewer_name VARCHAR(160) NOT NULL,
    interviewer_email VARCHAR(190) NOT NULL,
    scheduled_start TIMESTAMP(6) NOT NULL,
    scheduled_end TIMESTAMP(6) NOT NULL,
    mode VARCHAR(32) NOT NULL,
    meeting_link_or_venue VARCHAR(350) NOT NULL,
    status VARCHAR(32) NOT NULL,
    candidate_response_note VARCHAR(500),
    reschedule_reason VARCHAR(500),
    notes LONGTEXT,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_interview_application FOREIGN KEY (application_id) REFERENCES job_applications(id) ON DELETE CASCADE
);

CREATE TABLE interview_feedback (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    interview_id BIGINT NOT NULL,
    technical_rating INT NOT NULL,
    communication_rating INT NOT NULL,
    problem_solving_rating INT NOT NULL,
    overall_recommendation VARCHAR(32) NOT NULL,
    comments LONGTEXT,
    submitted_by VARCHAR(190) NOT NULL,
    submitted_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_feedback_interview UNIQUE (interview_id),
    CONSTRAINT fk_feedback_interview FOREIGN KEY (interview_id) REFERENCES interviews(id) ON DELETE CASCADE
);

CREATE TABLE placement_offers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    offered_ctc_lpa DECIMAL(6,2) NOT NULL,
    role_title VARCHAR(200) NOT NULL,
    joining_date DATE,
    offer_expires_at TIMESTAMP(6),
    status VARCHAR(32) NOT NULL,
    notes LONGTEXT,
    extended_at TIMESTAMP(6) NOT NULL,
    responded_at TIMESTAMP(6),
    CONSTRAINT uq_offer_application UNIQUE (application_id),
    CONSTRAINT fk_offer_application FOREIGN KEY (application_id) REFERENCES job_applications(id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT,
    actor_email VARCHAR(190) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT,
    details_json LONGTEXT,
    created_at TIMESTAMP(6) NOT NULL
);

CREATE INDEX idx_resumes_candidate ON resumes(candidate_id);
CREATE INDEX idx_jobs_status ON job_postings(status);
CREATE INDEX idx_apps_job ON job_applications(job_id);
CREATE INDEX idx_apps_candidate ON job_applications(candidate_id);
CREATE INDEX idx_interviews_window ON interviews(scheduled_start, scheduled_end);
CREATE INDEX idx_interviews_interviewer ON interviews(interviewer_email);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
