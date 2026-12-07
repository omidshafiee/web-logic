# OAS-login — STATUS INDEX (start every new session here)

Updated: 2026-11-20 | Build: `mvn -s <settings-without-proxy> clean package` → SUCCESS, 26 tests green → `target/OAS-login.war`

Project: single WAR for WebLogic 12c (Java 8, Boot 2.7.18, Thymeleaf SSR, NO separate REST/UI).
Context root `/OAS-login`, package `mos.wl.loginpage`. Reference project: `C:\Projects\Weblogic\wl-mehr\UserManagement` (see `docs/PROJECT_STATE_HANDOVER.md`).

| # | Module | File | Status |
|---|---|---|---|
| 1 | Skeleton / config / static | 01-skeleton.md | DONE |
| 2 | DAL + SQL | 02-dal-sql.md | DONE (SQL not yet run on real Oracle) |
| 3 | WebLogic auth + admin reset | 03-auth-weblogic.md | DONE (not yet tested on real WebLogic) |
| 4 | Login page + OAS forward | 04-login-page-oas-redirect.md | DONE (needs OAS_BASE_URL + live test) |
| 5 | Forgot / reset password + mail | 05-forgot-password.md | DONE (needs SMTP values + live test) |
| 6 | Security + lockout | 06-security-lockout.md | DONE |
| 7 | Tests / build | 07-tests-build.md | DONE |

## Open items for the owner
1. Fill `.env` values: `OAS_BASE_URL`, `MAIL_*`, `APP_PUBLIC_BASE_URL`; pass them to WebLogic as env/-D (the `.env` file is NOT read automatically).
2. Run `src/main/resources/db/migration/V1__password_reset_and_lockout.sql` on Oracle (adds `WL_USERS.LOCKED_UNTIL` + table `WL_PASSWORD_RESET_TOKENS`).
3. Oracle JDBC driver must exist on the WebLogic classpath (not in pom, same as UserManagement).
4. Live test OAS forward: verify field names/action (`OAS_LOGIN_ACTION_PATH`, `OAS_USERNAME_FIELD`, `OAS_PASSWORD_FIELD`) and the post-login landing page on the OAS 2025 server.
5. Redirect OAS login URL to `/OAS-login/login` in proxy/OHS (infrastructure task, not in code).

## Build note
Local `~/.m2/settings.xml` has a dead proxy (127.0.0.1:10808). Build used a temporary settings file without proxy:
`<settings><localRepository>C:/Users/Mehdi/.m2/repository</localRepository></settings>` → `mvn -s <file> clean package`.
JDK on this machine is 17 (compiled with target 1.8 — no Java 9+ APIs used).
