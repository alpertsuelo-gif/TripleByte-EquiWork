
# EquiWork
### A Java-Based Informal Job Posting and Matching System

EquiWork is a web-based job-posting and matching platform developed using Java. It aims to make informal and short-term employment opportunities more accessible, organized, and transparent by connecting individuals seeking temporary work with job providers offering small-scale tasks.

The platform provides a centralized environment where users can publish job opportunities, create worker profiles, browse available jobs, and apply for opportunities that match their skills and qualifications.

EquiWork focuses on improving the recruitment process through skill-based job matching, predefined fair-wage validation guidelines, First-Come, First-Served (FCFS) application allocation, and persistent digital recordkeeping.

---

## 1. Problem Being Addressed

In the Philippines, informal and micro-job opportunities such as household errands, minor repairs, tutoring, cleaning, and other short-term services are commonly advertised through personal referrals, word-of-mouth communication, Facebook groups, and other informal networks.

These fragmented methods create several problems:

- **Fragmented Job Listings:** Job opportunities are scattered across different platforms and communication channels.
- **Poor Skill-to-Job Matching:** Workers and job providers have difficulty determining whether skills and qualifications match specific tasks.
- **Unclear Compensation:** Informal negotiations can result in inconsistent or unfair payment expectations.
- **Unfair Job Allocation:** Individuals without established personal connections may have fewer opportunities.
- **Lack of Accessible Records:** Job agreements, applications, and compensation details may be difficult to retrieve.

EquiWork addresses these challenges by providing a centralized and structured system for discovering, matching, and allocating informal job opportunities.

## 2. Project Objectives

### General Objective

To develop and deploy EquiWork, a Java-based informal job posting and matching system that improves accessibility to micro-job opportunities by centralizing job information and supporting skill-based matching, fair-wage validation, and transparent application allocation.

### Specific Objectives

1. Develop a centralized platform where job providers can publish available micro-jobs and informal workers can browse and apply for suitable opportunities.
2. Implement job search and filtering features based on job category, location, skills, and compensation.
3. Implement skill-based job matching, predefined fair-wage validation rules, and First-Come, First-Served (FCFS) application allocation.
4. Deploy the application online with continuous data storage.
5. Implement input validation, access controls, and safeguards for user information and job listings.
6. Evaluate the system through functional and user testing.

## 3. Target Users

EquiWork is designed for two primary user groups:

### Job Seekers / Informal Workers

- Individuals looking for temporary or short-term employment.
- Students seeking part-time or small-scale job opportunities.
- Individuals offering services such as tutoring, cleaning, repairs, and household assistance.
- Freelancers and individuals interested in micro-job opportunities.

### Job Providers

- Individuals looking for assistance with small-scale tasks.
- Households needing temporary services.
- Small businesses requiring short-term assistance.
- Individuals seeking workers with specific skills or qualifications.

## 4. Main Features

### 4.1 Centralized Job Posting

Allows job providers to publish opportunities with descriptions, categories, locations, required skills, and compensation.

### 4.2 Worker Profiles

Allows workers to register their skills and capabilities to support more relevant job matching.

### 4.3 Job Search and Filtering

Enables workers to browse and filter available opportunities according to relevant criteria, including category, location, skills, and compensation.

### 4.4 Skill-Based Job Matching

Matches or recommends available opportunities based on registered worker skills and the qualifications specified by job providers.

### 4.5 Compensation Validation System

The employer dashboard checks proposed pay before publication. Pay below a configured minimum, or a request with no matching guideline, is rejected with HTTP 422. Successful checks and job/application responses expose the matched minimum, guideline version, and source label; postings retain the reference that was used when they were published. The employer and worker views identify a posting as meeting a sample guideline only when that validation metadata is present.

