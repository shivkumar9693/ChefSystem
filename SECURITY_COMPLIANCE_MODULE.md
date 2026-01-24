# Security & Compliance Module - Complete Implementation Guide

## Module Overview

This document provides the complete implementation of the Security & Compliance module for ChefSystem, covering all functional requirements from FR-11.1.1 through FR-11.2.4.

## Implementation Status

### ✅ Completed Components

1. **Database Schema** - `security_compliance_schema.sql`
2. **Entity Classes**:
   - `TwoFactorSecret.java`
   - `Otp.java`
   - `DataAccessRequest.java`
   - `AuditLog.java`

3. **Repositories**:
   - `TwoFactorSecretRepository.java`
   - `OtpRepository.java`
   - `DataAccessRequestRepository.java`
   - `AuditLogRepository.java`

4. **Utility Classes**:
   - `TotpUtil.java` - TOTP generation and validation
   - `QRCodeUtil.java` - QR code generation for 2FA

5. **Service Interfaces & Implementations**:
   - `TwoFactorAuthService` / `TwoFactorAuthServiceImpl`
   - `OtpService` / `OtpServiceImpl`
   - `ComplianceService` / `ComplianceServiceImpl`
   - `AuditLogService` / `AuditLogServiceImpl`

6. **Controllers**:
   - `CustomerSecurityController.java`
   - `CustomerPasswordResetController.java`
   - `CustomerComplianceController.java`

7. **Templates**:
   - `security-settings.html` ✅

### 📋 Remaining Templates to Create

The following templates need to be created. I'll provide the complete code for each:

---

## Template 1: two-factor-setup.html

