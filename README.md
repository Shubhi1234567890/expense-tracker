# Expense Tracker

## Project Overview

Expense Tracker is a full-stack web application developed
using Spring Boot, MySQL and Thymeleaf.

The application allows users to record, manage, update,
delete and monitor their daily expenses.

The project demonstrates layered architecture, REST API
development, database integration, dependency injection,
validation, exception handling and automated unit testing.

## Features

- Add new expenses
- View all expenses
- Retrieve expenses by ID
- Update existing expenses
- Delete expenses
- Filter expenses by category through REST APIs
- Calculate total expenses
- Display total transactions
- Input validation
- Global exception handling
- Thymeleaf-based web interface
- Automated unit testing

## Technology Stack

| Technology | Purpose |
|------------|---------|
| Java 21 | Programming language |
| Spring Boot | Application development |
| Spring MVC | Web application development |
| Spring Data JPA | Database access |
| Hibernate | ORM implementation |
| MySQL | Relational database |
| Thymeleaf | Server-side template engine |
| HTML and CSS | User interface |
| Gradle | Build and dependency management |
| Postman | REST API testing |
| JUnit | Unit testing |
| Mockito | Mocking dependencies |
| Git | Version control |
| GitHub | Repository hosting |

## Application Architecture

The application follows a layered architecture.

Browser / Postman
        |
        v
Controller Layer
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

### Controller Layer

Handles HTTP requests and responses.

- ExpenseController: REST API endpoints
- ExpenseViewController: Thymeleaf web pages

### Service Layer

Contains business logic, expense calculations,
validation and CRUD operations.

### Repository Layer

Uses Spring Data JPA to communicate with the database.

### Entity Layer

Represents the expenses database table.

### DTO Layer

Transfers data between the client and application
without directly exposing the entity.

### Mapper Layer

Converts Request DTOs into entities and entities
into Response DTOs.

### Exception Layer

Handles application exceptions and provides
appropriate error responses.

## Database Schema

Database Name: expense_tracker

Table Name: expenses

| Column | Data Type | Constraints |
|--------|-----------|-------------|
| id | BIGINT | Primary Key, Auto Increment |
| title | VARCHAR(100) | NOT NULL |
| amount | DECIMAL(10,2) | NOT NULL, Positive |
| category | VARCHAR(50) | NOT NULL |
| expense_date | DATE | NOT NULL |
| description | VARCHAR(255) | Optional |

## REST API Endpoints

Base URL: http://localhost:9091

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /expenses | Add an expense |
| GET | /expenses | Retrieve all expenses |
| GET | /expenses/{id} | Retrieve expense by ID |
| PUT | /expenses/{id} | Update an expense |
| DELETE | /expenses/{id} | Delete an expense |
| GET | /expenses/category/{category} | Filter by category |
| GET | /expenses/total | Calculate total expenses |

## Sample API Request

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

## Sample API Response

HTTP Status: 201 Created

```json
{
    "id": 1,
    "title": "Lunch",
    "amount": 150.00,
    "category": "FOOD",
    "expenseDate": "2026-12-08",
    "description": "Office cafeteria"
}
```

The actual ID is generated automatically by MySQL.

## Input Validation

The application validates incoming expense data using
Jakarta Bean Validation.

- Title must not be blank.
- Title must not exceed 100 characters.
- Amount must be provided and greater than zero.
- Amount must contain at most 8 integer and 2 decimal digits.
- Category must not be blank.
- Category must not exceed 50 characters.
- Expense date must be provided.
- Expense date cannot be in the future.
- Description must not exceed 255 characters.

## Exception Handling

The application uses centralized exception handling
to manage REST API errors.

- Expense not found
- Invalid expense amount
- Invalid request data

Appropriate HTTP status codes are returned:

| Status Code | Meaning |
|-------------|---------|
| 200 | OK |
| 201 | Created |
| 204 | No Content |
| 400 | Bad Request |
| 404 | Not Found |

## Prerequisites

- Java Development Kit 21
- Gradle
- MySQL Server
- Git
- MySQL Workbench (optional)
- Postman (optional)

## Installation and Setup

### 1. Clone the Repository

```bash
git clone https://github.com/Shubhi1234567890/expense-tracker
cd expense-tracker
```

### 2. Configure MySQL

Execute the SQL commands provided in:

database/schema.sql

This creates the required database and expenses table.

### 3. Configure Environment Variables

For Windows PowerShell:

```powershell
$env:DB_USERNAME = "your_mysql_username"
$env:DB_PASSWORD = "your_mysql_password"
```

Database credentials are not hardcoded in the source code.

### 4. Run the Application

```powershell
.\gradlew.bat bootRun
```

Alternatively, if Gradle is installed globally:

```powershell
gradle bootRun --console=plain --no-configuration-cache
```

### 5. Access the Application

Dashboard:

http://localhost:9091/dashboard

REST API:

http://localhost:9091/expenses

## Testing

The project uses JUnit and Mockito for automated
unit testing.

### Mapper Testing

ExpenseMapperTest.java

- Request DTO to Entity conversion
- Entity to Response DTO conversion
- Updating an existing entity

Total test cases: 3

### Service Testing

ExpenseServiceTest.java

- Adding expenses
- Retrieving expenses
- Updating expenses
- Deleting expenses
- Filtering by category
- Calculating total expenses
- Handling invalid amounts
- Handling nonexistent expenses
- Handling empty expense lists

Total test cases: 13

### Run Unit Tests

```powershell
gradle test --tests "com.example.expensetracker.mapper.ExpenseMapperTest" --tests "com.example.expensetracker.service.ExpenseServiceTest"
```

Total implemented unit tests: 16

The repository is mocked during service testing,
so these unit tests do not require MySQL connectivity.

### Test Report

Gradle generates the HTML test report at:

build/reports/tests/test/index.html

## Security and Configuration

- Database credentials are managed using environment
  variables.
- Prepared database operations are handled through JPA.
- Incoming expense data is validated.
- Sensitive and generated files are excluded using
  .gitignore.

This is a local learning application. Authentication
and authorization have not been implemented.

## Concepts Implemented

- Object-Oriented Programming
- Inversion of Control
- Constructor-based Dependency Injection
- Layered Architecture
- Spring MVC
- RESTful API Development
- Object Relational Mapping
- Spring Data JPA
- Hibernate
- Data Transfer Objects
- Entity Mapping
- Bean Validation
- Global Exception Handling
- Server-side Rendering
- Unit Testing
- Mocking
- Gradle Build Management
- Git Version Control

## Future Enhancements

- User authentication and authorization
- Monthly expense reports
- Budget management
- Expense visualization
- Date-based filtering
- Pagination
- Export expenses to CSV

## Author

Shubhi Katiyar