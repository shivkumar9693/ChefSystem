# Debugging the OTP Validation

I have enabled **DEBUG LOGS** in the terminal to tell us exactly why the OTP is being rejected.

## 🔎 Instructions
1. **Restart Server**.
2. **Request** password reset again (`/password-reset/request`).
3. **Copy the OTP** from the terminal.
4. **Enter it** in the verify page.
5. **Check the terminal** for lines starting with `DEBUG:`.

It will show something like:
```text
DEBUG: Validating OTP for user@example.com code=123456 purpose=PASSWORD_RESET
DEBUG: User found ID=5
DEBUG: OTP record found. Expired=false Valid=true
```

If it says `No matching active OTP found`, maybe the email has a **hidden space** or casing mismatch (e.g. `User@test.com` vs `user@test.com`).

**Note**: The email passed to the verification page comes from the URL. Ensure the URL in your browser ends with `?email=yourExAcTemAiL@com`.
