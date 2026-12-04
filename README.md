# Online Library Management System

A full-stack **Online Library Management System** built with **Java 17 (Jakarta Servlets on Apache Tomcat 10.1)**, **React + TypeScript**, and **Supabase PostgreSQL (JDBC)**.

## Architecture Overview

- **Frontend (`frontend/`)**: React + TypeScript + Vite SPA with separate Admin and Member portals.
- **Backend (`backend/`)**: Java 17 + Jakarta Servlets packaged as `ROOT.war` for Apache Tomcat 10.1:
  - `servlet/`: Thin HTTP controllers under `/api/*`
  - `service/`: Business logic, input validation, fine calculation, and JDBC transaction boundaries
  - `dao/`: Plain JDBC with `PreparedStatement`s
  - `filter/`: Session/RBAC authorization (`AuthFilter`), CSRF protection, CORS, and SPA routing fallback
  - `config/`: HikariCP connection pool configured from environment variables
- **Database (`database/`)**: Supabase PostgreSQL accessed over SSL via the **Session Pooler** (IPv4-compatible, supports `PreparedStatement`s).
- **Single-Origin Deployment**: In production, React static assets are bundled into `ROOT.war` so Tomcat serves both UI and `/api/*` from one public URL.

## Prerequisites

- **Java 17** (JDK 17)
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm**
- **Apache Tomcat 10.1** (for local WAR deployment) or **Docker**
- A **Supabase** project (PostgreSQL)

## Database Setup (Supabase)

1. Open your Supabase project's **SQL Editor**.
2. Run [`database/01_schema.sql`](database/01_schema.sql) to create the tables, constraints, and indexes.
3. Copy `.env.example` to `.env` and fill in your **Supabase Session Pooler** JDBC URL (`port 5432`, `sslmode=require`), user, and password.

## Local Development

### 1. Backend (Java 17 + Maven)
```bash
cd backend
mvn clean package
```
Deploy `backend/target/ROOT.war` to Apache Tomcat 10.1 with the environment variables from `.env` set.

### 2. Frontend (React + TypeScript)
```bash
cd frontend
npm install
npm run dev
```
Vite runs on `http://localhost:5173` and proxies `/api/*` requests to `http://localhost:8080`.

## Public Deployment (Docker + Render / Koyeb)

The included `Dockerfile` builds the React frontend, packages it into `ROOT.war` with Maven, and runs it on `tomcat:10.1-jdk17-temurin`.

1. Push this repository to GitHub.
2. Create a new **Web Service** (Docker) on **Render** or **Koyeb**.
3. Set environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_INIT_EMAIL`, `ADMIN_INIT_PASSWORD`).
4. Deploy to get a public `https://` URL.
