# ChefSystem Admin Module

A production-ready Admin Dashboard module built with Spring Boot and Thymeleaf, implementing comprehensive platform management capabilities.

## Tech Stack
- **Backend**: Spring Boot 3.2.x, Spring Data JPA, Spring Security
- **Database**: MySQL 8.0
- **Frontend**: Thymeleaf, Pure CSS (Glassmorphism), Chart.js
- **Integrations**: Razorpay, Google Maps, Email (SMTP)

## Prerequisites
- Java 17+
- Maven 3.6+
- MySQL Server 8.0+

## 🚀 Quick Start: Chef OTP Registration
By default, the Chef Registration OTP is printed to the **console logs** (Terminal) for easy local development.

**To Enable Real Emails:**
1. Configure SMTP in `application.properties` (details in Section 2).
2. Update `ChefAuthService.java` to use `EmailService.sendOtpEmail(email, otp)` instead of `System.out.println`.

---

## Setup & Running

### 1. Database Setup
Create a database named `chef_system_db` in MySQL:
```sql
CREATE DATABASE chef_system_db;
```
*Note: Using `update` ddl-auto in properties will automatically generate tables on first run.*

### 2. Configuration File
Edit `src/main/resources/application.properties`:

```properties
# Database Configuration
spring.datasource.url=jdbc:mysql://localhost:3306/chef_system_db
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
spring.jpa.hibernate.ddl-auto=update

# Email Configuration (REQUIRED for Notifications)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=YOUR_EMAIL@gmail.com
spring.mail.password=YOUR_APP_PASSWORD
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# Razorpay Configuration (REQUIRED for Payments)
razorpay.key.id=YOUR_RAZORPAY_KEY_ID
razorpay.key.secret=YOUR_RAZORPAY_KEY_SECRET

# Google Maps API (REQUIRED for Location Features)
google.maps.api.key=YOUR_GOOGLE_MAPS_API_KEY
```

### 3. Build & Run
```bash
mvn clean install
mvn spring-boot:run
```

### 4. Access the Application
Open `http://localhost:8080/login`

**Default Admin Login**:
You need to insert an admin user manually:
```sql
INSERT INTO users (email, full_name, password, role, enabled, created_at, updated_at) 
VALUES ('admin@chefsystem.com', 'Super Admin', 
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 
        'ADMIN', true, NOW(), NOW());
```
**Password**: `admin123`

---

## Third-Party Integration Guide

### 🔐 Razorpay Payment Integration

**Location**: `src/main/java/com/chefsystem/service/RazorpayService.java`

