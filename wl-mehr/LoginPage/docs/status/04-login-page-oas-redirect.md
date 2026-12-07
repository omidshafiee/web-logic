# 04 Login page + OAS forward — DONE (needs live test)

- Routes: `GET /` → `/login`; `GET/POST /login`; `GET /health`.
- Templates (same look as UserManagement): `login`, `oas-redirect`, `fragments/common`.
- On success `POST /login` renders `oas-redirect.html`: hidden form (action = `OAS_BASE_URL + OAS_LOGIN_ACTION_PATH`, fields `j_username`/`j_password` + `OAS_EXTRA_FIELDS`) auto-submitted by `static/js/oas-redirect.js` (external file, CSP forbids inline JS). Form uses `th:attr` so our CSRF field is NOT leaked to OAS. Password is never stored in session/log.
- Messages (Persian): wrong credentials, locked, service unavailable, OAS not configured.
- `OAS_BASE_URL` is empty by default → login success shows "OAS address not configured" until filled.
- Live checks needed: OAS 2025 form field names / action path, where OAS lands after `j_security_check` (may need a first GET to `/analytics`), cookie behaviour on same host.
