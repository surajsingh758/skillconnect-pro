# SkillConnect Pro

An online learning platform. Students browse and enrol in courses, pay for them, and manage
their enrolments. Admins manage the catalog, users and enrolments.
Built as a Spring Boot microservices backend with a React frontend.

## Architecture

```
React (Vite) :5173
   ├──> auth-service       :8081  ── auth_db
   ├──> course-service     :8082  ── course_db
   └──> enrollment-service :8083  ── enrollment_db ──REST──> course-service
```

| Service | Responsibility |
|---|---|
| auth-service | Register, login, JWT access tokens, rotating refresh tokens, roles (STUDENT / ADMIN), profile, change password, admin user management |
| course-service | Course CRUD, search, filter, sort, paging, DRAFT / PUBLISHED / ARCHIVED lifecycle |
| enrollment-service | Enrol, payment (mock provider), My Enrollments, cancel with refund window, admin list and statistics, email notification |

Each service validates the JWT itself and enforces roles, using one shared signing secret.

## Tech stack
Java 17, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL 16, JWT (jjwt), Maven, Docker,
JUnit 5 and MockMvc, Swagger (springdoc), React 18, Vite, React Router, Axios.

## Run it
Prerequisites: JDK 17+, Node 20+, Docker Desktop.

1. `docker compose up -d` (PostgreSQL on port 5433, creates the three databases)
2. Start the three services (IDE, or `mvn spring-boot:run` inside each folder)
3. `cd frontend && npm install && npm run dev`, then open http://localhost:5173

Default admin: `admin@skillconnect.com` / `Admin@123`. Students register themselves.
Swagger: http://localhost:8081/swagger-ui.html (also 8082 and 8083).

## Features
**Student:** register and log in, browse and search courses (filters, sorting, paging), enrol,
pay (mock gateway with a simulated-failure option), My Enrollments, cancel (full refund within
7 days), change password.
**Admin:** dashboard with revenue and enrolment statistics, create, edit, publish, archive and
restore courses, manage users (role, enable or disable), filtered list of all enrolments.

## Security
BCrypt password hashing, short-lived access tokens (15 min) with rotating refresh tokens stored as
SHA-256 hashes and reuse detection, role checks on every service, validation on all inputs,
disabled accounts cannot log in or refresh, global error handling with consistent JSON errors.

## Tests
`mvn test` inside each service (in-memory H2, no Docker needed): [N] automated tests.

## Database
`schema.sql` holds the tables for all three databases (Hibernate creates them automatically on start).

## API
Postman collection: `postman/SkillConnect-Pro.postman_collection.json`. Swagger UI on each service.

## Limitations
The payment provider is a mock (the gateway is behind an interface, so Razorpay or Stripe can be
added). Emails are logged by default (set `MAIL_ENABLED=true` with SMTP credentials to send them).
Tokens are kept in browser storage, and a production deployment would use httpOnly cookies.

## Repository
[GitHub link here]