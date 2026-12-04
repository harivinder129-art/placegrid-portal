# PlaceGrid — Full-Stack Placement Management Portal with Automated Resume Parsing

Enterprise placement management platform built with **Java 26 (Spring Boot 4.2)**, **React 19 (TypeScript + Vite)**, and **MySQL 8.4 LTS (Flyway)** featuring automated candidate resume parsing and conflict-aware recruiter interview scheduling workflows.

## Architecture & Repository Layout

- `backend/` — Spring Boot 4.2 REST API, Spring Security 7 JWT auth, Flyway SQL migrations, Apache PDFBox + POI resume parsing engine, match scoring, and conflict-aware interview scheduler
- `frontend/` — React 19 + TypeScript + Vite SPA with dedicated Candidate, Recruiter, and Placement Admin portals
- `docker-compose.yml` — MySQL 8.4 LTS container configuration for local/production database

## Quick Start

### 1. Database (MySQL 8.4 LTS)
```bash
docker compose up -d
```
Or point `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` to an existing MySQL 8 instance with schema `placement_portal`.

> **Zero-Setup Dev Profile:** To run locally without MySQL installed, activate the `dev` profile (`--spring.profiles.active=dev`), which boots an embedded H2 database in MySQL compatibility mode executing the same Flyway migrations and demo seed data.

### 2. Backend (Spring Boot 4.2 + Java 26)
Ensure `JAVA_HOME` points to JDK 26 (`C:\Program Files\Java\jdk-26` on Windows):
```powershell
cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-26"
.\gradlew.bat test
.\gradlew.bat bootRun --args="--spring.profiles.active=dev"
```

### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```

## Demo Credentials (Seeded in `V2__seed_demo_data.sql`)
- **Placement Admin:** `admin@placegrid.edu` / `Admin@123`
- **Recruiter:** `recruiter@acmetech.io` / `Recruiter@123`
- **Candidate:** `ananya.sharma@campus.edu` / `Candidate@123`
