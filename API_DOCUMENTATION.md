# Chef System API & Template Documentation

This document provides a comprehensive overview of all endpoints, request/response structures, and Thymeleaf template mappings for the Chef System. It is designed to assist frontend developers and system integrators.

---

## 🔐 Security & Authentication

The project uses **Spring Security** with role-based access control (RBAC).

### User Roles
| Role | Description |
|---|---|
| `ROLE_CUSTOMER` | Regular users who browse chefs and book services. |
| `ROLE_CHEF` | Professionals offering culinary services. |
| `ROLE_ADMIN` | Platform administrators managing users, chefs, and content. |
| `ROLE_SUPER_ADMIN` | Enhanced admin privileges (e.g., session management). |

### Global Path Access
| Path Pattern | Required Role | Description |
|---|---|---|
| `/auth/**` | Public | Customer registration and login. |
| `/chef/login`, `/chef/register/**` | Public | Chef registration and login. |
| `/admin/login` | Public | Admin login. |
| `/customer/**` | `ROLE_CUSTOMER` | Customer dashboard and booking. |
| `/api/customer/**` | `ROLE_CUSTOMER` | Customer REST APIs. |
| `/chef/**` | `ROLE_CHEF` | Chef dashboard and management. |
| `/api/chef/**` | `ROLE_CHEF` | Chef REST APIs. |
| `/admin/**` | `ROLE_ADMIN` / `ROLE_SUPER_ADMIN` | Admin dashboard. |
| `/admin/super/**` | `ROLE_SUPER_ADMIN` | Super Admin specific features. |

---

## 🍽️ Public APIs & Pages

### Authentication (Customer)
| Method | Path | Response / Template | Description |
|---|---|---|---|
| `GET` | `/auth/login` | `customer/login` | Renders customer login page. |
| `GET` | `/auth/register` | `customer/register` | Renders customer registration page. |
| `POST` | `/auth/register` | Redirect to `/auth/verify` | Registers a new customer (Params: `CustomerRegistrationDTO`). |
| `POST` | `/auth/verify` | Redirect to login | Verifies OTP for registration. |

### Authentication (Chef)
| Method | Path | Response / Template | Description |
|---|---|---|---|
| `GET` | `/chef/login` | `chef/login` | Renders chef login page. |
| `GET` | `/chef/register` | `chef/register` | Renders chef registration page. |
| `POST` | `/chef/register/send-otp` | Redirect to `/chef/verify-otp` | Initiates registration (Params: `email`, `phone`). |
| `POST` | `/chef/verify-otp` | Redirect to login | Completes registration (Params: `ChefAccount` fields + `otp`). |

### Content & Legal
| Method | Path | Response / Template | Description |
|---|---|---|---|
| `GET` | `/` | `landing` | Home/Landing page. |
| `GET` | `/legal/faq` | `legal/faq` | Frequently Asked Questions. |
| `GET` | `/legal/{key}` | `legal/dynamic_page` | Legal pages (Privacy Policy, Terms, etc.). |

---

## 👨‍🍳 Chef Management APIs (`/chef` & `/api/chef`)

### REST APIs (JSON)
| Method | Path | Auth | Request Body | Response | Description |
|---|---|---|---|---|---|
| `GET` | `/api/chef/availability/slots` | `CHEF` | - | `List<AvailabilitySlotDto>` | Fetch slots for a date range. |
| `POST` | `/api/chef/availability/slots` | `CHEF` | `AvailabilitySlotDto` | `{"message": "..."}` | Add a new availability slot. |
| `DELETE` | `/api/chef/availability/slots/{id}` | `CHEF` | - | `{"message": "..."}` | Remove an availability slot. |
| `POST` | `/api/chef/availability/status` | `CHEF` | `{"status": "..."}` | `{"message": "..."}` | Update online/offline status. |

### Web Interface (Thymeleaf)
| Method | Path | Template | Description |
|---|---|---|---|
| `GET` | `/chef/dashboard` | `chef/dashboard` | Chef's main dashboard with stats. |
| `GET` | `/chef/profile` | `chef/profile` | View and edit chef profile. |
| `POST` | `/chef/profile/update` | Redirect | Update personal info, bio, and hourly rate. |
| `GET` | `/chef/booking` | `chef/bookings` | List of all bookings (Pending, Upcoming, Completed). |
| `POST` | `/chef/booking/{id}/accept` | Redirect | Accept a pending booking request. |
| `POST` | `/chef/booking/{id}/complete` | Redirect | Mark a service as completed. |
| `GET` | `/chef/payouts` | `chef/payouts` | View earnings and request withdrawals. |

---

## 🛒 Customer APIs (`/customer` & `/api/customer`)