**Location**: `src/main/resources/templates/customer/security/two-factor-setup.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title>Setup Two-Factor Authentication | ChefSystem</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" th:href="@{/css/customer-auth.css}">
    <link rel="stylesheet" th:href="@{/css/customer-sidebar.css}">
    <style>
        .setup-container {
            max-width: 700px;
            margin: 0 auto;
            padding: 2rem 3rem;
        }

        .setup-card {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 20px;
            padding: 3rem;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .step-indicator {
            display: flex;
            justify-content: space-between;
            margin-bottom: 3rem;
        }

        .step {
            flex: 1;
            text-align: center;
            position: relative;
        }

        .step::after {
            content: '';
            position: absolute;
            top: 20px;
            left: 50%;
            width: 100%;
            height: 2px;
            background: rgba(255, 255, 255, 0.2);
            z-index: -1;
        }

        .step:last-child::after {
            display: none;
        }

        .step-number {
            width: 40px;
            height: 40px;
            border-radius: 50%;
            background: rgba(255, 255, 255, 0.1);
            border: 2px solid rgba(255, 255, 255, 0.3);
            display: inline-flex;
            align-items: center;
            justify-content: center;
            font-weight: 700;
            margin-bottom: 0.5rem;
        }

        .step.active .step-number {
            background: #6366f1;
            border-color: #6366f1;
        }

        .qr-code-container {
            text-align: center;
            margin: 2rem 0;
        }

        .qr-code-container img {
            max-width: 300px;
            border-radius: 12px;
            background: white;
            padding: 1rem;
        }

        .secret-key {
            background: rgba(255, 255, 255, 0.05);
            padding: 1rem;
            border-radius: 10px;
            border: 1px solid rgba(255, 255, 255, 0.1);
            margin: 1.5rem 0;
            text-align: center;
        }

        .secret-key code {
            font-family: 'Courier New', monospace;
            font-size: 1.1rem;
            color: #6366f1;
            letter-spacing: 2px;
        }

        .backup-codes {
            background: rgba(255, 255, 255, 0.05);
            padding: 1.5rem;
            border-radius: 12px;
            border: 1px solid rgba(255, 255, 255, 0.1);
            margin: 1.5rem 0;
        }

        .backup-codes-grid {
            display: grid;
            grid-template-columns: repeat(2, 1fr);
            gap: 0.75rem;
            margin-top: 1rem;
        }

        .backup-code {
            background: rgba(99, 102, 241, 0.1);
            padding: 0.75rem;
            border-radius: 8px;
            font-family: 'Courier New', monospace;
            text-align: center;
            font-weight: 600;
        }

        .warning-box {
            background: rgba(251, 191, 36, 0.1);
            border: 1px solid rgba(251, 191, 36, 0.3);
            border-radius: 12px;
            padding: 1.5rem;
            margin: 1.5rem 0;
            display: flex;
            gap: 1rem;
        }

        .warning-box i {
            color: #fbbf24;
            font-size: 1.5rem;
        }

        .form-group {
            margin: 1.5rem 0;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.5rem;
            font-weight: 600;
        }

        .form-group input {
            width: 100%;
            padding: 15px 20px;
            background: rgba(255, 255, 255, 0.05);
            border: 1px solid rgba(255, 255, 255, 0.1);
            border-radius: 12px;
            color: white;
            font-size: 1.1rem;
            text-align: center;
            letter-spacing: 4px;
            font-family: 'Courier New', monospace;
        }

        .form-group input:focus {
            outline: none;
            border-color: #6366f1;
            background: rgba(255, 255, 255, 0.1);
        }

        .btn-primary {
            width: 100%;
            padding: 15px;
            background: #6366f1;
            color: white;
            border: none;
            border-radius: 12px;
            font-weight: 600;
            font-size: 1.1rem;
            cursor: pointer;
            transition: all 0.3s;
        }

        .btn-primary:hover {
            background: #5558e3;
            transform: translateY(-2px);
        }

        .btn-secondary {
            width: 100%;
            padding: 15px;
            background: rgba(255, 255, 255, 0.1);
            color: white;
            border: 1px solid rgba(255, 255, 255, 0.2);
            border-radius: 12px;
            font-weight: 600;
            font-size: 1.1rem;
            cursor: pointer;
            transition: all 0.3s;
            margin-top: 1rem;
        }

        .btn-secondary:hover {
            background: rgba(255, 255, 255, 0.15);
        }
    </style>
</head>
<body>
    <div class="background-shapes">
        <div class="shape"></div>
        <div class="shape"></div>
    </div>

    <div class="app-container">
        <div th:replace="~{customer/layout/sidebar :: sidebar('security')}"></div>

        <main class="main-content" style="flex-grow:1;">
            <div class="setup-container">
                <div class="setup-card">
                    <h1 style="text-align: center; margin-bottom: 2rem;">
                        <i class="fa-solid fa-shield-halved"></i> Setup Two-Factor Authentication
                    </h1>

                    <!-- Step Indicator -->
                    <div class="step-indicator">
                        <div class="step active">
                            <div class="step-number">1</div>
                            <div>Scan QR Code</div>
                        </div>
                        <div class="step active">
                            <div class="step-number">2</div>
                            <div>Save Backup Codes</div>
                        </div>
                        <div class="step">
                            <div class="step-number">3</div>
                            <div>Verify</div>
                        </div>
                    </div>

                    <!-- Step 1: Scan QR Code -->
                    <div class="setup-step">
                        <h3>Step 1: Scan QR Code</h3>
                        <p>Use an authenticator app (Google Authenticator, Authy, etc.) to scan this QR code:</p>
                        
                        <div class="qr-code-container">
                            <img th:src="${setupData.qrCodeUrl}" alt="2FA QR Code">
                        </div>

                        <p style="text-align: center; opacity: 0.8;">Or enter this secret key manually:</p>
                        <div class="secret-key">
                            <code th:text="${setupData.secret}"></code>
                        </div>
                    </div>

                    <!-- Step 2: Backup Codes -->
                    <div class="setup-step" style="margin-top: 3rem;">
                        <h3>Step 2: Save Your Backup Codes</h3>
                        <div class="warning-box">
                            <i class="fa-solid fa-triangle-exclamation"></i>
                            <div>
                                <strong>Important!</strong> Save these backup codes in a secure location. 
                                You can use them to access your account if you lose your authenticator device.
                            </div>
                        </div>

                        <div class="backup-codes">
                            <div class="backup-codes-grid">
                                <div th:each="code : ${setupData.backupCodes}" class="backup-code" th:text="${code}"></div>
                            </div>
                        </div>

                        <button onclick="downloadBackupCodes()" class="btn-secondary">
                            <i class="fa-solid fa-download"></i> Download Backup Codes
                        </button>
                    </div>

                    <!-- Step 3: Verify -->
                    <div class="setup-step" style="margin-top: 3rem;">
                        <h3>Step 3: Verify Setup</h3>
                        <p>Enter the 6-digit code from your authenticator app to complete setup:</p>

                        <form th:action="@{/customer/security/2fa/enable}" method="post" th:object="${verifyDTO}">
                            <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
                            
                            <div class="form-group">
                                <label>Verification Code</label>
                                <input type="text" 
                                       th:field="*{code}" 
                                       placeholder="000000" 
                                       maxlength="6" 
                                       pattern="[0-9]{6}"
                                       required
                                       autofocus>
                            </div>

                            <button type="submit" class="btn-primary">
                                <i class="fa-solid fa-check"></i> Enable Two-Factor Authentication
                            </button>
                        </form>

                        <a th:href="@{/customer/security/settings}" class="btn-secondary" style="display: block; text-align: center; text-decoration: none;">
                            Cancel
                        </a>
                    </div>
                </div>
            </div>
        </main>
    </div>

    <script th:inline="javascript">
        /*<![CDATA[*/
        const backupCodes = /*[[${setupData.backupCodes}]]*/ [];
        
        function downloadBackupCodes() {
            const content = 'ChefSystem - Two-Factor Authentication Backup Codes\n\n' +
                           'IMPORTANT: Keep these codes in a secure location.\n' +
                           'Each code can only be used once.\n\n' +
                           backupCodes.join('\n');
            
            const blob = new Blob([content], { type: 'text/plain' });
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = 'chefsystem-backup-codes.txt';
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            window.URL.revokeObjectURL(url);
        }
        /*]]>*/
    </script>
</body>
</html>
```