**Steps to Integrate**:
1. Sign up at [https://razorpay.com](https://razorpay.com)
2. Get your API keys from Dashboard → Settings → API Keys
3. Add to `application.properties`:
   ```properties
   razorpay.key.id=rzp_test_XXXXXXXXXX
   razorpay.key.secret=YOUR_SECRET_KEY
   ```
4. For production, use live keys: `rzp_live_XXXXXXXXXX`

**Files to Update**:
- `application.properties` - Add API keys
- `RazorpayService.java` - Already configured, just add keys

**Testing**:
- Use test cards from: https://razorpay.com/docs/payments/payments/test-card-details/

---

### 📧 Email (SMTP) Configuration

**Location**: `src/main/java/com/chefsystem/admin/service/NotificationService.java`

**Gmail Setup** (Recommended for Development):
1. Enable 2-Factor Authentication on your Gmail account
2. Generate App Password:
   - Go to: https://myaccount.google.com/apppasswords
   - Select "Mail" and "Other (Custom name)"
   - Copy the 16-character password
3. Add to `application.properties`:
   ```properties
   spring.mail.username=your.email@gmail.com
   spring.mail.password=xxxx xxxx xxxx xxxx
   ```

**Production Email Providers**:
- **SendGrid**: https://sendgrid.com
- **AWS SES**: https://aws.amazon.com/ses/
- **Mailgun**: https://www.mailgun.com

**Files to Update**:
- `application.properties` - SMTP configuration
- `NotificationService.java` - Already configured with JavaMailSender

---

### 📱 SMS Integration (Optional)

**Location**: `src/main/java/com/chefsystem/admin/service/NotificationService.java` (Line 157)

**Current Status**: Placeholder implementation (logs to console)

**To Integrate Twilio**:
1. Sign up at [https://www.twilio.com](https://www.twilio.com)
2. Get Account SID and Auth Token
3. Add dependency to `pom.xml`:
   ```xml
   <dependency>
       <groupId>com.twilio.sdk</groupId>
       <artifactId>twilio</artifactId>
       <version>9.14.1</version>
   </dependency>
   ```
4. Update `NotificationService.java`:
   ```java
   private void sendSMS(User user, String message) {
       Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
       Message.creator(
           new PhoneNumber(user.getPhoneNumber()),
           new PhoneNumber(FROM_NUMBER),
           message
       ).create();
   }
   ```

**Alternative Providers**:
- **AWS SNS**: https://aws.amazon.com/sns/
- **MSG91**: https://msg91.com (India-focused)

---

### 🗺️ Google Maps API Integration

**Location**: Frontend templates (for future map features)

**Steps to Integrate**:
1. Go to [Google Cloud Console](https://console.cloud.google.com)
2. Create a new project or select existing
3. Enable APIs:
   - Maps JavaScript API
   - Geocoding API
   - Places API
4. Create credentials → API Key
5. Restrict the API key by:
   - HTTP referrers (for web): `http://localhost:8080/*`
   - API restrictions: Select only Maps APIs
6. Add to `application.properties`:
   ```properties
   google.maps.api.key=AIzaSyXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
   ```

**Usage in Templates**:
```html
<script src="https://maps.googleapis.com/maps/api/js?key=YOUR_API_KEY&libraries=places"></script>
```

**Files to Update**:
- `application.properties` - API key
- Any Thymeleaf template using maps (future implementation)

---

## Module Features Implemented

### ✅ Core Modules
1. **User Management** - CRUD, suspension, verification
2. **Chef Management** - Applications, approval, profile management
3. **Booking Management** - Status tracking, cancellations
4. **Review Moderation** - Hide, flag, delete reviews
5. **Dispute Resolution** - Refunds, payouts, audit trail
6. **Payment & Transactions** - Razorpay integration, escrow
7. **Payout Management** - Chef payments, commission tracking
8. **Content Management** - Cuisines, FAQs, Banners, Policies
9. **Notification System** - Email, SMS, In-App notifications
10. **Analytics Dashboard** - Charts, reports, exports

### 📊 Dashboard Features
- Real-time statistics
- Revenue tracking
- Booking trends (Chart.js)
- Cuisine demand analysis
- Excel export functionality

### 🔒 Security Features
- Spring Security with role-based access
- BCrypt password hashing
- CSRF protection
- Session management
- Admin-only routes

---

## Project Structure

```
src/main/java/com/chefsystem/
├── admin/
│   ├── controller/      # MVC Controllers
│   ├── service/         # Business Logic
│   ├── repository/      # Data Access Layer
│   ├── entity/          # JPA Entities
│   └── dto/             # Data Transfer Objects
├── security/            # Security Configuration
└── service/             # Shared Services (Razorpay, etc.)

src/main/resources/
├── templates/           # Thymeleaf Templates
│   ├── admin/          # Admin-specific pages
│   └── layout/         # Shared layouts
├── static/
│   ├── css/            # Glassmorphism design system
│   └── js/             # JavaScript files
└── application.properties
```

---

## Environment Variables (Production)

For production deployment, use environment variables instead of hardcoding:

```bash
export DB_URL=jdbc:mysql://production-host:3306/chef_system_db
export DB_USERNAME=prod_user
export DB_PASSWORD=secure_password
export RAZORPAY_KEY_ID=rzp_live_XXXXXXXXXX
export RAZORPAY_KEY_SECRET=live_secret_key
export MAIL_USERNAME=noreply@chefsystem.com
export MAIL_PASSWORD=app_password
export GOOGLE_MAPS_API_KEY=production_api_key
```

Update `application.properties`:
```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
razorpay.key.id=${RAZORPAY_KEY_ID}
razorpay.key.secret=${RAZORPAY_KEY_SECRET}
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
google.maps.api.key=${GOOGLE_MAPS_API_KEY}
```

---

## Troubleshooting

### Email Not Sending
- Verify Gmail App Password is correct
- Check firewall allows port 587
- Enable "Less secure app access" if using regular password (not recommended)

### Razorpay Integration Issues
- Ensure test mode keys start with `rzp_test_`
- Check webhook URL is publicly accessible
- Verify signature validation is enabled

### Database Connection Failed
- Confirm MySQL service is running
- Check username/password in application.properties
- Verify database `chef_system_db` exists

### Build Errors
```bash
mvn clean install -U
```

---

## Support & Documentation

- **Spring Boot**: https://spring.io/projects/spring-boot
- **Razorpay Docs**: https://razorpay.com/docs/
- **Google Maps**: https://developers.google.com/maps
- **Thymeleaf**: https://www.thymeleaf.org/

---

## License
Proprietary - ChefSystem Admin Module
