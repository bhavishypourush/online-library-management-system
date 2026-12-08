# Online Library Management System

A full-stack **Java Web-Based Library Management System** built with **Java 17**, **Jakarta Servlets**, **JDBC**, **Apache Tomcat 10.1**, **React + TypeScript**, and **Supabase PostgreSQL**.

---

## Live Project

**Live Demo (Render):** https://online-library-management-system-flo1.onrender.com/

The application is publicly accessible through the Render deployment above, which serves both the compiled React frontend and the Java Servlet backend (`/api/*`) from a single `ROOT.war` URL.

> **Demo Login Credentials** (visibly displayed on the login page):
> - **Librarian (Admin) Portal:** Username `admin` | Password `@123`
> - **Member Portal:** Username `member` | Password `@123`

---

## A. Introduction & Objectives

### Problem Statement
Manual and desktop-only library record-keeping makes searching books, tracking active borrowings, calculating overdue fines, and managing member accounts slow and error-prone.

### Purpose & Objectives
- Provide a centralized, web-accessible library management platform with separate **Librarian (Admin)** and **Member** portals.
- Maintain accurate, real-time book inventory using database transactions so `available_copies` never goes negative or out of sync with borrowing records.
- Enforce role-based access control, secure password hashing, and session/CSRF protection on a Java 17 backend.

---

## B. Project Features

### Librarian (Admin) Module
- **Admin Login:** Separate username/password authentication (`ADMIN` role).
- **Dashboard:** Live database statistics (total book titles, available/total copies, registered/active members, currently issued books, overdue count, total fines), category inventory summary, and recent borrowing activity.
- **Book Management:** Add, edit, search (title, author, ISBN, category), filter (category, availability), paginate, and safely delete or deactivate books (blocks deletion if active borrowings exist; soft-deactivates if historical borrowings exist).
- **Member Management:** Register members with BCrypt-hashed passwords, edit details, search/filter by status, activate/suspend accounts, and view per-member borrowing history.
- **Issue & Return Management:** Issue books to active members (enforcing availability, active status, and max borrow limit of 5), process returns with automatic overdue fine calculation (`$5.00/day`), and filter transactions (`ALL`, `ISSUED`, `OVERDUE`, `RETURNED`).
- **Notifications:** View system notifications and mark individual or all notifications as read.
- **Inventory & Circulation Reports:** Category-wise inventory summary, most borrowed books, date-range transaction reports, and **CSV export**.

### Member Module
- **Member Login:** Separate username/password authentication (`MEMBER` role).
- **Dashboard:** Membership summary, currently borrowed/overdue books, and recent notifications.
- **Book Search:** Search catalog by title, author, ISBN, or category; filter by category; view shelf location and real-time availability.
- **Borrow / Return:** Self-service borrowing of available books and returning of currently borrowed books.
- **Borrowing History:** View active, overdue, and returned records with issue/due/return dates and fines (scoped strictly to the logged-in member).
- **Profile:** View membership code/status and update permitted fields (`fullName`, `phone`, `department`).
- **Notifications:** View personal notifications and mark individual or all as read.

---

## C. Technology Stack

| Technology | Purpose | Where Used |
|---|---|---|
| **Java 17** | Core backend programming language | `backend/src/main/java/com/library/` |
| **Jakarta Servlets 6.0** | HTTP request/response controllers & filters | `servlet/` and `filter/` |
| **JDBC + PreparedStatements** | Relational database queries & transactions | `dao/` and `TransactionService.java` |
| **HikariCP 5.1.0** | High-performance JDBC connection pooling | `DatabaseConfig.java` |
| **Apache Tomcat 10.1** | Servlet container & WAR runtime | `Dockerfile` (`tomcat:10.1-jdk17-temurin`) |
| **Apache Maven 3.9+** | Java dependency management & WAR build | `backend/pom.xml` |
| **jBCrypt 0.4** | Adaptive password hashing | `PasswordUtil.java` |
| **Gson 2.10.1** | JSON serialization/deserialization | `JsonUtil.java` |
| **Supabase PostgreSQL** | Managed cloud PostgreSQL database (Session Pooler) | `database/` & `DatabaseConfig.java` |
| **React 18 + TypeScript + Vite** | Typed Single Page Application UI | `frontend/src/` |
| **JUnit 5** | Automated backend unit tests | `backend/src/test/java/` |
| **Docker** | Multi-stage container build for Render | `Dockerfile` |