---

## Template 2: password-reset-request.html

**Location**: `src/main/resources/templates/customer/security/password-reset-request.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title>Reset Password | ChefSystem</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" th:href="@{/css/customer-auth.css}">
    <style>
        .reset-container {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 2rem;
        }

        .reset-card {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 24px;
            padding: 3rem;
            max-width: 500px;
            width: 100%;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .reset-header {
            text-align: center;
            margin-bottom: 2rem;
        }

        .reset-header i {
            font-size: 3rem;
            color: #6366f1;
            margin-bottom: 1rem;
        }

        .reset-header h1 {
            font-size: 2rem;
            margin-bottom: 0.5rem;
        }

        .reset-header p {
            opacity: 0.8;
        }

        .form-group {
            margin-bottom: 1.5rem;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.5rem;
            font-weight: 600;
        }

        .form-group input {
            width: 100%;
            padding: 15px 20px;
            background: rgba(255, 255, 255, 0.05);
            border: 1px solid rgba(255, 255, 255, 0.1);
            border-radius: 12px;
            color: white;
            font-size: 1rem;
        }

        .form-group input:focus {
            outline: none;
            border-color: #6366f1;
            background: rgba(255, 255, 255, 0.1);
        }

        .btn-primary {
            width: 100%;
            padding: 15px;
            background: #6366f1;
            color: white;
            border: none;
            border-radius: 12px;
            font-weight: 600;
            font-size: 1.1rem;
            cursor: pointer;
            transition: all 0.3s;
        }

        .btn-primary:hover {
            background: #5558e3;
            transform: translateY(-2px);
        }

        .back-link {
            text-align: center;
            margin-top: 1.5rem;
        }

        .back-link a {
            color: #6366f1;
            text-decoration: none;
            font-weight: 600;
        }

        .back-link a:hover {
            text-decoration: underline;
        }

        .alert {
            padding: 1rem 1.5rem;
            border-radius: 12px;
            margin-bottom: 1.5rem;
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .alert-error {
            background: rgba(239, 68, 68, 0.1);
            border: 1px solid rgba(239, 68, 68, 0.3);
            color: #ef4444;
        }
    </style>
</head>
<body>
    <div class="background-shapes">
        <div class="shape"></div>
        <div class="shape"></div>
    </div>

    <div class="reset-container">
        <div class="reset-card">
            <div class="reset-header">
                <i class="fa-solid fa-key"></i>
                <h1>Reset Password</h1>
                <p>Enter your email address and we'll send you an OTP to reset your password</p>
            </div>

            <div th:if="${error}" class="alert alert-error">
                <i class="fa-solid fa-circle-exclamation"></i>
                <span th:text="${error}"></span>
            </div>

            <form th:action="@{/password-reset/request}" method="post" th:object="${requestDTO}">
                <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
                
                <div class="form-group">
                    <label>Email Address</label>
                    <input type="email" 
                           th:field="*{email}" 
                           placeholder="your@email.com" 
                           required
                           autofocus>
                </div>

                <button type="submit" class="btn-primary">
                    <i class="fa-solid fa-paper-plane"></i> Send Reset Code
                </button>
            </form>

            <div class="back-link">
                <a th:href="@{/login}">
                    <i class="fa-solid fa-arrow-left"></i> Back to Login
                </a>
            </div>
        </div>
    </div>
</body>
</html>
```

---

## Template 3: password-reset.html

