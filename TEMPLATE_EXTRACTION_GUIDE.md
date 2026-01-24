# Quick Template Extraction Guide

## Overview
The complete HTML code for 4 templates is embedded in `SECURITY_COMPLIANCE_MODULE.md`. 
This guide shows you exactly where to find each template in that file.

---

## Template Locations in SECURITY_COMPLIANCE_MODULE.md

### 1. two-factor-setup.html
- **Start Line**: 52 (after "```html")
- **End Line**: 380 (before "```")
- **Destination**: `src/main/resources/templates/customer/security/two-factor-setup.html`
- **Description**: Complete 2FA setup wizard with QR code, backup codes, and verification

### 2. password-reset-request.html
- **Start Line**: 389 (after "```html")
- **End Line**: 556 (before "```")
- **Destination**: `src/main/resources/templates/customer/security/password-reset-request.html`
- **Description**: Email input form to request password reset OTP

### 3. password-reset.html
- **Start Line**: 565 (after "```html")
- **End Line**: 768 (before "```")
- **Destination**: `src/main/resources/templates/customer/security/password-reset.html`
- **Description**: OTP verification and new password form

### 4. data-access.html
- **Start Line**: 777 (after "```html")
- **End Line**: Approximately 1100 (before "```")
- **Destination**: `src/main/resources/templates/customer/compliance/data-access.html`
- **Description**: GDPR data access, export, and request submission page

### 5. account-deletion.html
- **Start Line**: Approximately 1110 (after "```html")
- **End Line**: Approximately 1400 (before "```")
- **Destination**: `src/main/resources/templates/customer/compliance/account-deletion.html`
- **Description**: Account deletion confirmation page with warnings

---

## Quick Extraction Method

### Option 1: Manual Copy-Paste
1. Open `SECURITY_COMPLIANCE_MODULE.md` in your editor
2. Find the section for each template (use the line numbers above)
3. Copy the HTML code between the ```html and ``` markers
4. Create the new file and paste the content

### Option 2: Automated Extraction (PowerShell)
```powershell
# Navigate to project directory
cd C:\Users\hp\OneDrive\Desktop\ChefSystem

# Create directories
New-Item -ItemType Directory -Force -Path "src\main\resources\templates\customer\security"
New-Item -ItemType Directory -Force -Path "src\main\resources\templates\customer\compliance"

# Then manually extract each template from the markdown file
```

---

## Verification Checklist

After creating all templates, verify:

- [ ] `src/main/resources/templates/customer/security/two-factor-setup.html` exists
- [ ] `src/main/resources/templates/customer/security/password-reset-request.html` exists
- [ ] `src/main/resources/templates/customer/security/password-reset.html` exists
- [ ] `src/main/resources/templates/customer/compliance/data-access.html` exists
- [ ] `src/main/resources/templates/customer/compliance/account-deletion.html` exists
- [ ] All files are valid HTML
- [ ] All Thymeleaf syntax is correct (th:* attributes)
- [ ] All CSS is embedded in <style> tags
- [ ] All JavaScript is embedded in <script> tags

---

## Template Features Summary

### two-factor-setup.html
- 3-step wizard UI
- QR code display
- Secret key display
- 10 backup codes grid
- Verification code input
- Download backup codes button

### password-reset-request.html
- Clean, centered form
- Email input
- Error message display
- Back to login link

### password-reset.html
- OTP input (6 digits)
- New password input
- Password requirements display
- Confirm password input
- Success/error alerts

### data-access.html
- Data export button (JSON download)
- Request submission form
- Request history table
- Status badges (pending, completed, etc.)

### account-deletion.html
- Warning messages
- Deletion consequences list
- Confirmation checkbox
- Password confirmation
- Immediate account lock notice

---

## After Template Creation

1. **Add dependencies to pom.xml** (see SECURITY_COMPLIANCE_SUMMARY.md)
2. **Configure email** in application.properties
3. **Update User entity** with new fields
4. **Update sidebar** with security and compliance links
5. **Run SQL schema** to create tables
6. **Test each feature** end-to-end

---

## Support

If you encounter any issues:
1. Check `SECURITY_COMPLIANCE_MODULE.md` for the complete template code
2. Verify all dependencies are in pom.xml
3. Ensure database schema is executed
4. Check application.properties for email configuration
5. Review `SECURITY_COMPLIANCE_SUMMARY.md` for the complete checklist

---

**Note**: All templates use the existing CSS files (`customer-auth.css`, `customer-sidebar.css`) plus embedded styles for module-specific components.