### Why Java Backend & How Frontend Communicates
Java 17 with Jakarta Servlets owns **all** business logic, authentication, authorization, input validation, and database access. The React + TypeScript frontend communicates with the Java backend strictly over HTTP/JSON (`/api/*`) using `fetch(..., { credentials: "include" })` and `X-CSRF-Token` headers.

---

## D. System Architecture

1. User opens the application in a browser (`/`).
2. Tomcat serves the React + TypeScript SPA (`index.html` and `assets/*`).
3. React sends JSON/HTTP requests to `/api/*` with session cookies (`JSESSIONID`) and `X-CSRF-Token`.
4. `CorsFilter` and `AuthFilter` validate origin, session authentication, role (`ADMIN` vs `MEMBER`), and CSRF token.
5. Jakarta Servlets (`servlet/`) parse requests and delegate to the Service layer (`service/`).
6. Services enforce business rules, validation, and JDBC transaction boundaries, calling DAOs (`dao/`).
7. DAOs execute parameterized SQL (`PreparedStatement`) over HikariCP against Supabase PostgreSQL.
8. Servlets return uniform JSON (`{ "success": true, "data": ... }` or `{ "success": false, "error": ... }`) to the React UI.

```mermaid
flowchart LR
    U["User Browser (React + TypeScript SPA)"] -->|"HTTPS / JSON (/api/*)"| F["Tomcat 10.1 Filters (CorsFilter -> AuthFilter)"]
    F --> S["Jakarta Servlets (Auth, Book, Member, Transaction, Notification, Report)"]
    S --> SVC["Service Layer (Validation, Business Rules, JDBC Transactions)"]
    SVC --> DAO["DAO Layer (Plain JDBC + PreparedStatements)"]
    DAO -->|"HikariCP + SSL (Session Pooler)"| DB[("Supabase PostgreSQL")]
```

---

## E. Java Backend Implementation

```text
backend/src/main/java/com/library/
├── config/
│   ├── AppContextListener.java   # Startup pool init, schema check, demo account provisioning, cookie config
│   └── DatabaseConfig.java       # HikariCP pool from env vars (DB_URL, DB_USER, DB_PASSWORD)
├── filter/
│   ├── CorsFilter.java           # Credentialed CORS & OPTIONS preflight handling
│   ├── AuthFilter.java           # HttpSession, role-based access (/api/admin/*, /api/member/*), CSRF check
│   └── SpaFallbackFilter.java    # Forwards non-/api/* GET routes to /index.html
├── model/                        # User, Book, BorrowTransaction, Notification, DashboardStats
├── dao/                          # UserDao, BookDao, TransactionDao, NotificationDao, ReportDao
├── service/                      # AuthService, BookService, MemberService, TransactionService, NotificationService, ReportService
├── servlet/                      # HealthServlet, ReadyServlet, AuthServlet, BookServlet, MemberServlet, TransactionServlet, NotificationServlet, ReportServlet
└── util/                         # PasswordUtil (BCrypt), JsonUtil (Gson), ValidationUtil, AppException
```

- **Servlet Layer:** Thin HTTP controllers mapping `GET`, `POST`, `PUT`, `DELETE` under `/api/*`.
- **Service Layer:** Enforces business rules (e.g., ISBN uniqueness, max 5 active borrows, `SELECT ... FOR UPDATE` row locking during book issue/return, `$5.00/day` overdue fine calculation).
- **DAO Layer:** Plain JDBC with `PreparedStatement`s—transparent SQL with no heavy ORM overhead.

---

## F. Database Design

The Supabase PostgreSQL schema ([`database/01_schema.sql`](database/01_schema.sql) and [`database/02_add_username.sql`](database/02_add_username.sql)) consists of 4 tables:

