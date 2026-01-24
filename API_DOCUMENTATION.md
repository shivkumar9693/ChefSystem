# 🚀 ChefSystem API Documentation for React Frontend

This document outlines all major backend endpoints to help you build your React frontend.

## 🔑 Authentication
| Endpoint | Method | Params (Body/Query) | Description |
| :--- | :--- | :--- | :--- |
| `/auth/login` | POST | `username`, `password` | Customer login |
| `/chef/login` | POST | `email`, `password` | Chef login |
| `/admin/login` | POST | `email`, `password` | Admin login |
| `/auth/register` | POST | `fullName`, `email`, `password`, `city` | Customer signup |
| `/chef/register` | POST | Multi-part form (JSON + Files) | Chef onboarding |

## 👨‍🍳 Chef Portal
| Endpoint | Method | Path/Query Params | Description |
| :--- | :--- | :--- | :--- |
| `/chef/dashboard` | GET | - | Dashboard stats, bookings, earnings |
| `/chef/api/availability/slots` | GET | `date` (YYYY-MM-DD) | Get generated time slots |
| `/chef/booking/{id}` | GET | `id` | Detailed view of a single booking |
| `/chef/booking/{id}/status` | POST | `status` (Enum) | Accept/Reject/Start/Complete |
| `/chef/payouts` | GET | - | Transaction history and balance |

## 🍱 Customer Portal
| Endpoint | Method | Path/Query Params | Description |
| :--- | :--- | :--- | :--- |
| `/customer/dashboard` | GET | - | Customer stats and active bookings |
| `/customer/map-search` | GET | - | Main UI for chef discovery |
| `/api/location/nearby` | GET | `lat`, `lng`, `radius` | Returns list of nearby chefs (JSON) |
| `/customer/api/bookings/slots` | GET | `chefId`, `date` | Check availability before booking |
| `/customer/book-chef/confirm` | POST | `chefId`, `date`, `startTime`, `hours` | Finalize a booking |
| `/customer/bookings/{id}/details` | GET | `id` | Viewing service and billing breakdown |

## 🛡️ Admin Panel
| Endpoint | Method | Path/Query Params | Description |
| :--- | :--- | :--- | :--- |
| `/admin/dashboard` | GET | - | System-wide performance overview |
| `/admin/users` | GET | - | Manage customers and chefs |
| `/admin/chefs/applications` | GET | - | Approve or Reject new chef signups |
| `/admin/analytics` | GET | - | Detailed booking data |
| `/admin/security/update` | POST | `newEmail`, `newPassword`, `currentPassword` | Change admin login credentials |

---

### 💡 Pro Tip for React Developers:
You can use the **`API_SPECIFICATION.yaml`** file I created to automatically generate your API client:
```bash
# Generate Typescript/Axios hooks automatically
npx @openapitools/openapi-generator-cli generate -i API_SPECIFICATION.yaml -g typescript-axios -o ./src/api
```
This will save you from manually writing `fetch` or `axios` calls for every single endpoint!
