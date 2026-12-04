# EquiWork
### A Java-Based Informal Job Posting and Matching System

EquiWork is a web-based job-posting and matching platform developed using Java and Spring Boot. It aims to make informal and short-term employment opportunities more accessible, organized, and transparent by connecting individuals seeking temporary work with job providers offering small-scale tasks.

The platform provides a centralized environment where users can publish job opportunities, create worker profiles, browse available jobs, and apply for opportunities that match their skills and qualifications.

EquiWork focuses on improving the recruitment process through skill-based job matching, predefined fair-wage validation guidelines, First-Come, First-Served (FCFS) application allocation, and digital recordkeeping.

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

The employee record endpoint is `GET /api/employee/applications`; employer records are available through `GET /api/employer/jobs` and `GET /api/employer/applicants`. Records remain available across account sessions while the backend is running. The current `jdbc:h2:mem:equiworkdb` configuration uses an in-memory H2 database, so records do **not** survive a backend process restart.

## 5. Technologies Used

| Technology | Purpose |
|---|---|
| **Java** | Primary programming language used to implement backend classes, services, and business logic. |
| **Spring Boot** | Backend framework used to configure and run the application and expose REST API endpoints. |
| **Spring Web / REST API** | Handles HTTP requests and responses between the frontend and backend through controllers and API endpoints. |
| **Object-Oriented Programming (OOP)** | Organizes application logic through classes, objects, encapsulation, inheritance, polymorphism, and abstraction. |
| **HTML, CSS, and JavaScript** | Build and operate the browser-based user interface, page layouts, styling, client-side state, and interactions. |
| **JPA / Spring Data JPA** | Maps Java entity classes to database records and provides repository-based data access and persistence operations. |
| **H2 Database** | Provides the current in-memory relational database configured as `jdbc:h2:mem:equiworkdb`. Data is cleared when the backend process stops. |
| **JWT Authentication** | Uses JSON Web Tokens to authenticate requests and support role-based access for employees and employers. |
| **Maven** | Manages the backend build and execution through the included Maven Wrapper. |

## 6. Team Members and Roles

| Team Member | Role |
|---|---|
| Alpert Timothy Suelo | Project Lead |
| Jacob Gabriel Celerio | Backend Developer |
| Charles Jullianne Arile | Frontend Developer |

## 7. OOP Concepts Demonstrated

EquiWork applies object-oriented programming concepts throughout its backend entities, services, and controllers.

| OOP Concept | How It Is Used in EquiWork |
|---|---|
| **Classes and Objects** | Classes such as `Account`, `Employee`, `Employer`, `JobPosting`, and `JobApplication` define the structure of system entities. Their objects represent actual accounts, job listings, and applications handled by the system. |
| **Methods** | Methods define system actions. Examples include `publish()`, `apply()`, `updateStatus()`, `confirmArrival()`, and `markCompleted()`. |
| **Encapsulation** | Entity and DTO state is stored in private fields and accessed through getters and setters. Service methods validate requests and control repository persistence. |
| **Inheritance** | `Employee` and `Employer` extend the abstract `Account` class and reuse its shared identity and account fields. |
| **Polymorphism** | `Employee` and `Employer` override `Account` role and dashboard methods. Controllers also depend on service interfaces whose default service classes provide implementations. |
| **Abstraction** | `Account` defines common account behavior without being instantiated directly. The workspace and job service interfaces describe operations without coupling controllers to their implementation details. |
| **Exception Handling** | Request validation errors and known account errors are handled in `GlobalExceptionHandler`. Job and employee services raise `ResponseStatusException` for missing resources, forbidden roles, duplicate applications, and invalid state changes; handlers return appropriate HTTP statuses and messages. |
| **Arrays / Data Handling** | The backend handles collections such as employee skills and preferred locations with Java `List`/`ArrayList`, and returns lists of jobs, saved jobs, and applications. These collections are persisted through JPA element collections or repositories. The frontend also uses JavaScript arrays to manage and display records. |

