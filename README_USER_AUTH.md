# User Authentication Module

## Overview
This module implements the complete authentication flow for "User (Customer)" actors as defined in the functional requirements. It includes Registration, OTP Verification, Login, Forgot Password, and Reset Password functionalities.

## Architecture
- **Layered Architecture**: Controller -> Service -> Repository -> Entity
- **Security**: Spring Security 6 with Role-Based Access Control (RBAC)
- **Database**: MySQL (JPA/Hibernate)
- **Frontend**: Thymeleaf + Modern CSS (Glassmorphism)

## Features Implemented
1.  **Register**: Users sign up with Email, Phone, and Password. Account is created in `PENDING_OTP` state.
2.  **OTP Verification**: Users verify their email using a 6-digit OTP (simulated in server console). Account becomes `ACTIVE`.
3.  **Login**: Secure login using Email/Phone and Password.
4.  **Forgot Password**: OTP-based password reset flow.

## How to Run
1.  **Database**: Ensure your MySQL database is running and configured in `application.properties`.
2.  **Run Application**: Execute `mvn spring-boot:run` or run `ChefSystemApplication.java` in your IDE.
3.  **Access**:
    -   Register: [http://localhost:8080/auth/register](http://localhost:8080/auth/register)
    -   Login: [http://localhost:8080/auth/login](http://localhost:8080/auth/login)

## OTP Testing
Since SMS/Email integration is currently mocked:
-   When a user registers or requests a password reset, check the **Server Console / Terminal**.
-   You will see a log entry like:
    ```
    =================================================
       OTP FOR user@example.com: 123456
    =================================================
    ```
-   Use this code to verify the account.

## Project Structure Changes
-   `com.chefsystem.entity.Customer`: New Entity
-   `com.chefsystem.controller.CustomerAuthController`: Auth Endpoints
-   `com.chefsystem.security.SecurityConfig`: Updated with Customer Filter Chain
-   `src/main/resources/templates/auth/*`: UI Templates
-   `src/main/resources/static/css/customer-auth.css`: Styles