1. **`users`**: Stores both `ADMIN` and `MEMBER` accounts (`id`, `username`, `full_name`, `email`, `password_hash`, `role`, `membership_code`, `phone`, `department`, `status`, `created_at`, `updated_at`).
2. **`books`**: Library catalog (`id`, `isbn`, `title`, `author`, `category`, `publisher`, `publish_year`, `shelf_location`, `total_copies`, `available_copies`, `is_active`, `created_at`, `updated_at`).
3. **`borrow_transactions`**: Tracks every issue and return (`id`, `book_id`, `member_id`, `issued_by`, `issue_date`, `due_date`, `return_date`, `status`, `fine_amount`, `remarks`, `created_at`, `updated_at`).
4. **`notifications`**: Member/system notifications (`id`, `user_id`, `title`, `message`, `type`, `is_read`, `related_transaction_id`, `created_at`).

[`database/03_seed_books.sql`](database/03_seed_books.sql) provides an idempotent seed of **15 sample books** using `ON CONFLICT (isbn) DO NOTHING`.

```mermaid
erDiagram
    users ||--o{ borrow_transactions : "borrows (member_id)"
    users ||--o{ borrow_transactions : "issues (issued_by)"
    books ||--o{ borrow_transactions : "is borrowed in (book_id)"
    users ||--o{ notifications : "receives (user_id)"
    borrow_transactions ||--o{ notifications : "triggers (related_transaction_id)"
```

---

## G. Authentication & Security

- **Role Separation:** Separate `/api/auth/admin/login` and `/api/auth/member/login` endpoints; `AuthService` rejects cross-portal logins (`403 Forbidden`).
- **Password Hashing:** `jBCrypt` (`cost = 12`) in `PasswordUtil`; `passwordHash` is marked `transient` so it is never serialized to JSON.
- **Session Security:** Server-side `HttpSession` with `req.changeSessionId()` rotation on login, `HttpOnly` cookies, and `SameSite=Lax` (or `SameSite=None; Secure` when `CORS_ALLOWED_ORIGIN` is configured).
- **CSRF Protection:** Per-session `SecureRandom` token validated via constant-time `MessageDigest.isEqual` on all state-changing (`POST`, `PUT`, `PATCH`, `DELETE`) authenticated requests.
- **SQL Injection & IDOR Prevention:** All SQL uses `PreparedStatement`s; member endpoints scope queries and mutations strictly to the `userId` stored in the server-side `HttpSession`.
- **Secret Management:** Database credentials are read exclusively from environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`).

---

## H. Project Folder Structure

```text
Online Library Management System/
├── backend/                  # Java 17 + Maven + Jakarta Servlets (builds ROOT.war)
├── database/
│   ├── 01_schema.sql         # Core PostgreSQL tables, constraints, indexes
│   ├── 02_add_username.sql   # Idempotent username column & unique index migration
│   └── 03_seed_books.sql     # Idempotent 15-book sample catalog seed
├── frontend/                 # React 18 + TypeScript + Vite SPA
├── scripts/
│   └── test-db-connection.ps1 # Local PowerShell helper to test Supabase connectivity
├── Dockerfile                # Multi-stage build (Node -> Maven -> Tomcat 10.1)
├── .env.example              # Environment variable template (no secrets)
└── README.md
```

---

## I. Installation & Local Setup

### Prerequisites
- **Java 17** (JDK 17)
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm**
- **Supabase PostgreSQL** project

### 1. Database Setup
1. Run `database/01_schema.sql` and `database/02_add_username.sql` in your Supabase **SQL Editor**.
2. Optionally run `database/03_seed_books.sql` to populate 15 sample books.

### 2. Environment Variables
Copy `.env.example` to `.env.local` (never commit `.env.local`) and set:
```dotenv
DB_URL=jdbc:postgresql://<your-supabase-pooler-host>:5432/postgres?sslmode=require
DB_USER=postgres.<your-project-ref>
DB_PASSWORD=<your-database-password>
```

### 3. Build & Run
```bash
# Build frontend
cd frontend
npm install
npm run build

