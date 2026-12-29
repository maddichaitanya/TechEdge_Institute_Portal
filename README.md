# TechEdge Institute Portal

A web portal for a technical training institute: course catalogue, batches, offers, enrollment
with an approval workflow, timed online exams with server-side scoring, placements, and
moderated student feedback.

**Stack:** Spring Boot 4.0.10, Java 25, Spring Data JPA (Hibernate), MySQL 8, Spring Security with JWT,
springdoc-openapi (Swagger UI), plain HTML/CSS/JavaScript frontend.

## Project layout

```
techedge-portal/
  backend/    Spring Boot application (package com.techedge.portal)
  frontend/   14 plain HTML pages, js/ and css/
  database/   schema.sql, seed.sql
  docs/       ER-diagram.png, TechEdge.postman_collection.json
```

## Setup from a clean machine

1. **Install:** JDK 25 (or the version in `pom.xml`), Maven, MySQL 8, Git, VS Code with the Live Server extension.
2. **Database:** in MySQL Workbench, run `database/schema.sql`, then `database/seed.sql`.
   This creates the `techedge` database, 16 tables, sample data and the login accounts below.
3. **Backend settings:** create `backend/src/main/resources/application-local.properties`
   (it is ignored by Git) with your own values:
   ```properties
   spring.datasource.password=<your MySQL password>
   jwt.secret=<a random text of at least 32 characters>
   ```
   Other settings are in `application.properties`. If your MySQL user is not `root` or the
   address differs, change `spring.datasource.username` and `spring.datasource.url`.
4. **Run the backend:** run `PortalApplication` from the IDE, or `mvn spring-boot:run` in `backend/`.
   It starts on `http://localhost:8080`. `spring.jpa.hibernate.ddl-auto=validate` means the app
   refuses to start if the tables do not match the entities.
5. **Run the frontend:** open the `frontend` folder in VS Code, right-click `index.html`,
   choose **Open with Live Server** (`http://127.0.0.1:5500`). Do not open the files by double-clicking.
   The API address is the single constant in `frontend/js/config.js`.
6. **API documentation:** `http://localhost:8080/swagger-ui.html`.

## Seeded logins (password for all: `Password@123`)

| Role | Email | Notes |
|---|---|---|
| Admin | admin@techedge.in | Full access to the admin panel |
| Student | rohit.patil@example.com | Has a graduation year |
| Student | sneha.k@example.com | Has no graduation year (tests null handling) |
| Student | inactive@example.com | Deactivated: login is refused |

## API conventions

- Base URL `http://localhost:8080/api/v1`, header `Authorization: Bearer <access token>`.
- Every success response is `{ success, message, data }`. Every error is
  `{ success, message, errors?, timestamp, path }` and never contains a stack trace.
- Lists use `?page=0&size=10&sort=field,asc` and return `content, page, size, totalElements, totalPages, last`.
- Status codes: 400 bad input, 401 missing or invalid token, 403 wrong role or not the owner,
  404 not found, 409 business-rule conflict, 422 valid format but impossible values.
- Access tokens last 1 hour, refresh tokens 7 days. Passwords are stored with BCrypt.

## Design decisions

- **Offers:** an offer is live when it is active and today is between `valid_from` and `valid_to`
  (decided on the server). If several live offers apply to a course, **the highest discount wins**.
  A coupon code must belong to a live offer that is linked to the course.
- **Enrollment:** APPLIED -> APPROVED or REJECTED; APPROVED -> ACTIVE; ACTIVE -> COMPLETED or DROPPED.
  Any other move returns 409. **A seat is taken when an admin approves** and returned on
  REJECTED or DROPPED. Approval and the seat change happen in one transaction, and the seat
  update is a single SQL statement, so two admins cannot take the last seat together.
- **Price snapshot:** `original_fee`, `payable_fee` and `applied_offer` are stored on the
  enrollment when the student applies (three columns added to the brief's schema), so a later
  offer change cannot alter what the student agreed to pay.
- **Exams:** the correct answers never leave the server before submission. The deadline is computed
  on the server. A late submission scores only the answers saved before the deadline and is marked EXPIRED.
  An exam can be started only if its question marks add up to its total marks.
- **Locked exams:** once any student has attempted an exam, its questions, duration and marks
  cannot be changed, so past results stay correct.
- **Extra endpoints beyond the brief:** `GET /courses/{id}/activate`-style reactivation
  (`PATCH /courses/{id}/activate`, `PATCH /offers/{id}/activate`), `GET /offers/{id}/courses`,
  `GET /exams/all`, `PUT /exams/{id}`, `PATCH /exams/{id}/active`, question list, edit and delete,
  `POST /auth/change-password`, `POST /contact` (logs the message, no email is sent).
- **Contact form:** the message is written to the server log. Email delivery is out of scope.

## Endpoints: implemented and skipped

**Implemented:** all endpoints of the six modules in the brief (auth, courses, batches, offers,
enrollment, exams and attempts, placements, companies, feedback), plus the extras listed above.

**Skipped:** `<list anything you did not build, for example: attendance, PDF certificates, charts,
rate limiting, refresh-token rotation, global search>`

## Known bugs and limitations

- No rate limiting on login, so passwords can be guessed repeatedly.
- Refresh tokens are not rotated and cannot be revoked. A changed password does not end old sessions
  until their access token expires (1 hour).
- Tokens are kept in `localStorage`, which JavaScript on the same page can read. The pages therefore
  never insert API text with `innerHTML`.
- The course list runs two extra queries per course (offer and batch count). This is fine for pages
  of 10 or less, and would need batching for larger pages.
- Placement `package_lpa` is public. `<add any bug you found and did not fix>`

## Tests

Run `mvn test` in `backend/`. Import `docs/TechEdge.postman_collection.json` into Postman for API checks.
