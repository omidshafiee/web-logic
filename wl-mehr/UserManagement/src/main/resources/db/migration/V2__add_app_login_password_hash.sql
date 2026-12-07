-- Phase III: DB-backed UI authentication
-- Store bcrypt password hash used for application login.

ALTER TABLE WL_USERS
    ADD APP_PASSWORD_HASH VARCHAR2(255);

COMMENT ON COLUMN WL_USERS.APP_PASSWORD_HASH IS 'BCrypt password hash for UI login';
