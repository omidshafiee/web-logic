package mos.wl.usermanagement.sync.dal.impl;

import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlAppUserRecord;
import mos.wl.usermanagement.sync.model.WlGroupRecord;
import mos.wl.usermanagement.sync.model.WlRoleRecord;
import mos.wl.usermanagement.sync.model.WlUserListRecord;
import mos.wl.usermanagement.sync.model.WlUserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Service
@ConditionalOnProperty(name = "sync.db.enabled", havingValue = "true")
public class OracleIdentityDalService implements OracleIdentityDal {

    private static final Logger log = LoggerFactory.getLogger(OracleIdentityDalService.class);

    private final SyncDbProperties properties;
    private volatile Boolean branchColumnAvailable;
    private volatile Boolean userShowInUiColumnAvailable;
    private volatile Boolean groupShowInUiColumnAvailable;
    private volatile Boolean appUsersTableAvailable;

    public OracleIdentityDalService(SyncDbProperties properties) {
        this.properties = properties;
    }

    @Override
    public void upsertUser(WlUserRecord user) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection connection = openConnection()) {
            ensureBranchColumn(connection);
            ensureUserShowInUiColumn(connection);
            boolean hasBranch = hasBranchColumn(connection);
            String updateSql = hasBranch
                    ? "UPDATE WL_USERS SET USER_DISPLAY_NAME=?, EMAIL=?, MOBILE=?, DESCRIPTION=?, "
                    + "DEPARTMENT=?, BRANCH=?, JOB_TITLE=?, STATUS=?, IS_LOCKED=?, SHOW_IN_UI=?, UPDATED_AT=? WHERE USERNAME=?"
                    : "UPDATE WL_USERS SET USER_DISPLAY_NAME=?, EMAIL=?, MOBILE=?, DESCRIPTION=?, "
                    + "DEPARTMENT=?, JOB_TITLE=?, STATUS=?, IS_LOCKED=?, SHOW_IN_UI=?, UPDATED_AT=? WHERE USERNAME=?";
            String insertSql = hasBranch
                    ? "INSERT INTO WL_USERS (USERNAME, USER_DISPLAY_NAME, EMAIL, MOBILE, DESCRIPTION, "
                    + "DEPARTMENT, BRANCH, JOB_TITLE, STATUS, IS_LOCKED, SHOW_IN_UI, CREATED_AT, UPDATED_AT) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"
                    : "INSERT INTO WL_USERS (USERNAME, USER_DISPLAY_NAME, EMAIL, MOBILE, DESCRIPTION, "
                    + "DEPARTMENT, JOB_TITLE, STATUS, IS_LOCKED, SHOW_IN_UI, CREATED_AT, UPDATED_AT) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
            int updated;
            try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                update.setString(1, user.getDisplayName());
                update.setString(2, user.getEmail());
                update.setString(3, user.getMobile());
                update.setString(4, user.getDescription());
                update.setString(5, user.getDepartment());
                if (hasBranch) {
                    update.setString(6, user.getBranch());
                    update.setString(7, user.getJobTitle());
                    update.setString(8, defaultStatus(user.getStatus()));
                    update.setInt(9, user.isLocked() ? 1 : 0);
                    update.setInt(10, user.isShowInUi() ? 1 : 0);
                    update.setTimestamp(11, now);
                    update.setString(12, user.getUsername());
                } else {
                    update.setString(6, user.getJobTitle());
                    update.setString(7, defaultStatus(user.getStatus()));
                    update.setInt(8, user.isLocked() ? 1 : 0);
                    update.setInt(9, user.isShowInUi() ? 1 : 0);
                    update.setTimestamp(10, now);
                    update.setString(11, user.getUsername());
                }
                updated = update.executeUpdate();
            }

            if (updated == 0) {
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setString(1, user.getUsername());
                    insert.setString(2, user.getDisplayName());
                    insert.setString(3, user.getEmail());
                    insert.setString(4, user.getMobile());
                    insert.setString(5, user.getDescription());
                    insert.setString(6, user.getDepartment());
                    if (hasBranch) {
                        insert.setString(7, user.getBranch());
                        insert.setString(8, user.getJobTitle());
                        insert.setString(9, defaultStatus(user.getStatus()));
                        insert.setInt(10, user.isLocked() ? 1 : 0);
                        insert.setInt(11, user.isShowInUi() ? 1 : 0);
                        insert.setTimestamp(12, now);
                        insert.setTimestamp(13, now);
                    } else {
                        insert.setString(7, user.getJobTitle());
                        insert.setString(8, defaultStatus(user.getStatus()));
                        insert.setInt(9, user.isLocked() ? 1 : 0);
                        insert.setInt(10, user.isShowInUi() ? 1 : 0);
                        insert.setTimestamp(11, now);
                        insert.setTimestamp(12, now);
                    }
                    insert.executeUpdate();
                }
            }
        }
    }

    @Override
    public void deleteUser(String username) throws SQLException {
        executeSingleParamDelete("DELETE FROM WL_USERS WHERE USERNAME=?", username);
    }

    @Override
    public boolean userExists(String username) throws SQLException {
        return exists("SELECT 1 FROM WL_USERS WHERE USERNAME=?", username);
    }

    @Override
    public List<String> listUsers() throws SQLException {
        return listSingleColumn("SELECT USERNAME FROM WL_USERS ORDER BY USERNAME");
    }

    @Override
    public List<String> listVisibleUsers() throws SQLException {
        try (Connection connection = openConnection()) {
            ensureUserShowInUiColumn(connection);
        }
        return listSingleColumn("SELECT USERNAME FROM WL_USERS WHERE SHOW_IN_UI = 1 ORDER BY USERNAME");
    }

    @Override
    public List<WlUserListRecord> listUsersWithGroupCounts() throws SQLException {
        List<WlUserListRecord> values = new ArrayList<WlUserListRecord>();
        try (Connection connection = openConnection()) {
            ensureBranchColumn(connection);
            ensureUserShowInUiColumn(connection);
            ensureGroupShowInUiColumn(connection);
            boolean hasBranch = hasBranchColumn(connection);
            String sql = hasBranch
                    ? "SELECT u.USERNAME, u.USER_DISPLAY_NAME, u.DEPARTMENT, u.BRANCH, "
                    + "COUNT(g.GROUPNAME) AS GROUPS_COUNT "
                    + "FROM WL_USERS u "
                    + "LEFT JOIN WL_USER_GROUPS ug ON ug.USERNAME = u.USERNAME "
                    + "LEFT JOIN WL_GROUPS g ON g.GROUPNAME = ug.GROUPNAME AND g.SHOW_IN_UI = 1 "
                    + "WHERE u.SHOW_IN_UI = 1 "
                    + "GROUP BY u.USERNAME, u.USER_DISPLAY_NAME, u.DEPARTMENT, u.BRANCH "
                    + "ORDER BY u.USERNAME"
                    : "SELECT u.USERNAME, u.USER_DISPLAY_NAME, u.DEPARTMENT, "
                    + "COUNT(g.GROUPNAME) AS GROUPS_COUNT "
                    + "FROM WL_USERS u "
                    + "LEFT JOIN WL_USER_GROUPS ug ON ug.USERNAME = u.USERNAME "
                    + "LEFT JOIN WL_GROUPS g ON g.GROUPNAME = ug.GROUPNAME AND g.SHOW_IN_UI = 1 "
                    + "WHERE u.SHOW_IN_UI = 1 "
                    + "GROUP BY u.USERNAME, u.USER_DISPLAY_NAME, u.DEPARTMENT "
                    + "ORDER BY u.USERNAME";

            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    WlUserListRecord record = new WlUserListRecord();
                    record.setUsername(resultSet.getString("USERNAME"));
                    record.setDisplayName(resultSet.getString("USER_DISPLAY_NAME"));
                    record.setDepartment(resultSet.getString("DEPARTMENT"));
                    if (hasBranch) {
                        record.setBranch(resultSet.getString("BRANCH"));
                    }
                    record.setGroupsCount(resultSet.getInt("GROUPS_COUNT"));
                    values.add(record);
                }
            }
        }
        return values;
    }

    @Override
    public WlUserRecord findUser(String username) throws SQLException {
        try (Connection connection = openConnection()) {
            ensureBranchColumn(connection);
            ensureUserShowInUiColumn(connection);
            try (PreparedStatement statement = connection.prepareStatement(
                    hasBranchColumn(connection)
                            ? "SELECT USERNAME, USER_DISPLAY_NAME, EMAIL, MOBILE, DESCRIPTION, DEPARTMENT, BRANCH, JOB_TITLE, "
                            + "APP_PASSWORD_HASH, STATUS, IS_LOCKED, SHOW_IN_UI FROM WL_USERS WHERE USERNAME=?"
                            : "SELECT USERNAME, USER_DISPLAY_NAME, EMAIL, MOBILE, DESCRIPTION, DEPARTMENT, JOB_TITLE, "
                            + "APP_PASSWORD_HASH, STATUS, IS_LOCKED, SHOW_IN_UI FROM WL_USERS WHERE USERNAME=?")) {
                statement.setString(1, username);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    WlUserRecord record = new WlUserRecord();
                    record.setUsername(resultSet.getString("USERNAME"));
                    record.setDisplayName(resultSet.getString("USER_DISPLAY_NAME"));
                    record.setEmail(resultSet.getString("EMAIL"));
                    record.setMobile(resultSet.getString("MOBILE"));
                    record.setDescription(resultSet.getString("DESCRIPTION"));
                    record.setDepartment(resultSet.getString("DEPARTMENT"));
                    if (hasBranchColumn(connection)) {
                        record.setBranch(resultSet.getString("BRANCH"));
                    }
                    record.setJobTitle(resultSet.getString("JOB_TITLE"));
                    record.setAppPasswordHash(resultSet.getString("APP_PASSWORD_HASH"));
                    record.setStatus(resultSet.getString("STATUS"));
                    record.setLocked(resultSet.getInt("IS_LOCKED") == 1);
                    record.setShowInUi(resultSet.getInt("SHOW_IN_UI") == 1);
                    return record;
                }
            }
        }
    }

    private boolean hasBranchColumn(Connection connection) throws SQLException {
        if (branchColumnAvailable != null) {
            return branchColumnAvailable.booleanValue();
        }

        synchronized (this) {
            if (branchColumnAvailable != null) {
                return branchColumnAvailable.booleanValue();
            }

            String sql = "SELECT 1 FROM USER_TAB_COLUMNS WHERE TABLE_NAME = 'WL_USERS' AND COLUMN_NAME = 'BRANCH'";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                branchColumnAvailable = Boolean.valueOf(resultSet.next());
                return branchColumnAvailable.booleanValue();
            }
        }
    }

    private void ensureBranchColumn(Connection connection) throws SQLException {
        if (hasBranchColumn(connection)) {
            return;
        }

        synchronized (this) {
            if (hasBranchColumn(connection)) {
                return;
            }
            try (PreparedStatement statement = connection.prepareStatement("ALTER TABLE WL_USERS ADD BRANCH VARCHAR2(128)")) {
                statement.executeUpdate();
                branchColumnAvailable = Boolean.TRUE;
                log.info("Schema auto-fix applied: added WL_USERS.BRANCH");
            } catch (SQLException ex) {
                if (isColumnAlreadyExistsError(ex)) {
                    branchColumnAvailable = Boolean.TRUE;
                    log.info("Schema check detected existing WL_USERS.BRANCH");
                    return;
                }
                log.warn("Unable to auto-add WL_USERS.BRANCH. Continuing without BRANCH column support.", ex);
                branchColumnAvailable = Boolean.FALSE;
            }
        }
    }

    private static boolean isColumnAlreadyExistsError(SQLException ex) {
        return ex.getErrorCode() == 1430;
    }

    @Override
    public void upsertGroup(WlGroupRecord group) throws SQLException {
        try (Connection connection = openConnection()) {
            ensureGroupShowInUiColumn(connection);
        }
        upsertSimpleEntityWithVisibility(
                "UPDATE WL_GROUPS SET DESCRIPTION=?, STATUS=?, SHOW_IN_UI=?, UPDATED_AT=? WHERE GROUPNAME=?",
                "INSERT INTO WL_GROUPS (GROUPNAME, DESCRIPTION, STATUS, SHOW_IN_UI, CREATED_AT, UPDATED_AT) VALUES (?,?,?,?,?,?)",
                group.getGroupName(),
                group.getDescription(),
                group.getStatus(),
                group.isShowInUi()
        );
    }

    @Override
    public void deleteGroup(String groupName) throws SQLException {
        executeSingleParamDelete("DELETE FROM WL_GROUPS WHERE GROUPNAME=?", groupName);
    }

    @Override
    public boolean groupExists(String groupName) throws SQLException {
        return exists("SELECT 1 FROM WL_GROUPS WHERE GROUPNAME=?", groupName);
    }

    @Override
    public List<String> listGroups() throws SQLException {
        return listSingleColumn("SELECT GROUPNAME FROM WL_GROUPS ORDER BY GROUPNAME");
    }

    @Override
    public List<String> listVisibleGroups() throws SQLException {
        try (Connection connection = openConnection()) {
            ensureGroupShowInUiColumn(connection);
        }
        return listSingleColumn("SELECT GROUPNAME FROM WL_GROUPS WHERE SHOW_IN_UI = 1 ORDER BY GROUPNAME");
    }

    @Override
    public WlGroupRecord findGroup(String groupName) throws SQLException {
        try (Connection connection = openConnection()) {
            ensureGroupShowInUiColumn(connection);
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT GROUPNAME, DESCRIPTION, STATUS, SHOW_IN_UI FROM WL_GROUPS WHERE GROUPNAME=?")) {
                statement.setString(1, groupName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    WlGroupRecord record = new WlGroupRecord();
                    record.setGroupName(resultSet.getString("GROUPNAME"));
                    record.setDescription(resultSet.getString("DESCRIPTION"));
                    record.setStatus(resultSet.getString("STATUS"));
                    record.setShowInUi(resultSet.getInt("SHOW_IN_UI") == 1);
                    return record;
                }
            }
        }
    }

    @Override
    public void upsertRole(WlRoleRecord role) throws SQLException {
        upsertSimpleEntity(
                "UPDATE WL_ROLES SET DESCRIPTION=?, STATUS=?, UPDATED_AT=? WHERE ROLENAME=?",
                "INSERT INTO WL_ROLES (ROLENAME, DESCRIPTION, STATUS, CREATED_AT, UPDATED_AT) VALUES (?,?,?,?,?)",
                role.getRoleName(),
                role.getDescription(),
                role.getStatus()
        );
    }

    @Override
    public void deleteRole(String roleName) throws SQLException {
        executeSingleParamDelete("DELETE FROM WL_ROLES WHERE ROLENAME=?", roleName);
    }

    @Override
    public boolean roleExists(String roleName) throws SQLException {
        return exists("SELECT 1 FROM WL_ROLES WHERE ROLENAME=?", roleName);
    }

    @Override
    public List<String> listRoles() throws SQLException {
        return listSingleColumn("SELECT ROLENAME FROM WL_ROLES ORDER BY ROLENAME");
    }

    @Override
    public void addUserToGroup(String username, String groupName) throws SQLException {
        upsertMembership(
                "UPDATE WL_USER_GROUPS SET CREATED_AT=? WHERE USERNAME=? AND GROUPNAME=?",
                "INSERT INTO WL_USER_GROUPS (USERNAME, GROUPNAME, CREATED_AT) VALUES (?,?,?)",
                username, groupName
        );
    }

    @Override
    public void removeUserFromGroup(String username, String groupName) throws SQLException {
        executeTwoParamDelete("DELETE FROM WL_USER_GROUPS WHERE USERNAME=? AND GROUPNAME=?", username, groupName);
    }

    @Override
    public void addRoleToGroup(String roleName, String groupName) throws SQLException {
        upsertMembership(
                "UPDATE WL_ROLE_GROUPS SET CREATED_AT=? WHERE ROLENAME=? AND GROUPNAME=?",
                "INSERT INTO WL_ROLE_GROUPS (ROLENAME, GROUPNAME, CREATED_AT) VALUES (?,?,?)",
                roleName, groupName
        );
    }

    @Override
    public void removeRoleFromGroup(String roleName, String groupName) throws SQLException {
        executeTwoParamDelete("DELETE FROM WL_ROLE_GROUPS WHERE ROLENAME=? AND GROUPNAME=?", roleName, groupName);
    }

    @Override
    public WlAppUserRecord findAppLoginUser(String username) throws SQLException {
        try (Connection connection = openConnection()) {
            ensureAppUsersTable(connection);
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT USERNAME, PASSWORD_HASH, IS_ACTIVE, IS_LOCKED FROM WL_APP_USERS WHERE USERNAME=?")) {
                statement.setString(1, username);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    WlAppUserRecord record = new WlAppUserRecord();
                    record.setUsername(resultSet.getString("USERNAME"));
                    record.setPasswordHash(resultSet.getString("PASSWORD_HASH"));
                    record.setActive(resultSet.getInt("IS_ACTIVE") == 1);
                    record.setLocked(resultSet.getInt("IS_LOCKED") == 1);
                    return record;
                }
            }
        }
    }

    private void upsertSimpleEntity(String updateSql, String insertSql, String key, String description, String status)
            throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection connection = openConnection()) {
            int updated;
            try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                update.setString(1, description);
                update.setString(2, defaultStatus(status));
                update.setTimestamp(3, now);
                update.setString(4, key);
                updated = update.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setString(1, key);
                    insert.setString(2, description);
                    insert.setString(3, defaultStatus(status));
                    insert.setTimestamp(4, now);
                    insert.setTimestamp(5, now);
                    insert.executeUpdate();
                }
            }
        }
    }

    private void upsertSimpleEntityWithVisibility(
            String updateSql,
            String insertSql,
            String key,
            String description,
            String status,
            boolean showInUi)
            throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection connection = openConnection()) {
            int updated;
            try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                update.setString(1, description);
                update.setString(2, defaultStatus(status));
                update.setInt(3, showInUi ? 1 : 0);
                update.setTimestamp(4, now);
                update.setString(5, key);
                updated = update.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setString(1, key);
                    insert.setString(2, description);
                    insert.setString(3, defaultStatus(status));
                    insert.setInt(4, showInUi ? 1 : 0);
                    insert.setTimestamp(5, now);
                    insert.setTimestamp(6, now);
                    insert.executeUpdate();
                }
            }
        }
    }

    private boolean hasUserShowInUiColumn(Connection connection) throws SQLException {
        if (userShowInUiColumnAvailable != null) {
            return userShowInUiColumnAvailable.booleanValue();
        }

        synchronized (this) {
            if (userShowInUiColumnAvailable != null) {
                return userShowInUiColumnAvailable.booleanValue();
            }
            userShowInUiColumnAvailable = Boolean.valueOf(hasColumn(connection, "WL_USERS", "SHOW_IN_UI"));
            return userShowInUiColumnAvailable.booleanValue();
        }
    }

    private boolean hasGroupShowInUiColumn(Connection connection) throws SQLException {
        if (groupShowInUiColumnAvailable != null) {
            return groupShowInUiColumnAvailable.booleanValue();
        }

        synchronized (this) {
            if (groupShowInUiColumnAvailable != null) {
                return groupShowInUiColumnAvailable.booleanValue();
            }
            groupShowInUiColumnAvailable = Boolean.valueOf(hasColumn(connection, "WL_GROUPS", "SHOW_IN_UI"));
            return groupShowInUiColumnAvailable.booleanValue();
        }
    }

    private void ensureUserShowInUiColumn(Connection connection) throws SQLException {
        if (hasUserShowInUiColumn(connection)) {
            return;
        }

        synchronized (this) {
            if (hasUserShowInUiColumn(connection)) {
                return;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "ALTER TABLE WL_USERS ADD SHOW_IN_UI NUMBER(1, 0) DEFAULT 1 NOT NULL")) {
                statement.executeUpdate();
                userShowInUiColumnAvailable = Boolean.TRUE;
                try (PreparedStatement addConstraint = connection.prepareStatement(
                        "ALTER TABLE WL_USERS ADD CONSTRAINT CK_WL_USERS_SHOW_IN_UI CHECK (SHOW_IN_UI IN (0, 1))")) {
                    addConstraint.executeUpdate();
                } catch (SQLException ignored) {
                    // Ignore if constraint already exists.
                }
                log.info("Schema auto-fix applied: added WL_USERS.SHOW_IN_UI");
            } catch (SQLException ex) {
                if (isColumnAlreadyExistsError(ex)) {
                    userShowInUiColumnAvailable = Boolean.TRUE;
                    log.info("Schema check detected existing WL_USERS.SHOW_IN_UI");
                    return;
                }
                throw ex;
            }
        }
    }

    private void ensureGroupShowInUiColumn(Connection connection) throws SQLException {
        if (hasGroupShowInUiColumn(connection)) {
            return;
        }

        synchronized (this) {
            if (hasGroupShowInUiColumn(connection)) {
                return;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "ALTER TABLE WL_GROUPS ADD SHOW_IN_UI NUMBER(1, 0) DEFAULT 1 NOT NULL")) {
                statement.executeUpdate();
                groupShowInUiColumnAvailable = Boolean.TRUE;
                try (PreparedStatement addConstraint = connection.prepareStatement(
                        "ALTER TABLE WL_GROUPS ADD CONSTRAINT CK_WL_GROUPS_SHOW_IN_UI CHECK (SHOW_IN_UI IN (0, 1))")) {
                    addConstraint.executeUpdate();
                } catch (SQLException ignored) {
                    // Ignore if constraint already exists.
                }
                log.info("Schema auto-fix applied: added WL_GROUPS.SHOW_IN_UI");
            } catch (SQLException ex) {
                if (isColumnAlreadyExistsError(ex)) {
                    groupShowInUiColumnAvailable = Boolean.TRUE;
                    log.info("Schema check detected existing WL_GROUPS.SHOW_IN_UI");
                    return;
                }
                throw ex;
            }
        }
    }

    private boolean hasColumn(Connection connection, String tableName, String columnName) throws SQLException {
        String sql = "SELECT 1 FROM USER_TAB_COLUMNS WHERE TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            statement.setString(2, columnName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean hasAppUsersTable(Connection connection) throws SQLException {
        if (appUsersTableAvailable != null) {
            return appUsersTableAvailable.booleanValue();
        }
        synchronized (this) {
            if (appUsersTableAvailable != null) {
                return appUsersTableAvailable.booleanValue();
            }
            String sql = "SELECT 1 FROM USER_TABLES WHERE TABLE_NAME = 'WL_APP_USERS'";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                appUsersTableAvailable = Boolean.valueOf(resultSet.next());
                return appUsersTableAvailable.booleanValue();
            }
        }
    }

    private void ensureAppUsersTable(Connection connection) throws SQLException {
        if (hasAppUsersTable(connection)) {
            return;
        }
        synchronized (this) {
            if (hasAppUsersTable(connection)) {
                return;
            }
            try (PreparedStatement create = connection.prepareStatement(
                    "CREATE TABLE WL_APP_USERS ("
                            + "USERNAME VARCHAR2(128) NOT NULL, "
                            + "PASSWORD_HASH VARCHAR2(255) NOT NULL, "
                            + "IS_ACTIVE NUMBER(1, 0) DEFAULT 1 NOT NULL, "
                            + "IS_LOCKED NUMBER(1, 0) DEFAULT 0 NOT NULL, "
                            + "LAST_LOGIN_AT TIMESTAMP(6), "
                            + "CREATED_AT TIMESTAMP(6) DEFAULT SYSTIMESTAMP NOT NULL, "
                            + "UPDATED_AT TIMESTAMP(6) DEFAULT SYSTIMESTAMP NOT NULL, "
                            + "CONSTRAINT PK_WL_APP_USERS PRIMARY KEY (USERNAME), "
                            + "CONSTRAINT CK_WL_APP_USERS_ACTIVE CHECK (IS_ACTIVE IN (0, 1)), "
                            + "CONSTRAINT CK_WL_APP_USERS_LOCKED CHECK (IS_LOCKED IN (0, 1))"
                            + ")")) {
                create.executeUpdate();
                appUsersTableAvailable = Boolean.TRUE;
                log.info("Schema auto-fix applied: created WL_APP_USERS");
            }
        }
    }

    private void upsertMembership(String updateSql, String insertSql, String left, String right) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection connection = openConnection()) {
            int updated;
            try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                update.setTimestamp(1, now);
                update.setString(2, left);
                update.setString(3, right);
                updated = update.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setString(1, left);
                    insert.setString(2, right);
                    insert.setTimestamp(3, now);
                    insert.executeUpdate();
                }
            }
        }
    }

    private void executeSingleParamDelete(String sql, String value) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.executeUpdate();
        }
    }

    private void executeTwoParamDelete(String sql, String first, String second) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            statement.setString(2, second);
            statement.executeUpdate();
        }
    }

    private boolean exists(String sql, String key) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private List<String> listSingleColumn(String sql) throws SQLException {
        List<String> values = new ArrayList<String>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                values.add(resultSet.getString(1));
            }
        }
        return values;
    }

    private Connection openConnection() throws SQLException {
        String url = trim(properties.getUrl());
        String username = trim(properties.getUsername());
        String password = trim(properties.getPassword());

        if (url == null || username == null || password == null) {
            throw new IllegalStateException(
                    "sync.db.url, sync.db.username and sync.db.password must be configured when sync.db.enabled=true");
        }
        return DriverManager.getConnection(url, username, password);
    }

    private static String defaultStatus(String status) {
        String value = trim(status);
        return value == null ? "ACTIVE" : value;
    }

    private static String trim(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
