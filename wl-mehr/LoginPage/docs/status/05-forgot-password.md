# 05 Forgot / reset password — DONE (needs SMTP values + live test)

Flow: `/forgot-password` (username + registered email, compared with `WL_USERS.EMAIL`, case-insensitive) → always the same answer (no user enumeration) → token mail → `/reset-password?token=` → policy check → update.
- Token: 32 random bytes (64 hex), only SHA-256 stored, 20 min (`PASSWORD_RESET_TOKEN_MINUTES`), single use, min interval per user 60 s.
- Exempt users: `weblogic,admin1,system` (`PASSWORD_RESET_EXEMPT_USERS`).
- Policy (`PasswordPolicy`): min 12, upper + lower + special, max 72 (BCrypt), must not contain username.
- Update order: consume token → Oracle BCrypt hash → WebLogic `resetUserPassword`. If WebLogic fails: Oracle hash restored to previous value and token reactivated.
- Mail: `MailService` (JavaMail, `MAIL_MODE=INTERNAL` plain relay no auth | `EXTERNAL` auth + STARTTLS/SSL). Link base = `APP_PUBLIC_BASE_URL` or derived from request.
- Templates: `forgot-password`, `reset-password`, `reset-success`, `reset-invalid`.
- Not done on purpose: no password-changed notification mail.
