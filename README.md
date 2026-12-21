# AttendEase — Attendance & Wage Payout Management System

A full-stack workforce management application for tracking worker attendance, managing contractors, processing punch records, calculating wages, and maintaining paysheet records.

## 1. Project Overview

AttendEase is designed to simplify daily attendance tracking and wage payout operations for organizations that manage workers through contractors.

The application provides an administrative dashboard to manage workers, contractors, attendance records, punch data, wage adjustments, and paysheets.

## 2. Features

### Authentication and Administration
- Admin login and registration.
- JWT-based authentication.
- Role-based access control for administrative APIs.
- BCrypt password hashing.

### Worker Management
- Register workers.
- Associate workers with contractors.
- Maintain worker information and skill levels.
- View and search registered workers.

### Contractor Management
- Register contractors.
- View contractor information.
- Associate workers with contractors.

### Attendance Management
- View worker attendance records.
- Calculate attendance from punch records.
- Retrieve attendance by worker.
- Track attendance statuses and payable working time.

### Punch Records
- Record worker IN and OUT punches.
- View punch history.
- Import punch records using CSV files.
- Track accepted and rejected CSV rows.
- Retrieve rejected-row details for an import batch.

### Wage Adjustments
- Create wage adjustments for contractors or individual workers.
- Retrieve contractor adjustments.
- View pending adjustments.
- Filter adjustments by status.
- Cancel adjustments with a cancellation reason.

### Paysheet and Payout Management
- Create contractor paysheets.
- View paysheets and individual paysheet items.
- Approve paysheets.
- Cancel draft paysheets.
- Mark paysheets as paid.
- Include applicable wage adjustments in paysheet calculations.

### Dashboard
- Workforce summary.
- Attendance overview.
- Paysheet status summary.
- Recent attendance records.

## 3. Technology Stack
_____________________________________________________
| Layer               |       Technology            |
|---------------------|-----------------------------|
| Frontend            | React 19                    |
| Build tool          | Vite                        |
| Backend             | Java 21                     |
| Framework           | Spring Boot 4.2.1           |
| Security            | Spring Security, JWT        |
| Password hashing    | BCrypt                      |
| Database            | PostgreSQL                  |
| ORM                 | Spring Data JPA / Hibernate |
| Database migrations | Flyway                      |
| Testing             | JUnit, Spring Boot Test     |
| API communication   | REST / JSON                 |
-----------------------------------------------------
## 4. Application Architecture

The application follows a frontend-backend architecture.

- React frontend: Administrative user interface.
- Spring Boot backend: REST APIs, business logic, authentication, and wage calculations.
- PostgreSQL: Persistent application data.
- Flyway: Version-controlled database schema migrations.

## 5. Project Structure

```text
attendence-system/
│
├── frontend/
│   ├── src/
│   │   ├── services/
│   │   ├── App.jsx
│   │   └── App.css
│   ├── package.json
│   └── vite.config.js
│
├── src/
│   ├── main/
│   │   ├── java/com/attendence/
│   │   │   ├── auth/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       └── db/migration/
│   │
│   └── test/
│       ├── java/com/attendence/
│       └── resources/
│
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 6. Database Configuration

Install PostgreSQL and create the application database:

```sql
CREATE DATABASE attendance_db;
```

The application uses environment variables for database credentials and sensitive configuration.

Configure these variables in PowerShell before starting the backend:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/attendance_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "YOUR_DATABASE_PASSWORD"
$env:JWT_SECRET = "YOUR_BASE64_ENCODED_SECRET"
$env:ADMIN_EMAIL = "admin@example.com"
$env:ADMIN_PASSWORD = "YOUR_ADMIN_PASSWORD"
```

Use a securely generated Base64-encoded JWT secret suitable for your environment. Never commit actual credentials or production secrets.

Flyway applies the database migrations automatically when the application starts.

Current migrations:

- V1: Initial database tables.
- V2: Application users.
- V3: Wage adjustment enhancements.
- V4: Cancelled paysheet status.

## 7. Running the Backend

Requirements:
- Java 21
- Maven (or the included Maven wrapper)
- PostgreSQL

From the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Alternatively, if Maven is installed:

```powershell
mvn spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

## 8. Running the Frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

The frontend currently communicates with the backend at:

```text
http://localhost:8080/api
```

## 9. API Endpoints

All application APIs use the `/api` base path.

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/login` | Admin login |
| POST | `/api/auth/register` | Register an admin |

### Workers

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/workers` | List workers |
| POST | `/api/workers` | Create worker |
| GET | `/api/workers/{id}` | Get worker |
| GET | `/api/workers/contractor/{contractorId}` | List contractor workers |

### Contractors

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/contractors` | List contractors |
| POST | `/api/contractors` | Create contractor |
| GET | `/api/contractors/{id}` | Get contractor |

### Attendance

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/attendance` | List attendance |
| GET | `/api/attendance/worker/{workerId}` | Worker attendance |
| POST | `/api/attendance/calculate` | Calculate attendance |

### Punch Records

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/punches` | List punch records |
| GET | `/api/punches/worker/{workerId}` | Worker punch records |
| POST | `/api/punches` | Create punch |
| POST | `/api/punches/import` | Import CSV punches |
| GET | `/api/punches/import/{batchId}/errors` | Retrieve rejected import rows |

### Adjustments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/adjustments` | Create adjustment |
| GET | `/api/adjustments/contractor/{contractorId}` | List contractor adjustments |
| GET | `/api/adjustments/contractor/{contractorId}/pending` | List pending adjustments |
| GET | `/api/adjustments/status/{status}` | Filter by status |
| POST | `/api/adjustments/{id}/cancel` | Cancel adjustment |

### Paysheets

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/paysheets/create` | Create paysheet |
| GET | `/api/paysheets` | List paysheets |
| GET | `/api/paysheets/{id}` | Get paysheet |
| GET | `/api/paysheets/{id}/items` | Get paysheet items |
| GET | `/api/paysheets/contractor/{contractorId}` | Contractor paysheets |
| GET | `/api/paysheets/status/{status}` | Filter paysheets |
| POST | `/api/paysheets/{id}/approve` | Approve paysheet |
| POST | `/api/paysheets/{id}/cancel` | Cancel paysheet |
| POST | `/api/paysheets/{id}/pay` | Mark paysheet as paid |

## 10. Running Tests

Run the backend test suite:

```powershell
mvn test
```

The project has been verified with:

- 47 backend tests.
- 0 failures.
- 0 errors.
- 0 skipped tests.
- Successful Maven build.

The frontend production build can be verified using:

```powershell
cd frontend
npm run build
```

The frontend production build has also been verified successfully.

## 11. Security

- JWT-based authentication.
- BCrypt password hashing.
- Admin role authorization for application API routes.
- Database credentials and JWT secrets supplied through environment variables.
- Local application configuration excluded from version control.

## 12. Current Scope and Future Enhancements

Potential future improvements include:

- Dedicated fund management and ledger.
- Deposit and withdrawal tracking.
- Emergency reserve management.
- Razorpay payment gateway integration.
- UPI, debit card, credit card, and net banking payment support.
- Advanced financial reports and reconciliation.
- Additional attendance correction workflows.
- Deployment and production monitoring.

These are planned enhancements and are not represented as completed functionality in the current implementation.

## 13. License

Add the appropriate license before distributing this project publicly.
