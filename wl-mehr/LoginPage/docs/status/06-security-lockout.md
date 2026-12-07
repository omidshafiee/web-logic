# 06 Security + lockout — DONE

- Lockout (`login.lock.*`): `LOGIN_LOCK_MAX_ATTEMPTS=5`, `LOGIN_LOCK_DURATION_MINUTES=15`, `LOGIN_LOCK_MODE=MEMORY|DATABASE`.
  - MEMORY: `LoginAttemptTracker` (in-memory, lost on restart, DB untouched).
  - DATABASE: sets `IS_LOCKED=1`, `STATUS='LOCKED'`, `LOCKED_UNTIL`; auto-released at next login after expiry. Rows with lock but no `LOCKED_UNTIL` = admin lock, never auto-released. Non-existing users are tracked in memory only.
- CSRF enabled (Spring Security default); all pages public; security headers: CSP (`form-action 'self' <OAS origin>`), X-Frame-Options DENY, Referrer-Policy no-referrer.
- `RequestRateLimiter` (in-memory per IP): login 30/min, forgot 5/10 min, reset 10/10 min.
- Behind a reverse proxy `request.getRemoteAddr()` is the proxy IP — configure forwarded headers if per-client limits are needed.
- Dev-only items the owner accepted for now: secrets in `.env`, HTTP (no HTTPS).
