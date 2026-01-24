# Sidebar Update - Security & Privacy Links Added

## ✅ Changes Applied

I have updated the customer sidebar to include navigation links for the new Security & Compliance module features.

### File Modified
`src/main/resources/templates/customer/layout/sidebar.html`

### New Links Added
1. **Security**
   - **URL**: `/customer/security/settings`
   - **Icon**: Shield Alt (`fa-shield-alt`)
   - **Active Key**: `security`

2. **Privacy & Data**
   - **URL**: `/customer/compliance/data-access`
   - **Icon**: User Shield (`fa-user-shield`)
   - **Active Key**: `privacy`

## 🎨 Visual Location
These links are placed just above the "Help & Support" link in the navigation menu.

## 🔗 Next Steps
- Ensure the controllers (`CustomerSecurityController` and `CustomerComplianceController`) pass the correct `activePage` model attribute (e.g., `model.addAttribute("activePage", "security")`) so the sidebar highlights correctly.
