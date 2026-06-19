# 🚀 API Monitoring Dashboard

A fully reactive, full-stack API monitoring platform designed to automatically track the uptime, performance, and reliability of external web services. Built with a modern UI and a highly concurrent, non-blocking backend architecture.

![Dashboard Overview]![alt text](image.png)

## 🌟 Key Features

* **Real-time Monitoring**: Automatically pings registered APIs at user-defined intervals (as low as 1 minute).
* **Reactive Architecture**: The backend is built entirely on Spring WebFlux and R2DBC, ensuring non-blocking operations capable of monitoring thousands of APIs simultaneously without thread starvation.
* **Proactive Status Tracking**: Instantly detects and records timeouts, 4xx/5xx HTTP errors, and unexpected status codes.
* **Performance History**: Logs detailed response times and status codes for every check, allowing you to spot performance degradation over time.
* **OTP Email Verification**: Secure registration flow utilizing Spring Mail to send 6-digit verification codes to new users.

---

## 🛠️ Technology Stack

### Backend (Reactive Spring Boot)
* **Java 21** & **Spring Boot 3**
* **Spring WebFlux**: Fully reactive, non-blocking web framework.
* **Spring Data R2DBC**: Reactive relational database connectivity.
* **PostgreSQL**: Primary data store for users and metrics.
* **JobRunr**: Distributed background job scheduling.
* **JJWT**: Secure JSON Web Token authentication.
* **Spring Mail**: OTP verification and automated notifications.

### Frontend (Angular 18)
* **Angular 18 (Standalone Components)**: Modern Angular architecture with Signals.
* **Bootstrap 5**: Responsive grid and styling framework.
* **RxJS**: Reactive state management and API data fetching.

![API Details View]![alt text](image-1.png)

---

## 🚦 Getting Started (Local Development)

### Prerequisites
* JDK 21
* Node.js v18+
* PostgreSQL 14+ running locally on port 5432
* Maven

### 1. Database Setup
Ensure PostgreSQL is running and create a database named `api_monitor`.
```sql
CREATE DATABASE api_monitor;
```
*(Note: The application uses R2DBC and will automatically execute `schema.sql` to build the required tables upon startup).*

### 2. Backend Setup
Navigate to the backend directory and run the Spring Boot application:
```bash
cd API-Dashboard-Backend
mvn spring-boot:run
```
The backend will start on `http://localhost:8080`.

### 3. Frontend Setup
Navigate to the frontend directory, install dependencies, and start the Angular dev server:
```bash
cd API-Dashboard-Frontend
npm install
npm start
```
The frontend will start on `http://localhost:4200` (or another port if 4200 is busy). A proxy is configured to automatically route `/api/*` requests to the backend.


---

## 🔒 Security & OTP Setup
To enable the OTP verification system locally, you must configure a Gmail App Password:
1. Go to your Google Account Settings -> Security -> 2-Step Verification.
2. Create an **App Password**.
3. Open `API-Dashboard-Backend/src/main/resources/application.yml`.
4. Update the `spring.mail` block with your email and the 16-character App Password.