Guidelines are seeded EquiWork demonstration references, not official wage determinations. The current seed covers the listed classifications, hourly/daily/per-job periods, and PHP. Matching uses classification, pay period, and currency. The submitted location is retained for the job and shown as context, but does not currently select a location-specific guideline. Postings created through older/non-dashboard job creation flows, or saved before validation metadata was added, are marked as not checked rather than represented as validated.

### 4.6 First-Come, First-Served (FCFS) Application Allocation

Employers review submitted applicants in ascending `appliedAt` order; application ID breaks timestamp ties deterministically. Only the earliest non-cancelled pending applicant can be accepted, and the employee and employer views show the applicant's queue position and status.

Applications are submitted manually. The `autoQueueMatches` setting is currently saved as a preference but does not automatically match or apply to jobs. Job postings also do not define a slot/capacity limit, so FCFS currently controls acceptance order rather than the number of workers accepted.

### 4.7 Digital Record System

Maintains retrievable job-posting and application records for employees and employers. Employees can search and filter **Digital Records** in the job workspace; employers can search and filter application outcomes in the dashboard's **Digital Records** view and review archived postings in **Job History**. Records include posting details and status, application status and timestamps, agreed compensation, arrival/no-show/cancellation/completion outcomes, recorded cancellation compensation, and both review directions.

The employee record endpoint is `GET /api/employee/applications`; employer records are available through `GET /api/employer/jobs` and `GET /api/employer/applicants`. Records remain available across account sessions while the backend is running. The current `jdbc:h2:mem:equiworkdb` configuration is in-memory, so records do not survive a backend process restart.

## 5. Technologies Used

| Technology | Purpose |
|---|---|
| Java | Primary programming language and application development |
| Object-Oriented Programming (OOP) | Organizing application components and system logic |
| Web Technologies | Web-based user interface (specific technologies to be confirmed) |
| Database / Data Storage | Persistent storage of user and job information (specific technology to be confirmed) |

## 6. Team Members and Roles

| Team Member | Role |
|---|---|
| Alpert Timothy Suelo | Project Lead |
| Jacob Gabriel Celerio | Backend Developer |
| Charles Jullianne Arile | Frontend Developer |

## 7. OOP Concepts Demonstrated

The employee jobs, settings, and profile backend uses these concepts where they fit the work:

| OOP concept | How it is used |
|---|---|
| **Classes and Objects** | `Employee`, `EmployeeSettings`, `JobPosting`, and `JobApplication` are classes. The services create and use their objects to represent an employee's profile and preferences, job listings, and applications. |
| **Methods** | Controller methods handle HTTP operations; service methods search jobs, update profiles and settings, save jobs, and apply or cancel applications. Entity accessors expose and update individual values. |
| **Encapsulation** | Entity and DTO state is stored in private fields and accessed through getters and setters. Service methods validate requests and control repository persistence. |
| **Inheritance** | `Employee` and `Employer` extend the abstract `Account` class and reuse its shared identity and account fields. |
| **Polymorphism** | `Employee` and `Employer` override `Account` role and dashboard methods. Controllers depend on `EmployeeWorkspaceService` and `JobService` interfaces, whose default service classes provide the implementations. |
| **Abstraction** | `Account` defines common account behavior without being instantiated directly. The workspace and job service interfaces describe operations without coupling controllers to their implementation details. |
| **Exception Handling** | Request validation errors and known account errors are handled in `GlobalExceptionHandler`. Job and employee services raise `ResponseStatusException` for missing resources, forbidden roles, duplicate applications, and invalid state changes; the handler returns an appropriate HTTP status and message. |
| **Arrays/Data Handling** | The backend handles collections such as employee skills and preferred locations with Java `List`/`ArrayList`, and returns lists of jobs, saved jobs, and applications. These collections are persisted through JPA element collections or repositories. |

## 8. Instructions for Running the Program

From the repository root, start the backend with `cd backend` followed by `.\mvnw.cmd spring-boot:run` on Windows (or `sh ./mvnw spring-boot:run` on macOS/Linux). The API listens on `http://localhost:8080`.

