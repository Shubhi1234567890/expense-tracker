# Expense Tracker

## Project Overview

Expense Tracker is a full-stack web application developed using Java 21, Spring Boot, MySQL and Thymeleaf. It enables registered users to record, manage and monitor their daily expenses through a web dashboard and REST APIs.

The project demonstrates layered architecture, dependency injection, database integration, authentication and authorization, validation, centralized exception handling, automated testing, continuous integration and Docker-based containerization.

## Features

- User registration, login and logout
- User-specific expense management and ownership checks
- Add, view, update and delete expenses
- Retrieve individual expenses by ID
- Category-based filtering through the dashboard and REST APIs
- Custom categories when OTHER is selected
- Paginated expense history with newest-first sorting
- Total expense amount and transaction count
- Category-wise spending summaries and percentage-based progress bars
- Input validation and centralized exception handling
- Optimistic locking to prevent conflicting updates
- Database schema management with Flyway
- Automated unit, repository, validation and integration tests
- GitHub Actions continuous integration
- Containerized Spring Boot and MySQL services using Docker Compose

## Technology Stack

| Technology | Purpose |
|------------|---------|
| Java 21 | Programming language |
| Spring Boot | Application development |
| Spring MVC | Web and REST API development |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| MySQL 8.4 | Relational database (Docker environment) |
| H2 | Isolated in-memory test database |
| Flyway | Version-controlled database migrations |
| Thymeleaf | Server-side template engine |
| HTML, CSS and JavaScript | User interface and interactions |
| Gradle | Build and dependency management |
| Postman | Manual REST API testing |
| JUnit 5 | Automated testing |
| Mockito | Mocking dependencies |
| Git and GitHub | Version control and repository hosting |
| GitHub Actions | Continuous integration |
| Docker | Application containerization |
| Docker Compose | Multi-container orchestration |

## Application Architecture

The application follows a layered architecture.

```text
Browser / Postman
        |
        v
Spring Security
        |
        v
Controller Layer (REST / MVC)
        |
        v
Service Layer
        |
        v
Repository Layer
        |
        v
Spring Data JPA / Hibernate
        |
        v
MySQL Database
```

| Layer | Responsibility |
|-------|----------------|
| Controller | Handles HTTP requests, REST responses and Thymeleaf views |
| Service | Implements business logic, authorization checks, validation, calculations and transaction boundaries |
| Repository | Executes database queries, including user-specific filtering, pagination and aggregation |
| Entity | Maps the Expense and User entities to database tables |
| DTO | Transfers validated request and response data without directly exposing entities |
| Mapper | Converts DTOs to entities and entities to response DTOs |
| Exception | Centralizes error handling for REST and web requests |
| Security | Manages authentication, protected routes and session-based access |

Read operations use read-only transactions where appropriate. Write operations use transactions to maintain consistency. Expense totals and category summaries are calculated in the database rather than loading all expenses into memory.

### Docker Architecture

```text
Browser (http://localhost:9091)
            |
            v
Spring Boot container (app)
         Port 9091
            |
      Docker network
            |
            v
MySQL container (db)
         Port 3306
            |
            v
Persistent volume (mysql-data)
```

Docker Compose manages both containers, networking, environment variables, the MySQL health check and persistent storage. The database is accessible to the application over the internal Docker network and is not published to the host.

## Database Schema

Database name: `expense_tracker`

### expenses

| Column | Data Type | Description |
|--------|-----------|-------------|
| id | BIGINT | Primary key, auto-increment |
| title | VARCHAR(100) | Required expense title |
| amount | DECIMAL(10,2) | Required amount; positive values enforced by application validation |
| category | VARCHAR(50) | Required expense category, stored as an enum string |
| custom_category | VARCHAR(100) | Custom category when OTHER is selected |
| expense_date | DATE | Required expense date |
| description | VARCHAR(255) | Optional description |
| version | BIGINT | Optimistic locking version |
| user_id | BIGINT | References the expense owner in the users table |

### users

| Column | Data Type | Constraints |
|--------|-----------|-------------|
| id | BIGINT | Primary key, auto-increment |
| username | VARCHAR(100) | NOT NULL, UNIQUE |
| password | VARCHAR(255) | NOT NULL |

The Expense entity has a many-to-one relationship with User. New expenses are associated with the authenticated user. The service scopes retrieval, modification, deletion and summary queries to the current user.

### Database Migrations

Flyway manages schema changes using versioned SQL migrations in:

```text
src/main/resources/db/migration/
```

The application uses Hibernate schema validation (`ddl-auto=validate`) rather than automatic schema modification for MySQL. Flyway records applied migrations in the `flyway_schema_history` table.

## Web Interface

