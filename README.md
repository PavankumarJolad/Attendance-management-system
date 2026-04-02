# Attendance Final — IP Validation + Device Binding

## What this project does

| Feature | Detail |
|---|---|
| **Portal login** | empId or email + password only. No IP, no device check at login. |
| **Mark attendance** | Checks real public IP (OFFICE only) + device fingerprint. |
| **IP validation** | DB-driven. Only real public IPs in `office_ip_config` table are allowed. System/router IPs (192.168.x.x, 10.x.x.x etc.) are **always rejected** even if added. |
| **Device binding** | Browser fingerprint bound to employee on first attendance mark. One device per employee. One employee per device. |
| **Device reset** | Employee requests → admin approves → old device cleared → new device auto-binds on next mark. |
| **Roles** | ADMIN (full access) and EMPLOYEE (own data only). |

---

## Pre-configured office IPs

These are seeded automatically on first startup:

| Label | IP |
|---|---|
| Main Office WiFi | `183.82.108.74` |
| Branch Office WiFi | `183.82.98.77` |

Admin can add / remove / disable IPs from the **Office IPs** tab.

---

## Setup

### Requirements
- Java 17+
- Maven 3.8+
- Node.js 18+
- PostgreSQL 14+

### 1. Create database

```bash
psql -U postgres -c "CREATE DATABASE attendance_db;"
```

### 2. Configure database credentials

Edit `backend/src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/attendance_db
spring.datasource.username=postgres
spring.datasource.password=YOUR_PASSWORD
```

### 3. Start backend

```bash
cd backend
mvn spring-boot:run
```

Backend starts on **http://localhost:8080**

On first startup, `DataInitializer` automatically:
- Creates all tables (via JPA ddl-auto=update)
- Seeds 1 admin + 5 employees
- Seeds your two office IPs

### 4. Start frontend

```bash
cd frontend
npm install
npm start
```

Frontend starts on **http://localhost:3000**

---

## Default login credentials

| Role | Employee ID | Password |
|---|---|---|
| Admin | `ADMIN001` | `admin123` |
| Employee | `EMP001` | `pass123` |
| Employee | `EMP002` | `pass123` |
| Employee | `EMP003` | `pass123` |

Login also accepts **email** format: `admin@company.com` / `admin123`

---

## How the attendance mark flow works

```
Employee clicks "Mark Login"
        │
        ├─ Frontend fetches real public IP via ipify.org
        ├─ Frontend generates device fingerprint (browser/OS hash)
        ├─ Sends both to backend via POST /api/attendance/mark-login
        │
Backend checks:
        │
        ├─ [OFFICE only] Is public IP in office_ip_config table?
        │       └─ NO  → 403: "Not on approved office network"
        │       └─ YES → continue
        │
        ├─ Is device fingerprint bound to this employee?
        │       ├─ NEW_DEVICE     → register device, mark attendance ✅
        │       ├─ MATCH          → mark attendance ✅
        │       ├─ MISMATCH       → 403: "Device not recognized. Request reset."
        │       ├─ RESET_PENDING  → 403: "Reset pending admin approval."
        │       └─ CLAIMED_BY_OTHER → 403: "Device belongs to another employee."
        │
        └─ Mark attendance record in DB ✅
```

---

## API Endpoints

### Auth
| Method | URL | Body |
|---|---|---|
| POST | `/api/auth/login` | `{ identifier, password }` |

### Attendance
| Method | URL | Notes |
|---|---|---|
| POST | `/api/attendance/mark-login` | Requires `X-Real-Public-IP` header |
| POST | `/api/attendance/mark-logout` | `{ empId }` |
| GET | `/api/attendance/today-status?empId=EMP001` | |
| GET | `/api/attendance/my-history?empId=EMP001` | |
| GET | `/api/attendance/today-all` | Admin |
| GET | `/api/attendance/dashboard-stats` | Admin |
| GET | `/api/attendance/report?start=&end=` | Admin |

### Employees (Admin)
| Method | URL | |
|---|---|---|
| GET | `/api/employees` | |
| POST | `/api/employees` | `{ empId, name, email, password, department }` |
| PUT | `/api/employees/{id}/deactivate` | |
| PUT | `/api/employees/{id}/activate` | |

### IP Config (Admin)
| Method | URL | |
|---|---|---|
| GET | `/api/ip-config` | |
| POST | `/api/ip-config` | `{ label, ipAddress }` |
| DELETE | `/api/ip-config/{id}` | |
| PATCH | `/api/ip-config/{id}/toggle` | Enable/disable |

### Device
| Method | URL | |
|---|---|---|
| POST | `/api/device/request-reset` | Employee: `{ empId, reason }` |
| GET | `/api/device/info?empId=EMP001` | |
| GET | `/api/device/pending-resets` | Admin |
| POST | `/api/device/approve-reset` | Admin: `{ empId }` |
| POST | `/api/device/admin-reset` | Admin force: `{ empId }` |

---

## Project structure

```
attendance-final/
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/attendance/
│       ├── AttendanceApplication.java
│       ├── model/
│       │   ├── Employee.java
│       │   ├── OfficeIpConfig.java       ← DB-managed IP allowlist
│       │   ├── EmployeeDevice.java       ← Device binding records
│       │   └── Attendance.java
│       ├── repository/  (5 JPA repos)
│       ├── service/
│       │   ├── AuthService.java          ← Credentials-only login
│       │   ├── IpValidationService.java  ← Real public IP check (no system IPs)
│       │   ├── DeviceService.java        ← Fingerprint binding + reset flow
│       │   ├── AttendanceService.java
│       │   └── EmployeeService.java
│       ├── controller/
│       │   ├── AuthController.java
│       │   ├── AttendanceController.java ← IP + device gate at mark-login
│       │   ├── EmployeeController.java
│       │   ├── IpConfigController.java
│       │   └── DeviceController.java
│       └── config/
│           ├── SecurityConfig.java
│           ├── WebConfig.java            ← CORS
│           └── DataInitializer.java      ← Seeds employees + office IPs
├── frontend/
│   ├── package.json
│   └── src/
│       ├── App.jsx
│       ├── services/api.js               ← ipify fetch + fingerprint generation
│       ├── components/Navbar.jsx
│       ├── pages/
│       │   ├── LoginPage.jsx
│       │   ├── EmployeeDashboard.jsx     ← Mark tab + History + Device Reset
│       │   └── AdminDashboard.jsx        ← All admin tabs
│       └── styles/global.css
└── database-setup.sql
```
