# SkillConnect Pro

Online platform where students browse and enroll in training courses, and admins manage the catalog.
Backend: Java 17, Spring Boot 3, Spring Security + JWT, Spring Data JPA, PostgreSQL.

## Services
| Service | Port | Database | Responsibility |
|---|---|---|---|
| auth-service | 8081 | auth_db | Register, login, JWT, roles (STUDENT / ADMIN) |
| course-service | 8082 | course_db | Course CRUD and search (writes are ADMIN only) |
| enrollment-service | 8083 | enrollment_db | Enroll, payment, My Enrollments, email confirmation |

enrollment-service calls course-service over REST (`GET /api/courses/{id}`) to verify the course and read its fee.

## Run locally
1. `docker compose up -d`  (PostgreSQL on port 5433, creates the three databases)
2. Start `auth-service`, `course-service`, `enrollment-service` (IDE or `mvn spring-boot:run` in each folder)

Default admin: `admin@skillconnect.com` / `Admin@123`
Swagger UI: `http://localhost:{8081|8082|8083}/swagger-ui.html`

## Enrollment flow
- Free course: `POST /api/enrollments` -> status `CONFIRMED` immediately, confirmation email.
- Paid course: `POST /api/enrollments` -> `PENDING_PAYMENT`, then `POST /api/payments/{id}/pay` -> `CONFIRMED` or `FAILED`.
- A failed payment can be retried by enrolling again. Duplicate enrollment returns 409.

## API summary
| Method | Path | Who |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | public |
| GET | /api/courses, /api/courses/{id} (`?keyword=&category=`) | public |
| POST / PUT / DELETE | /api/courses, /api/courses/{id} | ADMIN |
| POST | /api/enrollments  `{ "courseId": 1 }` | STUDENT |
| GET | /api/enrollments/my | logged-in user |
| GET | /api/enrollments | ADMIN |
| POST | /api/payments/{enrollmentId}/pay  `{ "method": "UPI", "simulateFailure": false }` | STUDENT |

## Email
Disabled by default (emails are written to the log). To send real mail set
`MAIL_ENABLED=true`, `MAIL_USERNAME` and `MAIL_PASSWORD` (Gmail app password) for enrollment-service.

## Tests
`mvn test` inside each service folder (in-memory H2, no Docker needed).
Postman collection: `postman/SkillConnect-Pro.postman_collection.json` (run the folders in order).

## Status
- [x] auth-service
- [x] course-service
- [x] enrollment-service (mock payment provider, async email)
- [ ] frontend (React)
