-- Add branch field for organizational partitioning in user profile.

ALTER TABLE WL_USERS
    ADD BRANCH VARCHAR2(128);

COMMENT ON COLUMN WL_USERS.BRANCH IS 'Organization branch code/name';