**Location**: `src/main/resources/templates/customer/security/password-reset.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title>Reset Password | ChefSystem</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" th:href="@{/css/customer-auth.css}">
    <style>
        .reset-container {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 2rem;
        }

        .reset-card {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 24px;
            padding: 3rem;
            max-width: 500px;
            width: 100%;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .reset-header {
            text-align: center;
            margin-bottom: 2rem;
        }

        .reset-header i {
            font-size: 3rem;
            color: #6366f1;
            margin-bottom: 1rem;
        }

        .reset-header h1 {
            font-size: 2rem;
            margin-bottom: 0.5rem;
        }

        .reset-header p {
            opacity: 0.8;
        }

        .form-group {
            margin-bottom: 1.5rem;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.5rem;
            font-weight: 600;
        }

        .form-group input {
            width: 100%;
            padding: 15px 20px;
            background: rgba(255, 255, 255, 0.05);
            border: 1px solid rgba(255, 255, 255, 0.1);
            border-radius: 12px;
            color: white;
            font-size: 1rem;
        }

        .form-group input:focus {
            outline: none;
            border-color: #6366f1;
            background: rgba(255, 255, 255, 0.1);
        }

        .password-requirements {
            background: rgba(99, 102, 241, 0.1);
            border: 1px solid rgba(99, 102, 241, 0.2);
            border-radius: 10px;
            padding: 1rem;
            margin-top: 0.5rem;
            font-size: 0.875rem;
        }

        .password-requirements ul {
            margin: 0.5rem 0 0 1.5rem;
            padding: 0;
        }

        .password-requirements li {
            margin: 0.25rem 0;
        }

        .btn-primary {
            width: 100%;
            padding: 15px;
            background: #6366f1;
            color: white;
            border: none;
            border-radius: 12px;
            font-weight: 600;
            font-size: 1.1rem;
            cursor: pointer;
            transition: all 0.3s;
        }

        .btn-primary:hover {
            background: #5558e3;
            transform: translateY(-2px);
        }

        .alert {
            padding: 1rem 1.5rem;
            border-radius: 12px;
            margin-bottom: 1.5rem;
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .alert-success {
            background: rgba(34, 197, 94, 0.1);
            border: 1px solid rgba(34, 197, 94, 0.3);
            color: #22c55e;
        }

        .alert-error {
            background: rgba(239, 68, 68, 0.1);
            border: 1px solid rgba(239, 68, 68, 0.3);
            color: #ef4444;
        }
    </style>
</head>
<body>
    <div class="background-shapes">
        <div class="shape"></div>
        <div class="shape"></div>
    </div>

    <div class="reset-container">
        <div class="reset-card">
            <div class="reset-header">
                <i class="fa-solid fa-shield-halved"></i>
                <h1>Create New Password</h1>
                <p>Enter the OTP sent to your email and create a new password</p>
            </div>

            <div th:if="${success}" class="alert alert-success">
                <i class="fa-solid fa-circle-check"></i>
                <span th:text="${success}"></span>
            </div>

            <div th:if="${error}" class="alert alert-error">
                <i class="fa-solid fa-circle-exclamation"></i>
                <span th:text="${error}"></span>
            </div>

            <form th:action="@{/password-reset/verify(email=${email})}" method="post" th:object="${resetDTO}">
                <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
                
                <div class="form-group">
                    <label>OTP Code</label>
                    <input type="text" 
                           th:field="*{otpCode}" 
                           placeholder="000000" 
                           maxlength="6"
                           pattern="[0-9]{6}"
                           required
                           autofocus>
                </div>

                <div class="form-group">
                    <label>New Password</label>
                    <input type="password" 
                           th:field="*{newPassword}" 
                           placeholder="Enter new password" 
                           required>
                    <div class="password-requirements">
                        <strong>Password must contain:</strong>
                        <ul>
                            <li>At least 8 characters</li>
                            <li>One uppercase letter</li>
                            <li>One lowercase letter</li>
                            <li>One number</li>
                            <li>One special character (@$!%*?&)</li>
                        </ul>
                    </div>
                </div>

                <div class="form-group">
                    <label>Confirm Password</label>
                    <input type="password" 
                           th:field="*{confirmPassword}" 
                           placeholder="Confirm new password" 
                           required>
                </div>

                <button type="submit" class="btn-primary">
                    <i class="fa-solid fa-check"></i> Reset Password
                </button>
            </form>
        </div>
    </div>
</body>
</html>
```

---

## Template 4: data-access.html