| Page | URL |
|------|-----|
| Login | http://localhost:9091/login |
| Registration | http://localhost:9091/register |
| Dashboard | http://localhost:9091/dashboard |
| Add expense | http://localhost:9091/dashboard/add |

The dashboard provides expense history, pagination, category filtering, totals, category-wise spending summaries and edit/delete actions.

## REST API Endpoints

Base URL: `http://localhost:9091`

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /expenses | Add an expense for the authenticated user |
| GET | /expenses | Retrieve the authenticated user's expenses |
| GET | /expenses/{id} | Retrieve an owned expense by ID |
| PUT | /expenses/{id} | Update an owned expense |
| DELETE | /expenses/{id} | Delete an owned expense |
| GET | /expenses/category/{category} | Filter the user's expenses by category |
| GET | /expenses/total | Calculate the user's total expenses |

The expense endpoints require authentication. When testing with Postman, use an authenticated session and include the required CSRF token for state-changing requests if CSRF protection applies. Do not disable security simply to test the APIs.

### Sample API Request

POST /expenses

Content-Type: application/json

```json
{
  "title": "Lunch",
  "amount": 150.00,
  "category": "FOOD",
  "expenseDate": "2026-12-08",
  "description": "Office cafeteria"
}
```

A successful creation returns HTTP 201 Created with the expense data and a generated ID. The application also tracks an optimistic locking version, which must be included with update requests. Use the latest version returned for the expense.

For a custom category, set `category` to `OTHER` and supply a valid `customCategory` value.

## Input Validation

The application uses Jakarta Bean Validation and service-level validation.

- Title is required and must not exceed 100 characters.
- Amount is required, must be positive, and may have up to 8 integer digits and 2 decimal digits.
- Category must be a valid expense category.
- For OTHER, the custom category is required, must contain only letters and spaces, and must not exceed 50 characters.
- Expense date is required and cannot be in the future.
- Description must not exceed 255 characters.
- Page number cannot be negative; page size must be between 1 and 100.
- Update requests must include the current expense version.

## Exception Handling

Centralized exception handling provides meaningful REST error responses and user-friendly web error pages.

| HTTP status | Meaning |
|-------------|---------|
| 200 OK | Successful retrieval or update |
| 201 Created | Expense created |
| 204 No Content | Expense deleted |
| 400 Bad Request | Invalid request or validation failure |
| 403 Forbidden | Access denied, including invalid CSRF tokens where applicable |
| 404 Not Found | Expense not found or not owned by the current user |
| 409 Conflict | Conflicting expense update |
| 500 Internal Server Error | Unexpected application error |

Unauthenticated browser requests to protected pages are redirected to the login page.

## Getting Started

### Prerequisites

- Git
- Java Development Kit 21 and Gradle (or a working Gradle Wrapper) to build the application from source
- Docker Desktop or Docker Engine with Docker Compose for the recommended containerized setup
- MySQL Server for the non-Docker setup only
- Postman or MySQL Workbench (optional)

### 1. Clone the Repository

```powershell
git clone https://github.com/Shubhi1234567890/expense-tracker.git
cd expense-tracker
```

### 2. Run Using Docker (Recommended)

Start Docker Desktop and wait for the Docker Engine to become ready.

Create a `.env` file in the project root (alongside the Compose file). Use your own strong, distinct passwords:

```dotenv
DB_USERNAME=expense_user
DB_PASSWORD=your_app_database_password
MYSQL_ROOT_PASSWORD=your_separate_root_password
```

Do not use the MySQL root account as `DB_USERNAME`. The application uses an ordinary database user. Never commit your actual `.env` file.

On PowerShell, existing environment variables can override the values in `.env`. If stale values are causing conflicts, remove them from the current shell before starting Compose:

```powershell
Remove-Item Env:DB_USERNAME -ErrorAction SilentlyContinue
Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:MYSQL_ROOT_PASSWORD -ErrorAction SilentlyContinue
```

Build the executable Spring Boot JAR:

```powershell
gradle clean bootJar
```

Build the image and start Spring Boot and MySQL:

```powershell
docker compose up -d --build
```

Verify the status and startup logs:

```powershell
docker compose ps
docker compose logs --tail 100 app
```

Wait for MySQL to become healthy and Spring Boot to finish startup. Open:

**http://localhost:9091/login**

Register an account and log in to access the dashboard. The Docker database is separate from a locally installed MySQL database.

The application runs with the production profile inside Docker and connects using:

```text
jdbc:mysql://db:3306/expense_tracker
```

The Compose service name `db` resolves to the MySQL container. Application port 9091 is published to localhost only.

### Daily Docker Commands

| Command | Purpose |
|---------|---------|
| `docker compose up -d` | Start the existing application and database containers |
| `docker compose ps` | Check container status |
| `docker compose logs -f app` | Follow Spring Boot logs |
| `docker compose logs -f db` | Follow MySQL logs |
| `docker compose down` | Stop and remove containers, preserving named database storage |

