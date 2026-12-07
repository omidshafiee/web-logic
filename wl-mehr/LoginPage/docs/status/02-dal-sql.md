# 02 DAL + SQL — DONE

- `dal/UserAuthDal` + `OracleUserAuthDal` (plain JDBC via `DriverManager`, `sync.db.*`).
- Models: `UserRecord`, `ResetTokenRecord`.
- SQL: `db/migration/V1__password_reset_and_lockout.sql` (idempotent PL/SQL block):
  - `WL_USERS.LOCKED_UNTIL TIMESTAMP`
  - `WL_PASSWORD_RESET_TOKENS(ID, USERNAME FK→WL_USERS ON DELETE CASCADE, TOKEN_HASH unique, EXPIRES_AT, USED_AT, CREATED_AT, REQUEST_IP)`
- Password hash (BCrypt) is stored in the existing `WL_USERS.APP_PASSWORD_HASH`.
- Token consume is a single conditional UPDATE (single use, race-safe). Expired tokens (>1 day) purged on insert.
- NOT verified against a real Oracle (mocked in tests). Column names assumed from handover doc: USERNAME, EMAIL, STATUS, IS_LOCKED, UPDATED_AT.
