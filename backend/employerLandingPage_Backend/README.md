# Employer landing page backend

This feature package is compiled into the existing Spring Boot application by the
build-helper configuration in `backend/pom.xml`. Run it from `backend/` with
`sh ./mvnw spring-boot:run`.

All routes below require a bearer JWT. Employer routes require the `EMPLOYER`
role; job applications require `EMPLOYEE`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/employer/jobs` | List and filter the employer's jobs |
| POST | `/api/employer/wage-check` | Preview the pay guideline check |
| POST | `/api/employer/jobs` | Validate and publish a job |
| PATCH | `/api/employer/jobs/{jobId}` | Archive or restore a job |
| DELETE | `/api/employer/jobs/{jobId}` | Delete an archived job |
| GET | `/api/employer/jobs/{jobId}/applicants` | List a job's applicants |
| GET | `/api/employer/applicants` | List applicants grouped by job |
| PATCH | `/api/employer/jobs/{jobId}/applicants/{applicationId}` | Accept the earliest pending applicant |
| POST | `/api/jobs/{jobId}/applications` | Apply to an active job as an employee |

The startup seeder inserts demo minimums (PHP 70/hour, PHP 560/day, PHP 500/job)
for each current job classification when the guideline table is empty. These
values are examples for exercising validation only—not legal or official wage
advice. Replace or update the seeded records before using them as real policy.

The feature uses the existing in-memory H2 database. Its records are lost when
the application stops.
