# Smart Event Approval Workflow System

A full-featured desktop application for managing college event proposals through a dynamic
multi-level approval workflow, built with **JavaFX**, **JDBC**, and **MySQL**.

---

## Quick Start

### Prerequisites

| Tool         | Version   | Download                                         |
|--------------|-----------|--------------------------------------------------|
| Java JDK     | 17+       | https://adoptium.net or https://bell-sw.com/     |
| Maven        | 3.8+      | https://maven.apache.org/download.cgi            |
| MySQL Server | 8.0+      | https://dev.mysql.com/downloads/mysql/           |

---

### Step 1 – Setup the Database

Open MySQL and run the schema file:

```sql
mysql -u root -p < src/main/resources/db/schema.sql
```

Or in MySQL Workbench, open and execute `src/main/resources/db/schema.sql`.

> ⚠️ **Update the password** in `src/main/java/com/eventflow/dao/DatabaseConnection.java`:
> ```java
> private static final String DB_PASSWORD = "your_mysql_password";
> ```

---

### Step 2 – Run the Application

**Option A: Double-click**
```
run.bat
```

**Option B: Command line**
```bash
cd "c:\Users\NANDINI\Desktop\Java Project"
mvn javafx:run
```

---

## Demo Login Credentials

All passwords are: `password123`

| Role                | Email                    |
|---------------------|--------------------------|
| Club Head           | alice@college.edu        |
| Student Council     | bob@college.edu          |
| Treasurer           | carol@college.edu        |
| Faculty Mentor      | david@college.edu        |
| Program Chair/Dean  | eva@college.edu          |
| Admin Office        | frank@college.edu        |
| Accounts            | grace@college.edu        |
| Rector              | henry@college.edu        |
| Security Officer    | iris@college.edu         |
| Deputy Registrar    | jack@college.edu         |
| Director            | karen@college.edu        |

---

## System Architecture

```
src/main/java/com/eventflow/
├── App.java                        ← JavaFX entry point + navigation
├── model/
│   ├── User.java
│   ├── Event.java
│   ├── Approval.java
│   ├── Notification.java
│   ├── WorkflowStep.java
│   ├── UserRole.java (enum)
│   ├── EventStatus.java (enum)
│   ├── EventType.java (enum)
│   └── ApprovalStatus.java (enum)
├── dao/
│   ├── DatabaseConnection.java     ← Singleton JDBC manager
│   ├── UserDAO.java
│   ├── EventDAO.java               ← Includes conflict detection query
│   ├── WorkflowStepDAO.java
│   ├── ApprovalDAO.java
│   └── NotificationDAO.java
├── service/
│   ├── AuthService.java            ← BCrypt login + session
│   ├── ConflictDetectionService.java
│   ├── WorkflowEngine.java         ← Core approval flow logic
│   └── NotificationService.java
└── controller/
    ├── LoginController.java
    ├── DashboardController.java    ← Calendar + stats
    ├── EventCreationController.java
    ├── ApprovalPanelController.java
    ├── EventDetailsController.java
    ├── MyEventsController.java
    ├── AllEventsController.java
    └── NotificationController.java

src/main/resources/
├── fxml/
│   ├── Login.fxml
│   ├── Dashboard.fxml
│   ├── EventCreation.fxml
│   ├── ApprovalPanel.fxml
│   ├── EventDetails.fxml
│   ├── MyEvents.fxml
│   ├── AllEvents.fxml
│   └── Notifications.fxml
├── css/
│   └── styles.css                  ← Dark-mode design system
└── db/
    └── schema.sql                  ← Full MySQL schema + sample data
```

---

## Workflow Logic

```
Event Submitted by Club Head
         │
         ▼
1. Student Council ─────────────────── always
2. Treasurer ────────────────────────  only if budget > 0
3. Faculty Mentor ───────────────────  always
4. Program Chair / Dean ─────────────  always
5. Admin Office ─────────────────────  always
6. Accounts ─────────────────────────  only if budget > 0
7. Rector ───────────────────────────  only if late-night (after 8PM) or hostel event
8. Security Officer ─────────────────  always
9. Deputy Registrar ─────────────────  always
10. Director ────────────────────────  always
         │
         ▼
      APPROVED ✓

At any step:
  REJECTED ────────────── Notifies Club Head, stops workflow
  CHANGES_REQUESTED ───── Sends back to Club Head to edit & resubmit
```

---

## Conflict Detection

Two events conflict if they share the **same venue** on the **same date** with **overlapping times**.

```sql
SELECT COUNT(*) FROM events
WHERE date = ?
  AND venue = ?
  AND id != ?                      -- exclude self when editing
  AND status NOT IN ('REJECTED', 'DRAFT')
  AND (start_time < ? AND end_time > ?);
  -- (new_end_time > existing.start_time) AND (new_start_time < existing.end_time)
```

---

## Features

- ✅ Secure login with BCrypt password hashing
- ✅ Role-based access control (11 roles)
- ✅ Monthly calendar dashboard with color-coded event chips
- ✅ Dynamic multi-level approval workflow (database-driven)
- ✅ Conditional step routing (Rector, Treasurer, Accounts)
- ✅ Strict venue/time conflict prevention
- ✅ Step-by-step workflow progress tracker (✔ ⏳ 🔒)
- ✅ In-app notification system
- ✅ Edit & resubmit for changes-requested events
- ✅ Event search and filtering
- ✅ PDF calendar export (iText)
- ✅ Dark-mode premium UI design
