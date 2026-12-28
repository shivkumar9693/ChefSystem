# ChefSystem

A hospitality booking platform built with Java and Spring Boot. This README focuses on the **admin module**: managing users, chefs, bookings, payments and content.

**Live:** https://chefservice.in

<!-- Add 2–3 screenshots here: dashboard, booking management, analytics -->

## Features

- **Users and chefs:** user CRUD, suspension, verification, chef applications and approval
- **Bookings:** status tracking and cancellations
- **Payments:** Razorpay integration, escrow, refunds, payouts, commission tracking
- **Moderation:** review hiding, flagging and deletion, dispute resolution with audit trail
- **Content:** cuisines, FAQs, banners, policies
- **Analytics:** revenue, booking trends, cuisine demand, Excel export
- **Notifications:** email and in-app (SMS is a placeholder that logs to the console)

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Data JPA, Spring Security |
| Database | MySQL 8.0 |
| Frontend | Thymeleaf, CSS, Chart.js |
| Integrations | Razorpay, SMTP email |

## Architecture

```mermaid
flowchart LR
    B[Browser] --> S[Spring Security]
    S --> C[Controllers]
    C --> V[Services]
    V --> R[Repositories]
    R --> D[(MySQL)]
    V --> P[Razorpay]
    V --> E[SMTP]
```

## Security

- Role-based access with admin-only routes
- BCrypt password hashing
- CSRF protection and session management

## Getting Started

**You need:** Java 17+, Maven 3.6+, MySQL 8.0+

### 1. Create the database

```sql
CREATE DATABASE chef_system_db;
```

### 2. Configure

In `src/main/resources/application.properties`, read secrets from environment variables:

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update

spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

razorpay.key.id=${RAZORPAY_KEY_ID}
razorpay.key.secret=${RAZORPAY_KEY_SECRET}
```

`ddl-auto=update` is for local development only.

### 3. Run

```bash
mvn spring-boot:run
```

Open http://localhost:8080/login

### 4. Create an admin user

No default account is provided. Generate a BCrypt hash for your own password (it will prompt you):

```bash
htpasswd -nBC 10 admin
```

Copy the part after `admin:` into this query:

```sql
INSERT INTO users (email, full_name, password, role, enabled, created_at, updated_at)
VALUES ('<your-email>', 'Super Admin', '<your-bcrypt-hash>', 'ADMIN', true, NOW(), NOW());
```

## Project Structure

```
src/main/java/com/chefsystem/
├── admin/       # controllers, services, repositories, entities, DTOs
├── security/    # security configuration
└── service/     # shared services (Razorpay, etc.)
```

## Known Limitations

- Chef registration OTP is printed to the console for local development. Do not deploy with this enabled.
- SMS delivery is not implemented.
- Map features are planned.

## License

Proprietary.
