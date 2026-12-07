package mos.wl.usermanagement.sync.dal;

import mos.wl.usermanagement.sync.model.WlGroupRecord;
import mos.wl.usermanagement.sync.model.WlAppUserRecord;
import mos.wl.usermanagement.sync.model.WlRoleRecord;
import mos.wl.usermanagement.sync.model.WlUserListRecord;
import mos.wl.usermanagement.sync.model.WlUserRecord;

import java.sql.SQLException;
import java.util.List;

public interface OracleIdentityDal {

    void upsertUser(WlUserRecord user) throws SQLException;

    void deleteUser(String username) throws SQLException;

    boolean userExists(String username) throws SQLException;

    List<String> listUsers() throws SQLException;

    List<String> listVisibleUsers() throws SQLException;

    List<WlUserListRecord> listUsersWithGroupCounts() throws SQLException;

    WlUserRecord findUser(String username) throws SQLException;

    void upsertGroup(WlGroupRecord group) throws SQLException;

    void deleteGroup(String groupName) throws SQLException;

    boolean groupExists(String groupName) throws SQLException;

    List<String> listGroups() throws SQLException;

    List<String> listVisibleGroups() throws SQLException;

    WlGroupRecord findGroup(String groupName) throws SQLException;

    void upsertRole(WlRoleRecord role) throws SQLException;

    void deleteRole(String roleName) throws SQLException;

    boolean roleExists(String roleName) throws SQLException;

    List<String> listRoles() throws SQLException;

    void addUserToGroup(String username, String groupName) throws SQLException;

    void removeUserFromGroup(String username, String groupName) throws SQLException;

    void addRoleToGroup(String roleName, String groupName) throws SQLException;

    void removeRoleFromGroup(String roleName, String groupName) throws SQLException;

    WlAppUserRecord findAppLoginUser(String username) throws SQLException;
}