After modifying Java code or resources, rebuild the JAR and image:

```powershell
gradle clean bootJar
docker compose up -d --build
```

**Important:** Do not run `docker compose down -v` unless you intentionally want to delete the Docker database volume and its data. MySQL initialization credentials are applied when the database volume is first initialized; changing `.env` does not automatically change passwords in an existing database.

### Docker Configuration Files

| File | Purpose |
|------|---------|
| Dockerfile | Packages the Spring Boot JAR in a Java 21 runtime image |
| docker-compose.yml | Defines the application and MySQL services, networking, health checks and volume |
| .dockerignore | Excludes unnecessary and sensitive files from the Docker build context |
| .env | Supplies local environment variables (not committed) |
| .gitignore | Excludes credentials and generated files |
| application-prod.properties | Production-profile application configuration |

### 3. Run Without Docker (Alternative)

Stop the Docker stack first if it is using port 9091.

Start your local MySQL server and create the database if it does not already exist:

```sql
CREATE DATABASE IF NOT EXISTS expense_tracker;
```

Use an authorized MySQL account with the permissions required to run Flyway migrations and application queries. On a new database, Flyway creates the required tables automatically. Do not manually execute an outdated schema script before running the migrations.

Set the database credentials in PowerShell:

```powershell
$env:DB_USERNAME = "your_mysql_username"
$env:DB_PASSWORD = "your_mysql_password"
```

The default local JDBC URL is `jdbc:mysql://localhost:3306/expense_tracker`.

Start the application:

```powershell
gradle bootRun
```

Alternatively, if the Gradle Wrapper is working:

```powershell
.\gradlew.bat bootRun
```

Access the login page at http://localhost:9091/login.

## Automated Testing

The project uses JUnit 5, Mockito, Spring Boot testing and H2.

| Test coverage | Purpose |
|---------------|---------|
| Mapper tests | DTO/entity conversion and update mapping |
| Service tests | Business logic, user ownership, CRUD, pagination, totals and validation |
| Service validation tests | Jakarta Bean Validation on service methods |
| Repository tests | JPA queries, user isolation, database constraints and optimistic locking |
| Transaction tests | Transaction commit, rollback, and read-only/write configuration |
| Application and web tests | Spring context startup and HTTP request handling |

Database integration tests use isolated H2 databases and the test profile, with Flyway disabled and Hibernate creating and dropping the test schema. Service unit tests mock repository dependencies. H2 tests do not replace verification against MySQL.

Run the complete test suite:

```powershell
gradle clean test
```

Run the full build, including tests:

```powershell
gradle clean build
```

View the generated HTML test report:

```text
build/reports/tests/test/index.html
```

The report from the latest build is the source of truth for the test count and pass/fail status.

## Continuous Integration

GitHub Actions automates application compilation, testing and build validation using Java 21 and Gradle.

Workflow:

```text
.github/workflows/ci.yml
```

The CI workflow runs the Gradle build and uploads test reports for troubleshooting. Check the Actions tab of the GitHub repository for the latest workflow result.

Docker image publishing and automated deployment are not part of the documented CI setup.

## Security and Configuration

- Spring Security provides form-based authentication and logout.
- Protected routes require authentication.
- Expense ownership is enforced by user-scoped service and repository queries.
- Input DTOs and business rules validate incoming data.
- Optimistic locking protects updates against stale versions.
- Database credentials are supplied through environment variables.
- Docker uses a non-root application process and a separate non-root MySQL user.
- MySQL is not published to the Docker host and the web application is bound to localhost.
- Sensitive environment files are excluded from version control and the Docker build context.

Before committing, verify that credentials are not tracked:

```powershell
git check-ignore .env
git ls-files .env
```

The first command should report `.env`; the second should produce no output.

This setup is intended for local development and demonstration. Public production deployment would require additional security review, HTTPS, secure secret management and operational monitoring.

## Concepts Implemented

- Object-Oriented Programming, IoC and Dependency Injection
- Layered Architecture and RESTful API Development
- Spring MVC, Spring Security and Server-Side Rendering
- JPA, Hibernate, Entity Relationships and DTO Mapping
- Bean Validation and Global Exception Handling
- Transaction Management and Optimistic Locking
- Database Migrations, Pagination and Database Aggregation
- Unit Testing, Mocking and Integration Testing
- Gradle Build Management, Git and Continuous Integration
- Docker Images, Containers, Networks, Volumes and Health Checks

## Future Enhancements

- Monthly expense reports and date-based filtering
- Budget management
- Additional expense analytics and visualizations
- CSV export
- Automated Docker image build and publishing through CI/CD
- Production deployment with HTTPS and monitoring

## Author

Shubhi Katiyar
