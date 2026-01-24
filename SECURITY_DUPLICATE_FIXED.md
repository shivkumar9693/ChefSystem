# Security Fix: Duplicate Account Handling 🔐

## The Issue
Database logs revealed that the email `user@gmail.com` is associated with at least two accounts:
1.  **ID 1**: Status `ACTIVE` (This is the one logging in).
2.  **ID 103**: Status `SUSPENDED` (This is the one Admin was managing).

Since they share an email, the login logic picked the first one (Active), bypassing the suspension applied to the second one.

## The Fix
1.  **Enhanced Repository**: Added `findAllByEmail` to `CustomerRepository` to retrieve ALL accounts for an email.
2.  **Strict Filter**: Updated `CustomerAccountStatusFilter` to iterate through ALL accounts matching the logged-in email.
    *   If **ANY** account is `SUSPENDED` or `BANNED`, the user is **BLOCKED**.

## Result
The user will now be correctly redirected to the Suspended page because the system detects the suspension on ID 103, regardless of which ID they authenticated with.