## 8. Instructions for Running the Program

From the repository root, start the backend with:

**Windows PowerShell**
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**
```bash
cd backend
sh ./mvnw spring-boot:run
```

The API listens on `http://localhost:8080`.

Sign in through `Frontend/signIn.html` to receive a JWT. Employee and employer pages send that token as a Bearer token to the relevant endpoints.

### Main API Endpoints

| Page / Feature | API |
|---|---|
| Employee profile | `GET` and `PUT /api/employee/profile` |
| Employee settings | `GET` and `PUT /api/employee/settings` |
| Browse and filter jobs | `GET /api/jobs` (optional `keyword`, `location`, `category`, `employmentType`, and `minPay` query parameters) |
| Employer job listings and publishing | `GET` and `POST /api/employer/jobs` |
| Employer wage validation | `POST /api/employer/wage-check` |
| Employer profile | `GET` and `PUT /api/employer/profile` |
| Employer applicants | `GET /api/employer/applicants`; `GET /api/employer/jobs/{jobId}/applicants`; `PATCH /api/employer/jobs/{jobId}/applicants/{applicationId}` |
| Employer posting status | `PATCH /api/employer/jobs/{jobId}`; archived posting deletion uses `DELETE /api/employer/jobs/{jobId}` |
| Saved jobs | `GET /api/employee/saved-jobs`; `POST` or `DELETE /api/employee/saved-jobs/{jobId}` |
| Employee applications | `GET /api/employee/applications`; `POST` or `DELETE /api/employee/applications/{jobId}`; apply to employer postings with `POST /api/jobs/{jobId}/applications` |

Employer routes require an employer JWT; submitting an application to an employer posting requires an employee JWT.

Employer postings and employee job browsing/applications use the same job and application records. Employee registration, login, and profile responses include the account's first name, last name, and display name.

**Database note:** The current backend uses an in-memory H2 database. Data is cleared when the backend process stops. Employee job listings remain empty until employers publish postings.

## 9. Sample Screenshots

Screenshots of the EquiWork application can be added here to demonstrate its user interface and main functionalities.

## 10. Known Limitations

1. **In-Memory Database:** The current H2 database configuration clears stored data when the backend process stops. Persistent production storage requires a persistent database configuration.
2. **Static Compensation Guidelines:** The wage check feature utilizes fixed benchmark criteria instead of live regional adjustments or legally binding minimum wage metrics.
3. **Manual Skill Matching Bounds:** Matching effectiveness relies on user-provided qualifications and task entries rather than automated predictive modeling algorithms.
4. **FCFS Allocation Trade-Offs:** Ordering qualified applicants by submission time maintains order and clarity, yet it might pass over applicants possessing higher expertise.
5. **Dependence on User Accuracy:** Posting and profile validity rely on self-reported details, as third-party background screening falls outside current system parameters.
6. **Manual Application Submission:** Applications are submitted by employees. The `autoQueueMatches` setting is stored as a preference but does not automatically match or apply to jobs.
7. **Web-Only Network Requirements:** Accessing the web system demands an active internet connection via a browser, with offline functionality and standalone mobile apps currently unsupported.

## 11. Future Improvements

Potential improvements for future versions include:

- Replacing the in-memory H2 database with persistent database storage.
- Expanding compensation guidelines based on job categories and locations.
- Improving skill-based job recommendations and matching algorithms.
- Adding additional verification mechanisms for workers and job providers.
- Improving notifications for job applications and status updates.
- Strengthening security and privacy protection.
- Developing a more mobile-friendly interface and potential mobile application.
- Adding reporting and analytics features for job providers.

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
| **Backend Framework** | Spring Boot |
| **Frontend Technologies** | HTML, CSS, JavaScript |
| **Persistence Technology** | JPA / Spring Data JPA |
| **Current Database** | H2 (in-memory) |
| **Authentication** | JWT |
| **Project Type** | Web-Based Job Posting and Matching System |
| **Development Approach** | Object-Oriented Programming (OOP) |
