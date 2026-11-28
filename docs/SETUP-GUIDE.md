# CampusFlow — Step-by-Step Setup Guide (Windows & Cross-Platform)

## 1. Prerequisites

- **Java JDK 21** (or newer JDK targeting Java 21)
- **MySQL Server 8.0+** running on `localhost:3306`
- **Node.js 20+** and **npm 10+**

## 2. Database Setup

Log into MySQL and create the database (if not already present):
```sql
CREATE DATABASE IF NOT EXISTS studentdb;
```

> **Note:** Flyway runs automatically on startup (`baseline-on-migrate=true`, `baseline-version=1`). Existing `students` and `course` records from Lab Experiments 1–9 are preserved intact.

## 3. Configure MySQL Credentials (Never Commit Secrets)

Create a git-ignored `application-local.properties` file in the repository root:
```properties
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
```
Or set environment variables in PowerShell:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
```

## 4. Start the Spring Boot Backend (Port 8081)

### Option A — Development Profile (with Fictional Sample Data Seeding)
Seeds 5 departments, 12 faculty, 60 demo students, 15 courses, attendance, exams/grades, timetable, fees, and announcements idempotently:
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```
Default dev demo accounts (overridable via `DEMO_ADMIN_PASSWORD`, `DEMO_FACULTY_PASSWORD`, `DEMO_STUDENT_PASSWORD`):
- **Admin:** `admin` / `Admin@123`
- **Faculty:** `faculty` / `Faculty@123`
- **Student:** `student` / `Student@123`

### Option B — Standard Mode (No Demo Seeding)
```powershell
.\mvnw.cmd spring-boot:run
```

## 5. Start the React Frontend (Port 5173)

Open a second terminal:
```powershell
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173** in your browser.