Sign in through `Frontend/signIn.html` to receive a JWT. Employee and employer pages send that token as a Bearer token to these endpoints:

| Page / feature | API |
|---|---|
| Employee profile | `GET` and `PUT /api/employee/profile` |
| Employee settings | `GET` and `PUT /api/employee/settings` |
| Browse and filter jobs | `GET /api/jobs` (optional `keyword`, `location`, `category`, `employmentType`, and `minPay` query parameters) |
| Employer job listings and publishing | `GET` and `POST /api/employer/jobs` |
| Employer wage validation | `POST /api/employer/wage-check` |
| Employer profile and settings | `GET` and `PUT /api/employer/profile` |
| Employer applicants | `GET /api/employer/applicants`; `GET /api/employer/jobs/{jobId}/applicants`; `PATCH /api/employer/jobs/{jobId}/applicants/{applicationId}` |
| Employer posting status | `PATCH /api/employer/jobs/{jobId}`; archived posting deletion uses `DELETE /api/employer/jobs/{jobId}` |
| Saved jobs | `GET /api/employee/saved-jobs`; `POST` or `DELETE /api/employee/saved-jobs/{jobId}` |
| Employee applications | `GET /api/employee/applications`; `POST` or `DELETE /api/employee/applications/{jobId}`; apply to employer postings with `POST /api/jobs/{jobId}/applications` |

Employer routes require an employer JWT; submitting an application to an employer posting requires an employee JWT.
Employer postings and employee job browsing/applications now use the same job and application records. Employee registration, login, and profile responses include the account's first name, last name, and display name.

The current backend uses an in-memory H2 database, so data is cleared when the backend process stops. Employee job listings remain empty until employers publish postings.

## 9. Sample Screenshots

Screenshots of the EquiWork application will be added here to demonstrate its user interface and main functionalities.

## 10. Known Limitations

The following are potential limitations and constraints of the system:

1. **Predefined Compensation Guidelines:** The compensation validation system relies on predefined guidelines and does not constitute an official wage determination.
2. **Skill-Based Matching Constraints:** Matching accuracy depends on the accuracy and completeness of user-provided skills and job requirements.
3. **FCFS Allocation:** The system prioritizes submitted applicants based on timestamps; it does not evaluate applicant suitability as part of the queue.
4. **Automatic Matching and Capacity:** Skill-based automatic applications and job slot limits are not implemented; workers apply manually, and employers accept in FCFS order.
5. **User-Provided Information:** The reliability of job listings and worker profiles depends on the accuracy of submitted information.
6. **Internet Dependency:** Access to the deployed web-based platform requires an internet connection.
7. **Scope of Employment:** The system focuses on informal and short-term job opportunities rather than comprehensive professional recruitment.

## 11. Future Improvements

Potential improvements for future versions include:

- Integration of user ratings and reviews to improve accountability.
- More advanced job recommendation and matching algorithms.
- Additional verification mechanisms for workers and job providers.
- Improved notification systems for job applications and status updates.
- Expanded compensation guidelines based on job categories and locations.
- Improved security and privacy protection.
- Mobile-friendly interface and potential mobile application development.
- Additional reporting and analytics features for job providers.

## 12. Project Contributors and Acknowledgments

EquiWork was developed collaboratively by:

- **Alpert Timothy Suelo**
- **Jacob Gabriel Celerio**
- **Charles Jullianne Arile**

All members contributed to the planning and development of the project.

We acknowledge the resources and references that helped establish the foundation of EquiWork, particularly research concerning informal employment, labor-market accessibility, skills mismatches, and compensation challenges in the Philippines.

The project was developed with the objective of promoting more accessible, organized, and transparent informal employment opportunities through technology.

---

## Project Information

| Details | Description |
|---|---|
| **Project Name** | EquiWork |
| **Programming Language** | Java |
| **Project Type** | Web-Based Job Posting and Matching System |
| **Development Approach** | Object-Oriented Programming (OOP) |