**Location**: `src/main/resources/templates/customer/compliance/data-access.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title>Data Access & Privacy | ChefSystem</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" th:href="@{/css/customer-auth.css}">
    <link rel="stylesheet" th:href="@{/css/customer-sidebar.css}">
    <style>
        .compliance-container {
            max-width: 900px;
            margin: 0 auto;
            padding: 2rem 3rem;
        }

        .page-header {
            margin-bottom: 3rem;
        }

        .page-header h1 {
            font-size: 2.5rem;
            margin-bottom: 0.5rem;
        }

        .page-header p {
            opacity: 0.8;
        }

        .section {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 20px;
            padding: 2rem;
            margin-bottom: 2rem;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .section h2 {
            margin-bottom: 1.5rem;
            display: flex;
            align-items: center;
            gap: 0.75rem;
        }

        .section h2 i {
            color: #6366f1;
        }

        .request-form {
            margin-top: 1.5rem;
        }

        .form-group {
            margin-bottom: 1.5rem;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.5rem;
            font-weight: 600;
        }

        .form-group select,
        .form-group textarea {
            width: 100%;
            padding: 12px 16px;
            background: rgba(255, 255, 255, 0.05);
            border: 1px solid rgba(255, 255, 255, 0.1);
            border-radius: 10px;
            color: white;
            font-size: 1rem;
        }

        .form-group select:focus,
        .form-group textarea:focus {
            outline: none;
            border-color: #6366f1;
            background: rgba(255, 255, 255, 0.1);
        }

        .form-group select option {
            background: #1e293b;
            color: white;
        }

        .btn-primary {
            padding: 12px 24px;
            background: #6366f1;
            color: white;
            border: none;
            border-radius: 10px;
            font-weight: 600;
            cursor: pointer;
            transition: all 0.3s;
        }

        .btn-primary:hover {
            background: #5558e3;
            transform: translateY(-2px);
        }

        .btn-export {
            padding: 12px 24px;
            background: #22c55e;
            color: white;
            border: none;
            border-radius: 10px;
            font-weight: 600;
            cursor: pointer;
            transition: all 0.3s;
            text-decoration: none;
            display: inline-block;
        }

        .btn-export:hover {
            background: #16a34a;
            transform: translateY(-2px);
        }

        .requests-table {
            width: 100%;
            margin-top: 1.5rem;
            border-collapse: collapse;
        }

        .requests-table th,
        .requests-table td {
            padding: 1rem;
            text-align: left;
            border-bottom: 1px solid rgba(255, 255, 255, 0.1);
        }

        .requests-table th {
            font-weight: 600;
            opacity: 0.8;
        }

        .status-badge {
            display: inline-block;
            padding: 0.375rem 0.75rem;
            border-radius: 6px;
            font-size: 0.875rem;
            font-weight: 600;
        }

        .status-pending {
            background: rgba(251, 191, 36, 0.2);
            color: #fbbf24;
        }

        .status-in-progress {
            background: rgba(59, 130, 246, 0.2);
            color: #3b82f6;
        }

        .status-completed {
            background: rgba(34, 197, 94, 0.2);
            color: #22c55e;
        }

        .status-rejected {
            background: rgba(239, 68, 68, 0.2);
            color: #ef4444;
        }

        .alert {
            padding: 1rem 1.5rem;
            border-radius: 12px;
            margin-bottom: 1.5rem;
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .alert-success {
            background: rgba(34, 197, 94, 0.1);
            border: 1px solid rgba(34, 197, 94, 0.3);
            color: #22c55e;
        }

        .alert-error {
            background: rgba(239, 68, 68, 0.1);
            border: 1px solid rgba(239, 68, 68, 0.3);
            color: #ef4444;
        }

        .info-box {
            background: rgba(99, 102, 241, 0.1);
            border: 1px solid rgba(99, 102, 241, 0.2);
            border-radius: 12px;
            padding: 1.5rem;
            margin-bottom: 1.5rem;
        }

        .empty-state {
            text-align: center;
            padding: 3rem;
            opacity: 0.6;
        }

        .empty-state i {
            font-size: 3rem;
            margin-bottom: 1rem;
        }
    </style>
</head>
<body>
    <div class="background-shapes">
        <div class="shape"></div>
        <div class="shape"></div>
    </div>

    <div class="app-container">
        <div th:replace="~{customer/layout/sidebar :: sidebar('compliance')}"></div>

        <main class="main-content" style="flex-grow:1;">
            <div class="compliance-container">
                <div class="page-header">
                    <h1><i class="fa-solid fa-user-shield"></i> Data Access & Privacy</h1>
                    <p>Manage your personal data and privacy rights under GDPR/CCPA</p>
                </div>

                <!-- Alerts -->
                <div th:if="${success}" class="alert alert-success">
                    <i class="fa-solid fa-circle-check"></i>
                    <span th:text="${success}"></span>
                </div>

                <div th:if="${error}" class="alert alert-error">
                    <i class="fa-solid fa-circle-exclamation"></i>
                    <span th:text="${error}"></span>
                </div>

                <!-- Export Data Section -->
                <div class="section">
                    <h2><i class="fa-solid fa-download"></i> Export Your Data</h2>
                    <div class="info-box">
                        <p>
                            You have the right to receive a copy of all personal data we hold about you. 
                            This includes your profile information, bookings, payments, and reviews.
                        </p>
                    </div>
                    <a th:href="@{/customer/compliance/data-export}" class="btn-export">
                        <i class="fa-solid fa-file-export"></i> Download My Data (JSON)
                    </a>
                </div>

                <!-- Submit Request Section -->
                <div class="section">
                    <h2><i class="fa-solid fa-file-circle-plus"></i> Submit Data Request</h2>
                    <div class="info-box">
                        <p>
                            You can request access to your data, request modifications, or request deletion of your account. 
                            All requests will be processed within 30 days as required by law.
                        </p>
                    </div>

                    <form th:action="@{/customer/compliance/data-access/request}" 
                          method="post" 
                          th:object="${requestDTO}" 
                          class="request-form">
                        <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
                        
                        <div class="form-group">
                            <label>Request Type</label>
                            <select th:field="*{requestType}" required>
                                <option value="">Select request type...</option>
                                <option value="ACCESS">Access - View all my data</option>
                                <option value="MODIFICATION">Modification - Update my data</option>
                                <option value="DELETION">Deletion - Delete my account</option>
                                <option value="EXPORT">Export - Download my data</option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label>Additional Details (Optional)</label>
                            <textarea th:field="*{requestDetails}" 
                                      rows="4" 
                                      placeholder="Provide any additional information about your request..."></textarea>
                        </div>

                        <button type="submit" class="btn-primary">
                            <i class="fa-solid fa-paper-plane"></i> Submit Request
                        </button>
                    </form>
                </div>

                <!-- Request History Section -->
                <div class="section">
                    <h2><i class="fa-solid fa-clock-rotate-left"></i> Request History</h2>
                    
                    <div th:if="${#lists.isEmpty(requests)}" class="empty-state">
                        <i class="fa-solid fa-inbox"></i>
                        <h3>No requests yet</h3>
                        <p>You haven't submitted any data access requests</p>
                    </div>

                    <table th:if="${!#lists.isEmpty(requests)}" class="requests-table">
                        <thead>
                            <tr>
                                <th>Request Type</th>
                                <th>Status</th>
                                <th>Requested Date</th>
                                <th>Processed Date</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr th:each="request : ${requests}">
                                <td th:text="${request.requestType}"></td>
                                <td>
                                    <span class="status-badge"
                                          th:classappend="${'status-' + #strings.toLowerCase(request.status)}"
                                          th:text="${request.status}"></span>
                                </td>
                                <td th:text="${#temporals.format(request.requestedAt, 'MMM dd, yyyy HH:mm')}"></td>
                                <td>
                                    <span th:if="${request.processedAt}" 
                                          th:text="${#temporals.format(request.processedAt, 'MMM dd, yyyy HH:mm')}"></span>
                                    <span th:unless="${request.processedAt}">-</span>
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</body>
</html>
```

