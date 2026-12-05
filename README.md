
# 🚀 MotorCare AI
### AI-Based Predictive Maintenance System for Electric Motors

MotorCare AI is an AI-powered predictive maintenance application designed to monitor electric motor conditions, detect abnormal behavior, classify potential faults, and support preventive maintenance using machine learning.

The application uses Java, Spring Boot, React.js, and MySQL to provide motor monitoring, fault analysis, predictive insights, and maintenance management through an interactive dashboard.

**GitHub Repository:** https://github.com/gaurav-chopade/MotorCare-AI

---

## 📌 Project Overview

Traditional motor maintenance often depends on scheduled inspections or reactive maintenance after equipment failure.

MotorCare AI aims to identify abnormal motor behavior at an early stage by analyzing sensor data using machine learning techniques.

The system allows users to manage multiple motors, upload sensor data, analyze operating conditions, detect possible faults, and generate maintenance recommendations.

---

## ✨ Features

### 🔐 User Authentication
- User registration and login
- JWT-based authentication
- BCrypt password encryption
- Role-based access control

### ⚙️ Motor Management
- Add and manage electric motors
- Maintain motor information
- Monitor multiple motors
- View individual motor details

### 📊 Sensor Data Analysis
- CSV sensor data upload
- Data validation and preprocessing
- Feature extraction
- Vibration and temperature monitoring
- Motor condition analysis

### 🤖 Machine Learning
- Random Forest for fault classification
- Isolation Forest for anomaly detection
- Java-based machine learning implementation
- Signal processing and feature extraction

### 🔧 Predictive Maintenance
- Motor health score
- Warning and critical alerts
- Maintenance recommendations
- Maintenance work orders
- Prediction history

### 📡 Live Monitoring
- Live motor telemetry
- MQTT-based telemetry integration
- Real-time dashboard updates
- Persistent telemetry records

### 📈 Dashboard and Reports
- Interactive dashboard
- Motor analytics and charts
- Fleet monitoring
- PDF diagnostic reports
- CSV exports
- Notification center

---

## 🏗️ System Architecture

```text
                  USER
                    |
                    v
             React.js Frontend
                    |
                    | REST API / JSON
                    v
             Spring Boot Backend
                    |
          +---------+----------+
          |         |          |
          v         v          v
      Security  Controllers  Services
                              |
                              v
                       Java ML Engine
                              |
                  +-----------+-----------+
                  |                       |
                  v                       v
             Random Forest          Isolation Forest
                  |                       |
                  v                       v
           Fault Classification    Anomaly Detection
                  |                       |
                  +-----------+-----------+
                              |
                              v
                    Motor Condition Analysis
                              |
                              v
                         MySQL Database
                              |
                              v
                     React Dashboard
```

---

## 🛠️ Technologies Used

| Category | Technologies |
|---|---|
| Programming Language | Java 21 |
| Backend | Spring Boot 3.5.7 |
| Security | Spring Security, JWT, BCrypt |
| ORM | Spring Data JPA, Hibernate |
| Database | MySQL 8 |
| Database Migration | Flyway |
| Machine Learning | Weka, Java-based ML |
| Signal Processing | JMatIO, Java feature extraction |
| Frontend | React.js, JavaScript |
| Build Tool | Maven |
| Frontend Tool | Vite |
| Charts | Google Charts, Recharts |
| Communication | REST API, MQTT, SSE |
| Deployment | Docker, Docker Compose |

---

## 📂 Project Structure

```text
MotorCare-AI/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/motorcare/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   ├── service/
│   │   │   │   └── MotorcareBackendApplication.java
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       └── db/migration/
│   │   └── test/
│   └── pom.xml
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── assets/
│   │   └── App.jsx
│   ├── package.json
│   └── vite.config.js
│
├── sample-data/
├── docker-compose.yml
└── README.md
```

---

## ⚙️ Prerequisites

Install the following software:

- Java JDK 21
- Maven
- Node.js and npm
- MySQL 8.0+
- Git
- Docker Desktop (optional)

Verify installations:

```bash
java -version
mvn -version
node -version
npm -version
mysql --version
```

---

## 🚀 Installation and Setup

### 1. Clone the Repository

```bash
git clone https://github.com/gaurav-chopade/MotorCare-AI.git
```

Navigate into the project:

```bash
cd MotorCare-AI
```

### 2. Configure MySQL

Start your MySQL server and create the database:

```sql
CREATE DATABASE motorcare;
```

Create a database user:

```sql
CREATE USER 'motorcare'@'localhost'
IDENTIFIED BY 'YOUR_SECURE_PASSWORD';

GRANT ALL PRIVILEGES ON motorcare.*
TO 'motorcare'@'localhost';

FLUSH PRIVILEGES;
```

### 3. Configure Backend

Open:

```text
backend/src/main/resources/application.properties
```

