-- Run this once to create the database, or let Hibernate ddl-auto=update handle resume_reports.
-- CREATE DATABASE resume_analyzer;

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS resume_reports (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    file_name VARCHAR(255),
    resume_text TEXT,
    job_description TEXT,
    ats_score INTEGER,
    skills_match_score INTEGER,
    experience_match_score INTEGER,
    keyword_match_score INTEGER,
    formatting_score INTEGER,
    matching_skills TEXT,     -- comma separated, or store as JSON string
    missing_skills TEXT,      -- comma separated, or store as JSON string
    experience_summary TEXT,
    suggestions TEXT,         -- JSON array as string
    improved_bullets TEXT,    -- JSON array of {original, improved} as string
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS skills (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) UNIQUE NOT NULL,
    category VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS job_descriptions (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255),
    content TEXT,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_resume_reports_created_at ON resume_reports(created_at DESC);