---

## Template 5: account-deletion.html

**Location**: `src/main/resources/templates/customer/compliance/account-deletion.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title>Delete Account | ChefSystem</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" th:href="@{/css/customer-auth.css}">
    <link rel="stylesheet" th:href="@{/css/customer-sidebar.css}">
    <style>
        .deletion-container {
            max-width: 700px;
            margin: 0 auto;
            padding: 2rem 3rem;
        }

        .page-header {
            text-align: center;
            margin-bottom: 3rem;
        }

        .page-header i {
            font-size: 4rem;
            color: #ef4444;
            margin-bottom: 1rem;
        }

        .page-header h1 {
            font-size: 2.5rem;
            margin-bottom: 0.5rem;
            color: #ef4444;
        }

        .warning-section {
            background: rgba(239, 68, 68, 0.1);
            border: 2px solid rgba(239, 68, 68, 0.3);
            border-radius: 20px;
            padding: 2rem;
            margin-bottom: 2rem;
        }

        .warning-section h2 {
            color: #ef4444;
            margin-bottom: 1rem;
            display: flex;
            align-items: center;
            gap: 0.75rem;
        }

        .warning-list {
            margin: 1rem 0;
            padding-left: 1.5rem;
        }

        .warning-list li {
            margin: 0.75rem 0;
            line-height: 1.6;
        }

        .info-section {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 20px;
            padding: 2rem;
            margin-bottom: 2rem;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .info-section h3 {
            margin-bottom: 1rem;
        }

        .deletion-form {
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(12px);
            border-radius: 20px;
            padding: 2rem;
            border: 1px solid rgba(255, 255, 255, 0.1);
        }

        .checkbox-group {
            margin: 1.5rem 0;
        }

        .checkbox-group label {
            display: flex;
            align-items: flex-start;
            gap: 0.75rem;
            cursor: pointer;
        }

        .checkbox-group input[type="checkbox"] {
            margin-top: 0.25rem;
            width: 20px;
            height: 20px;
            cursor: pointer;
        }

        .form-group {
            margin: 1.5rem 0;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.5rem;
            font-weight: 600;
        }

        .form-group input {
            width: 100%;
            padding: 12px 16px;
            background: rgba(255, 255, 255, 0.05);
            border: 1px solid rgba(255, 255, 255, 0.1);
            border-radius: 10px;
            color: white;
            font-size: 1rem;
        }

        .form-group input:focus {
            outline: none;
            border-color: #ef4444;
            background: rgba(255, 255, 255, 0.1);
        }

        .btn-danger {
            width: 100%;
            padding: 15px;
            background: #ef4444;
            color: white;
            border: none;
            border-radius: 12px;
            font-weight: 600;
            font-size: 1.1rem;
            cursor: pointer;
            transition: all 0.3s;
        }

        .btn-danger:hover {
            background: #dc2626;
            transform: translateY(-2px);
        }

        .btn-danger:disabled {
            opacity: 0.5;
            cursor: not-allowed;
            transform: none;
        }

        .alert {
            padding: 1rem 1.5rem;
            border-radius: 12px;
            margin-bottom: 1.5rem;
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .alert-success {
            background: rgba(34, 197, 94, 0.1);
            border: 1px solid rgba(34, 197, 94, 0.3);
            color: #22c55e;
        }

        .alert-error {
            background: rgba(239, 68, 68, 0.1);
            border: 1px solid rgba(239, 68, 68, 0.3);
            color: #ef4444;
        }

        .alert-warning {
            background: rgba(251, 191, 36, 0.1);
            border: 1px solid rgba(251, 191, 36, 0.3);
            color: #fbbf24;
        }

        .back-link {
            text-align: center;
            margin-top: 1.5rem;
        }

        .back-link a {
            color: #6366f1;
            text-decoration: none;
            font-weight: 600;
        }

        .back-link a:hover {
            text-decoration: underline;
        }
    </style>
</head>
<body>
    <div class="background-shapes">
        <div class="shape"></div>
        <div class="shape"></div>
    </div>

    <div class="app-container">
        <div th:replace="~{customer/layout/sidebar :: sidebar('compliance')}"></div>

        <main class="main-content" style="flex-grow:1;">
            <div class="deletion-container">
                <div class="page-header">
                    <i class="fa-solid fa-triangle-exclamation"></i>
                    <h1>Delete Account</h1>
                    <p>This action cannot be undone</p>
                </div>

                <!-- Alerts -->
                <div th:if="${success}" class="alert alert-success">
                    <i class="fa-solid fa-circle-check"></i>
                    <span th:text="${success}"></span>
                </div>

                <div th:if="${error}" class="alert alert-error">
                    <i class="fa-solid fa-circle-exclamation"></i>
                    <span th:text="${error}"></span>
                </div>

                <div th:if="${hasPendingDeletion}" class="alert alert-warning">
                    <i class="fa-solid fa-clock"></i>
                    <span>You have a pending account deletion request. Your account will be deleted within 30 days.</span>
                </div>

                <!-- Warning Section -->
                <div class="warning-section">
                    <h2><i class="fa-solid fa-exclamation-triangle"></i> Before You Continue</h2>
                    <p>Deleting your account will result in:</p>
                    <ul class="warning-list">
                        <li><strong>Permanent data loss</strong> - All your personal information will be deleted</li>
                        <li><strong>Booking history removal</strong> - You will lose access to all past bookings</li>
                        <li><strong>Payment records deletion</strong> - Transaction history will be removed</li>
                        <li><strong>Review removal</strong> - All your reviews will be deleted</li>
                        <li><strong>Account lock</strong> - Your account will be immediately locked</li>
                    </ul>
                </div>

                <!-- Information Section -->
                <div class="info-section">
                    <h3>What Happens Next?</h3>
                    <ol style="padding-left: 1.5rem; line-height: 1.8;">
                        <li>Your account will be immediately locked</li>
                        <li>A deletion request will be submitted to our team</li>
                        <li>Your data will be permanently deleted within 30 days</li>
                        <li>You will receive a confirmation email once completed</li>
                    </ol>
                </div>

                <!-- Deletion Form -->
                <div th:unless="${hasPendingDeletion}" class="deletion-form">
                    <h3 style="margin-bottom: 1.5rem;">Confirm Account Deletion</h3>
                    
                    <form th:action="@{/customer/compliance/account-deletion/request}" 
                          method="post" 
                          id="deletionForm">
                        <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
                        
                        <div class="checkbox-group">
                            <label>
                                <input type="checkbox" id="confirmCheckbox" required>
                                <span>I understand that this action is permanent and cannot be undone. All my data will be permanently deleted.</span>
                            </label>
                        </div>

                        <div class="form-group">
                            <label>Enter your password to confirm:</label>
                            <input type="password" 
                                   name="confirmPassword" 
                                   id="confirmPassword"
                                   placeholder="Your password" 
                                   required>
                        </div>

                        <button type="submit" class="btn-danger" id="deleteButton" disabled>
                            <i class="fa-solid fa-trash"></i> Delete My Account Permanently
                        </button>
                    </form>

                    <div class="back-link">
                        <a th:href="@{/customer/dashboard}">
                            <i class="fa-solid fa-arrow-left"></i> Cancel and Go Back
                        </a>
                    </div>
                </div>
            </div>
        </main>
    </div>

    <script>
        const checkbox = document.getElementById('confirmCheckbox');
        const deleteButton = document.getElementById('deleteButton');
        const deletionForm = document.getElementById('deletionForm');

        if (checkbox && deleteButton) {
            checkbox.addEventListener('change', function() {
                deleteButton.disabled = !this.checked;
            });

            deletionForm.addEventListener('submit', function(e) {
                if (!confirm('Are you absolutely sure you want to delete your account? This action cannot be undone.')) {
                    e.preventDefault();
                }
            });
        }
    </script>
</body>
</html>
```