### REST APIs (JSON)
| Method | Path | Auth | Request Body | Response | Description |
|---|---|---|---|---|---|
| `GET` | `/customer/api/bookings/price` | `CUSTOMER` | - | `BookingSummaryDTO` | Calculate price for a specific duration. |
| `GET` | `/customer/api/bookings/slots` | `CUSTOMER` | - | `List<TimeSlotDTO>` | Get available slots for a chef on a date. |
| `POST` | `/api/customer/location` | `CUSTOMER` | `LocationUpdateDTO` | `200 OK` | Update customer's current location. |
| `POST` | `/api/payments/initiate` | `CUSTOMER` | `bookingId` | `PaymentInitResponseDTO` | Start Razorpay payment process. |
| `POST` | `/api/payments/verify` | `CUSTOMER` | `PaymentVerificationRequestDTO` | `{"message": "..."}` | Verify Razorpay signature and finalise booking. |

### Web Interface (Thymeleaf)
| Method | Path | Template | Description |
|---|---|---|---|
| `GET` | `/customer/dashboard` | `customer/dashboard` | Customer dashboard. |
| `GET` | `/customer/browse-chefs` | `customer/browse` | Search and filter chefs by cuisine, price, and location. |
| `GET` | `/customer/book-chef/{id}` | `customer/chef-profile` | Public/Customer view of a chef's profile. |
| `GET` | `/customer/bookings/upcoming` | `customer/bookings-upcoming` | List of active and future bookings. |
| `POST` | `/customer/bookings/{id}/review` | Redirect | Submit a rating and comment for a completed service. |

---

## 🔑 Admin Dashboard (`/admin`)

Primary interface for platform operations. All endpoints return **Thymeleaf templates**.

| Category | Typical Path | Description |
|---|---|---|
| **Users** | `/admin/customer-features/users` | Manage customer accounts, block/unblock. |
| **Chefs** | `/admin/chefs` | Approve applications, manage commissions, audit logs. |
| **Bookings** | `/admin/bookings` | Monitor all transactions, handle cancellations and refunds. |
| **Finance** | `/admin/finance/payouts` | Approve or hold chef withdrawals. |
| **Content** | `/admin/content/pages` | Dynamic page management (CMS). |
| **Reports** | `/admin/reports/revenue` | Business analytics and growth reports. |

---

## 📦 Data Transfer Objects (DTOs)

### `AvailabilitySlotDto` (JSON)
Used for managing chef availability.
```json
{
  "id": 123,
  "date": "2024-05-20",
  "startTime": "09:00:00",
  "endTime": "11:00:00",
  "isBooked": false
}
```

### `BookingRequestDTO` (JSON)
Used when a customer initiates a booking.
```json
{
  "chefId": 45,
  "date": "2024-05-20",
  "startTime": "10:00:00",
  "hours": 3,
  "specialRequests": "Please bring your own pans."
}
```

### `CustomerRegistrationDTO` (JSON/Form)
Used for new customer sign-ups.
```json
{
  "fullName": "John Doe",
  "email": "john@example.com",
  "phone": "+1234567890",
  "password": "securepassword",
  "country": "USA",
  "city": "New York",
  "preferredLanguage": "English"
}
```

### `LocationUpdateDTO` (JSON)
Used by the frontend to sync user location.
```json
{
  "latitude": 40.7128,
  "longitude": -74.0060,
  "currentAddress": "Times Square, NY",
  "country": "USA",
  "city": "New York"
}
```

### `PaymentVerificationRequestDTO` (JSON)
Final step for Razorpay integration.
```json
{
  "razorpayOrderId": "order_9A3321",
  "razorpayPaymentId": "pay_28112",
  "razorpaySignature": "sha256_hash...",
  "bookingId": 789
}
```

### `ChefFilterDTO` (Query Params)
Used for searching chefs.
- `query` (String): Search by name or keyword.
- `cuisine` (String): Filter by cuisine type.
- `minPrice`, `maxPrice` (Decimal): Hourly rate range.
- `latitude`, `longitude`, `distanceKm`: Geolocation filter.

---

## 🛠️ Status Codes & Error Handling

- **200 OK**: Success.
- **201 Created**: Successful resource creation.
- **400 Bad Request**: Validation errors or business logic violations.
- **401 Unauthorized**: User not logged in.
- **403 Forbidden**: User lack required role (e.g., Chef trying to access Admin).
- **404 Not Found**: Resource doesn't exist.
- **500 Internal Server Error**: Unexpected server-side failure.

All error responses from REST controllers typically follow this structure:
```json
{
  "error": "Detailed error message here"
}
```

---
*Documentation generated on 2026-01-25. For implementation details, refer to the source code under `com.chefsystem`.*