# Build backend WAR & run unit tests
cd ../backend
mvn clean package
```
Deploy `backend/target/ROOT.war` to Apache Tomcat 10.1 with `DB_URL`, `DB_USER`, and `DB_PASSWORD` set. For local frontend dev with hot reload, run `npm run dev` in `frontend/` (proxies `/api/*` to `http://localhost:8080`).

---

## J. Deployment (Render)

The application is deployed on **Render** using the multi-stage [`Dockerfile`](Dockerfile):
1. **Stage 1 (Node 20):** Builds `frontend/` (`npm ci && npm run build`).
2. **Stage 2 (Maven + JDK 17):** Copies `frontend/dist/` into `backend/src/main/webapp/` and builds `ROOT.war`.
3. **Stage 3 (Tomcat 10.1 + JDK 17):** Runs `ROOT.war` bound to Render's dynamic `$PORT`.

**Official Live URL:** https://online-library-management-system-flo1.onrender.com/

---

## K. Testing & Verification

- **Automated Unit Tests (`backend/src/test/java/`):**
  - `AppContextListenerTest` (startup resilience when DB is unavailable)
  - `AuthFilterTest` (401 unauthenticated, 403 role isolation, 403 CSRF, valid session)
  - `CorsFilterTest` (allowed origins, rejected origins, `OPTIONS` preflight)
  - `AuthServiceTest` (`admin`/`@123`, `member`/`@123`, wrong password, wrong portal, suspended account)
  - `BookServiceTest`, `MemberServiceTest`, `TransactionServiceTest`, `NotificationServiceTest`, `PasswordUtilTest`, `ValidationUtilTest`, `HealthServletTest`, `ReadyServletTest`
- **Build Verification:** `npm run build` (`tsc && vite build`) and `mvn clean package` (compiles Java 17 and packages `ROOT.war`).
- **Database Connectivity Verification:** `DatabaseConfigTest` (runs `SELECT 1` when `DB_URL`, `DB_USER`, `DB_PASSWORD` are set) and `GET /api/ready` (`200` when DB is up, `503` when down).
- **Manual Verification:** Verified live on Render (`https://online-library-management-system-flo1.onrender.com/`).

---

## L. Limitations & Future Enhancements

- **Free-Tier Cold Start:** Render's free tier sleeps after inactivity, causing an initial ~30–50s wake-up delay.
- **Future Enhancements:** Email reminders for upcoming due dates, barcode/ISBN scanner integration, and member self-registration with admin approval.

---

## M. Team Members & Responsibilities

| Team Member | Designation | Responsibilities |
|---|---|---|
| **Rudraksh Tomar** | Team Leader | Project planning, team coordination, system design, task distribution and progress monitoring |
| **Aditya Singh** | Team Member | Frontend development, React components, user interface and application screens |
| **Bhavishy Pourush** | Team Member | Java backend development, database integration, authentication and deployment |

The team collaborated on integration, testing, documentation, and final project completion.

---

## N. Academic Evaluation Alignment (Java Web-Based Project)

| Evaluation Category | Marks | How This Project Demonstrates It |
|---|---:|---|
| **Code Quality & Testing** | 10 | Modular Java 17 (`servlet` -> `service` -> `dao` -> `util`), `PreparedStatement`s, HikariCP, BCrypt, CSRF/RBAC filters, and 34 JUnit 5 tests |
| **Teamwork & Collaboration** | 5 | Clear division of responsibilities across planning/design (Rudraksh Tomar), React UI (Aditya Singh), and Java backend/DB/deployment (Bhavishy Pourush) |
| **Innovation / Extra Effort** | 2 | Live cloud deployment on Render + Supabase PostgreSQL, single-origin Dockerized Tomcat `ROOT.war`, CSV report export, and `/api/health` + `/api/ready` probes |
| **Total** | **17** | |

---

## O. Conclusion

The **Online Library Management System** delivers a secure, responsive, and database-backed Java Web-Based solution for managing library catalogs, members, borrowing/return transactions, and reports, deployed and accessible online for academic evaluation.