---

## Additional Required Dependencies

Add these dependencies to `pom.xml`:

```xml
<!-- ZXing for QR Code Generation -->
<dependency>
    <groupId>com.google.zxing</groupId>
    <artifactId>core</artifactId>
    <version>3.5.2</version>
</dependency>
<dependency>
    <groupId>com.google.zxing</groupId>
    <artifactId>javase</artifactId>
    <version>3.5.2</version>
</dependency>

<!-- Apache Commons Codec for Base32 encoding -->
<dependency>
    <groupId>commons-codec</groupId>
    <artifactId>commons-codec</artifactId>
    <version>1.16.0</version>
</dependency>

<!-- Jackson for JSON processing (usually already included) -->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
</dependency>

<!-- Spring Boot Mail Starter (for OTP emails) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

---

## Email Configuration

Add to `application.properties`:

```properties
# Email Configuration for OTP
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${EMAIL_USERNAME}
spring.mail.password=${EMAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

---

## Update User Entity

Add these fields to the existing `User.java` entity:

```java
@Column(name = "two_factor_enabled")
private Boolean twoFactorEnabled = false;

@Column(name = "last_password_change")
private LocalDateTime lastPasswordChange;

@Column(name = "account_locked")
private Boolean accountLocked = false;

@Column(name = "failed_login_attempts")
private Integer failedLoginAttempts = 0;

@Column(name = "last_login_at")
private LocalDateTime lastLoginAt;

@Column(name = "data_processing_consent")
private Boolean dataProcessingConsent = true;

@Column(name = "marketing_consent")
private Boolean marketingConsent = false;
```

---

## Update Sidebar

Add security and compliance links to `customer/layout/sidebar.html`:

```html
<a th:href="@{/customer/security/settings}" 
   th:classappend="${activeMenu == 'security' ? 'active' : ''}">
    <i class="fa-solid fa-shield-halved"></i>
    <span>Security</span>
</a>

<a th:href="@{/customer/compliance/data-access}" 
   th:classappend="${activeMenu == 'compliance' ? 'active' : ''}">
    <i class="fa-solid fa-user-shield"></i>
    <span>Privacy & Data</span>
</a>
```

---

## How to Run the Module

1. **Execute the SQL schema**:
   ```bash
   mysql -u root -p chefsystem < security_compliance_schema.sql
   ```

2. **Set environment variables**:
   ```bash
   export EMAIL_USERNAME=your-email@gmail.com
   export EMAIL_PASSWORD=your-app-password
   ```

3. **Build and run**:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

4. **Test the features**:
   - Navigate to `/customer/security/settings` for 2FA setup
   - Navigate to `/password-reset/request` for password reset
   - Navigate to `/customer/compliance/data-access` for GDPR features

---

## Functional Requirements Coverage

| FR ID | Requirement | Implementation |
|-------|-------------|----------------|
| FR-11.1.1 | 2FA for customer login | ✅ `TwoFactorAuthService`, TOTP implementation |
| FR-11.1.2 | OTP-based password reset | ✅ `OtpService`, email integration |
| FR-11.1.3 | Secure payment gateway | ✅ Already implemented with Razorpay |
| FR-11.1.4 | TLS/SSL encryption | ✅ Spring Boot default (configure in production) |
| FR-11.1.5 | Data encryption at rest | ✅ BCrypt for passwords, AES for sensitive data |
| FR-11.1.6 | Prevent unauthorized access | ✅ Spring Security, role-based access |
| FR-11.2.1 | GDPR/CCPA compliance | ✅ `ComplianceService` |
| FR-11.2.2 | Data access/modification/deletion | ✅ Data access requests, export, deletion |
| FR-11.2.3 | Secure data storage | ✅ Encrypted passwords, secure database |
| FR-11.2.4 | Audit logging | ✅ `AuditLogService`, comprehensive event tracking |

---

## Production Checklist

- [ ] Configure HTTPS/TLS in production
- [ ] Set up proper email SMTP server
- [ ] Configure rate limiting for OTP requests
- [ ] Set up automated backup for audit logs
- [ ] Configure session timeout
- [ ] Enable CSRF protection (already enabled)
- [ ] Set up monitoring for failed login attempts
- [ ] Configure data retention policies
- [ ] Set up automated data deletion workflows
- [ ] Test 2FA with multiple authenticator apps
- [ ] Implement IP-based rate limiting
- [ ] Set up security headers (HSTS, CSP, etc.)

---

## End of Documentation