Configure your database connection:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/motorcare
spring.datasource.username=motorcare
spring.datasource.password=${DB_PASSWORD}

spring.flyway.enabled=true
```

Set the database and application secrets in PowerShell. Use a unique JWT secret of at least 32 bytes and a strong administrator password:

```powershell
$env:DB_USERNAME="motorcare"
$env:DB_PASSWORD="YOUR_SECURE_PASSWORD"
$env:ADMIN_EMAIL="admin@motorcare.local"
$env:ADMIN_PASSWORD="YOUR_SECURE_ADMIN_PASSWORD"
$env:JWT_SECRET="YOUR_RANDOM_SECRET_AT_LEAST_32_BYTES_LONG"
```

Do not upload passwords or secret keys to GitHub.

### 4. Run Backend

Open PowerShell:

```powershell
cd backend
```

Run backend tests:

```powershell
mvn clean test
```

Start the Spring Boot application:

```powershell
mvn spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

### 5. Run Frontend

Open another terminal:

```powershell
cd MotorCare-AI/frontend
```

Install dependencies:

```powershell
npm install
```

Start the frontend:

```powershell
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

### 6. Access the Application

Open your browser:

```text
http://localhost:5173
```

Register an account and log in to access the dashboard.

---

## 🧠 Machine Learning Workflow

```text
       Motor Sensor Data
               |
               v
        Data Validation
               |
               v
         Preprocessing
               |
               v
       Feature Extraction
               |
               v
         Java ML Engine
               |
        +------+------+
        |             |
        v             v
   Random Forest  Isolation Forest
        |             |
        v             v
 Fault Classification Anomaly Detection
        |             |
        +------+------+
               |
               v
       Motor Condition Analysis
               |
               v
        Health Score and Alerts
               |
               v
       Maintenance Suggestions
```

### Random Forest

Random Forest is used to classify motor fault categories based on extracted sensor features and trained data.

### Isolation Forest

Isolation Forest identifies abnormal sensor patterns that differ from normal operating behavior.

### Remaining Useful Life (RUL)

RUL estimates the remaining operating time before maintenance or failure. Reliable RUL prediction requires suitable run-to-failure training data.

---

## 📊 Dataset

The project uses the Case Western Reserve University (CWRU) Bearing Data Center dataset for bearing fault analysis and classification.

**Dataset Link:** https://engineering.case.edu/bearingdatacenter

The dataset contains vibration measurements for different bearing conditions.

Note: Bearing fault classification data should not be treated as Remaining Useful Life training data.

---

## 🔗 API Endpoints

**Base URL:**

```text
http://localhost:8080
```

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/telemetry/stream` | Telemetry SSE stream |
| POST | `/api/telemetry/motors/{motorId}/model-signals` | Submit motor model signals |
| GET | `/api/reports/fleet-diagnostics.pdf` | Generate fleet diagnostic PDF |

For the complete API list, refer to the backend controller classes.

---

## 🗄️ Database

MySQL stores application information, including:

- User accounts
- Motor information
- Sensor telemetry
- Analysis history
- Motor alerts
- Maintenance work orders
- ML model versions
- Notifications
- Audit events

Flyway manages database schema migrations.

---

## 🐳 Docker Setup

If Docker Compose is configured in the project:

Start the configured services:

```bash
docker compose up --build
```

Stop the services:

```bash
docker compose down
```

---

## 🧪 Testing

### Backend Testing

```bash
cd backend
mvn clean test
```

### Frontend Testing

```bash
cd frontend
npm install
npm test
```

### Frontend Production Build

```bash
npm run build
```

---

## 🔐 Security

- JWT-based authentication
- BCrypt password hashing
- Role-based authorization
- Protected REST APIs
- User-specific data access
- Environment-based secret configuration

---

## 🎯 Project Objectives

1. Detect abnormal motor operating conditions.
2. Identify potential motor faults using machine learning.
3. Monitor multiple motors from a single dashboard.
4. Support preventive maintenance decisions.
5. Reduce unexpected equipment downtime.
6. Provide motor analytics and diagnostic reports.

---

## 🔮 Future Enhancements

- Improved ML models using larger industrial datasets
- Validated Remaining Useful Life prediction
- Integration with additional industrial sensors
- Cloud deployment
- Advanced fleet analytics
- Enhanced maintenance recommendations

---

## 👨‍💻 Developer

**Gaurav Chopade**

Java Full Stack Developer | CDAC PGCP-AC

**Technologies:** Java | Spring Boot | Spring Security | Hibernate | React.js | MySQL | Machine Learning

**GitHub:** https://github.com/gaurav-chopade

**Project Repository:** https://github.com/gaurav-chopade/MotorCare-AI

---

## 📄 License

This project is developed for educational and demonstration purposes. Review third-party library and dataset licenses before redistribution or commercial use.
