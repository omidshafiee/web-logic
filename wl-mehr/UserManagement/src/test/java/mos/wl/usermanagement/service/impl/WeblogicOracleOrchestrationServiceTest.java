package mos.wl.usermanagement.service.impl;

import mos.wl.usermanagement.service.UmService;
import mos.wl.usermanagement.service.SyncOracleResult;
import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlGroupRecord;
import mos.wl.usermanagement.sync.model.WlAppUserRecord;
import mos.wl.usermanagement.sync.model.WlRoleRecord;
import mos.wl.usermanagement.sync.model.WlUserListRecord;
import mos.wl.usermanagement.sync.model.WlUserRecord;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class WeblogicOracleOrchestrationServiceTest {

    @Test
    void createUserShouldRollbackWeblogicWhenDbSyncFails() throws Exception {
        FakeBackendUmService backend = new FakeBackendUmService();
        FakeOracleIdentityDal dal = new FakeOracleIdentityDal();
        dal.failOnUpsertUser = true;

        WeblogicOracleOrchestrationService service = new WeblogicOracleOrchestrationService(
                backend, enabledSyncProperties(), Optional.<OracleIdentityDal>of(dal));

        try {
            service.createUser("rollback.user", "pwd", "desc");
            fail("Expected DB sync failure");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("rolled back"));
        }

        assertTrue(!backend.userExists("rollback.user"), "User must be rolled back in WebLogic backend");
    }

    @Test
    void deleteUserShouldRaiseCompensationWarningWhenDbFails() throws Exception {
        FakeBackendUmService backend = new FakeBackendUmService();
        backend.createUser("delete.user", "pwd", "desc");
        FakeOracleIdentityDal dal = new FakeOracleIdentityDal();
        dal.failOnDeleteUser = true;

        WeblogicOracleOrchestrationService service = new WeblogicOracleOrchestrationService(
                backend, enabledSyncProperties(), Optional.<OracleIdentityDal>of(dal));

        try {
            service.deleteUser("delete.user");
            fail("Expected DB sync failure");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("not safely reversible"));
        }
    }

    @Test
    void stressSyncFlowShouldKeepDalAlignedWithBackend() throws Exception {
        FakeBackendUmService backend = new FakeBackendUmService();
        FakeOracleIdentityDal dal = new FakeOracleIdentityDal();

        WeblogicOracleOrchestrationService service = new WeblogicOracleOrchestrationService(
                backend, enabledSyncProperties(), Optional.<OracleIdentityDal>of(dal));

        for (int i = 0; i < 100; i++) {
            String username = "user" + i;
            String group = "group" + (i % 10);

            service.createGroup(group, "g-" + group);
            service.createUser(username, "pass" + i, "d-" + username);
            service.addUserToGroup(group, username);
            service.removeUserFromGroup(group, username);
            service.deleteUser(username);
        }

        assertEquals(10, backend.listGroups().size(), "All shared groups should remain in backend");
        assertEquals(10, dal.listGroups().size(), "All shared groups should remain in DB DAL");
        assertEquals(0, dal.listUsers().size(), "No users should remain in DB DAL after deletion");
        assertEquals(0, backend.listUsers().size(), "No users should remain in backend after deletion");
    }

    @Test
    void syncOracleFromWeblogicShouldUpsertUsersGroupsRolesAndMemberships() throws Exception {
        FakeBackendUmService backend = new FakeBackendUmService();
        backend.createGroup("grp-existing", "from-webLogic");
        backend.createGroup("grp-new", "from-webLogic");
        backend.createRole("role-existing", "from-webLogic");
        backend.createRole("role-new", "from-webLogic");
        backend.createUser("user-existing", "pwd", "web-desc");
        backend.createUser("user-new", "pwd", "web-desc");
        backend.addUserToGroup("grp-existing", "user-existing");
        backend.addUserToGroup("grp-new", "user-new");

        FakeOracleIdentityDal dal = new FakeOracleIdentityDal();
        WlUserRecord existingUser = new WlUserRecord();
        existingUser.setUsername("user-existing");
        dal.upsertUser(existingUser);
        WlGroupRecord existingGroup = new WlGroupRecord();
        existingGroup.setGroupName("grp-existing");
        dal.upsertGroup(existingGroup);
        WlRoleRecord existingRole = new WlRoleRecord();
        existingRole.setRoleName("role-existing");
        dal.upsertRole(existingRole);

        WeblogicOracleOrchestrationService service = new WeblogicOracleOrchestrationService(
                backend, enabledSyncProperties(), Optional.<OracleIdentityDal>of(dal));

        SyncOracleResult result = service.syncOracleFromWeblogic();

        assertEquals(backend.listUsers().size(), result.getUsersSynced());
        assertEquals(backend.listGroups().size(), result.getGroupsSynced());
        assertEquals(backend.listRoles().size(), result.getRolesSynced());
        assertEquals(2, result.getMembershipsSynced());

        assertTrue(dal.userExists("user-existing"));
        assertTrue(dal.userExists("user-new"));
        assertTrue(dal.groupExists("grp-existing"));
        assertTrue(dal.groupExists("grp-new"));
        assertEquals("from-webLogic", dal.findGroup("grp-existing").getDescription());
        assertEquals("from-webLogic", dal.findGroup("grp-new").getDescription());
        assertTrue(dal.roleExists("role-existing"));
        assertTrue(dal.roleExists("role-new"));
        assertTrue(dal.userGroupPairs.contains("user-existing->grp-existing"));
        assertTrue(dal.userGroupPairs.contains("user-new->grp-new"));
    }

    private static SyncDbProperties enabledSyncProperties() {
        SyncDbProperties properties = new SyncDbProperties();
        properties.setEnabled(true);
        properties.setUrl("jdbc:oracle:thin:@//192.168.50.135:1521/ORCLPDB");
        properties.setUsername("omid");
        properties.setPassword("omid123");
        return properties;
    }

    private static class FakeBackendUmService implements UmService {
        private final Set<String> users = new HashSet<String>();
        private final Set<String> groups = new HashSet<String>();
        private final Map<String, Set<String>> groupMembers = new HashMap<String, Set<String>>();
        private final Map<String, String> userDescriptions = new HashMap<String, String>();
        private final Map<String, String> groupDescriptions = new HashMap<String, String>();

        @Override
        public boolean isBackendAvailable() {
            return true;
        }

        @Override
        public List<String> listUsers() {
            return toSortedList(users);
        }

        @Override
        public boolean userExists(String username) {
            return users.contains(username);
        }

        @Override
        public String getUserDescription(String username) {
            return userDescriptions.containsKey(username) ? userDescriptions.get(username) : "";
        }

        @Override
        public List<String> listGroupsForUser(String username) {
            List<String> result = new ArrayList<String>();
            for (Map.Entry<String, Set<String>> entry : groupMembers.entrySet()) {
                if (entry.getValue().contains(username)) {
                    result.add(entry.getKey());
                }
            }
            Collections.sort(result);
            return result;
        }

        @Override
        public List<String> listGroups() {
            return toSortedList(groups);
        }

        @Override
        public boolean groupExists(String groupName) {
            return groups.contains(groupName);
        }

        @Override
        public String getGroupDescription(String groupName) {
            return groupDescriptions.containsKey(groupName) ? groupDescriptions.get(groupName) : "";
        }

        @Override
        public List<String> listRoles() {
            return toSortedList(groups);
        }

        @Override
        public void createRole(String roleName, String description) {
            createGroup(roleName, description);
        }

        @Override
        public void deleteRole(String roleName) {
            deleteGroup(roleName);
        }

        @Override
        public void createUser(String username, String password, String description) {
            users.add(username);
            userDescriptions.put(username, description);
        }

        @Override
        public void deleteUser(String username) {
            users.remove(username);
            userDescriptions.remove(username);
            for (Set<String> members : groupMembers.values()) {
                members.remove(username);
            }
        }

        @Override
        public void resetPasswordAsAdmin(String username, String newPassword) {
        }

        @Override
        public void changeUserPassword(String username, String oldPassword, String newPassword) {
        }

        @Override
        public void createGroup(String groupName, String description) {
            groups.add(groupName);
            groupDescriptions.put(groupName, description);
            if (!groupMembers.containsKey(groupName)) {
                groupMembers.put(groupName, new HashSet<String>());
            }
        }

        @Override
        public void deleteGroup(String groupName) {
            groups.remove(groupName);
            groupDescriptions.remove(groupName);
            groupMembers.remove(groupName);
        }

        @Override
        public void addUserToGroup(String groupName, String username) {
            if (!groupMembers.containsKey(groupName)) {
                groupMembers.put(groupName, new HashSet<String>());
            }
            groupMembers.get(groupName).add(username);
        }

        @Override
        public void removeUserFromGroup(String groupName, String username) {
            if (groupMembers.containsKey(groupName)) {
                groupMembers.get(groupName).remove(username);
            }
        }

        @Override
        public List<String> listUsersInGroup(String groupName) {
            if (!groupMembers.containsKey(groupName)) {
                return Collections.emptyList();
            }
            return toSortedList(groupMembers.get(groupName));
        }

        @Override
        public SyncOracleResult syncOracleFromWeblogic() {
            return new SyncOracleResult(0, 0, 0, 0);
        }

        private static List<String> toSortedList(Set<String> input) {
            List<String> out = new ArrayList<String>(input);
            Collections.sort(out);
            return out;
        }
    }

    private static class FakeOracleIdentityDal implements OracleIdentityDal {
        private final Set<String> users = new HashSet<String>();
        private final Set<String> groups = new HashSet<String>();
        private final Set<String> roles = new HashSet<String>();
        private final Map<String, String> groupDescriptions = new HashMap<String, String>();
        private final Set<String> userGroupPairs = new HashSet<String>();
        private final Set<String> roleGroupPairs = new HashSet<String>();

        boolean failOnUpsertUser;
        boolean failOnDeleteUser;

        @Override
        public void upsertUser(WlUserRecord user) throws SQLException {
            if (failOnUpsertUser) {
                throw new SQLException("Simulated upsert user failure");
            }
            users.add(user.getUsername());
        }

        @Override
        public void deleteUser(String username) throws SQLException {
            if (failOnDeleteUser) {
                throw new SQLException("Simulated delete user failure");
            }
            users.remove(username);
            removePairsByPrefix(userGroupPairs, username + "->");
        }

        @Override
        public boolean userExists(String username) {
            return users.contains(username);
        }

        @Override
        public List<String> listUsers() {
            return toSortedList(users);
        }

        @Override
        public List<String> listVisibleUsers() {
            return toSortedList(users);
        }

        @Override
        public List<WlUserListRecord> listUsersWithGroupCounts() {
            List<WlUserListRecord> rows = new ArrayList<WlUserListRecord>();
            for (String username : toSortedList(users)) {
                WlUserListRecord row = new WlUserListRecord();
                row.setUsername(username);
                row.setDisplayName(username);
                row.setGroupsCount(countUserGroups(username));
                rows.add(row);
            }
            return rows;
        }

        @Override
        public WlUserRecord findUser(String username) {
            if (!users.contains(username)) {
                return null;
            }
            WlUserRecord record = new WlUserRecord();
            record.setUsername(username);
            record.setDisplayName(username);
            record.setStatus("ACTIVE");
            record.setLocked(false);
            return record;
        }

        @Override
        public void upsertGroup(WlGroupRecord group) {
            groups.add(group.getGroupName());
            groupDescriptions.put(group.getGroupName(), group.getDescription());
        }

        @Override
        public void deleteGroup(String groupName) {
            groups.remove(groupName);
            groupDescriptions.remove(groupName);
            removePairsBySuffix(userGroupPairs, "->" + groupName);
            removePairsBySuffix(roleGroupPairs, "->" + groupName);
        }

        @Override
        public boolean groupExists(String groupName) {
            return groups.contains(groupName);
        }

        @Override
        public List<String> listGroups() {
            return toSortedList(groups);
        }

        @Override
        public List<String> listVisibleGroups() {
            return toSortedList(groups);
        }

        @Override
        public WlGroupRecord findGroup(String groupName) {
            if (!groups.contains(groupName)) {
                return null;
            }
            WlGroupRecord record = new WlGroupRecord();
            record.setGroupName(groupName);
            record.setDescription(groupDescriptions.get(groupName));
            record.setStatus("ACTIVE");
            record.setShowInUi(true);
            return record;
        }

        @Override
        public void upsertRole(WlRoleRecord role) {
            roles.add(role.getRoleName());
        }

        @Override
        public void deleteRole(String roleName) {
            roles.remove(roleName);
            removePairsByPrefix(roleGroupPairs, roleName + "->");
        }

        @Override
        public boolean roleExists(String roleName) {
            return roles.contains(roleName);
        }

        @Override
        public List<String> listRoles() {
            return toSortedList(roles);
        }

        @Override
        public void addUserToGroup(String username, String groupName) throws SQLException {
            if (!users.contains(username)) {
                throw new SQLException("FK_WL_UG_USER violated - parent user not found");
            }
            if (!groups.contains(groupName)) {
                throw new SQLException("FK_WL_UG_GROUP violated - parent group not found");
            }
            userGroupPairs.add(username + "->" + groupName);
        }

        @Override
        public void removeUserFromGroup(String username, String groupName) {
            userGroupPairs.remove(username + "->" + groupName);
        }

        @Override
        public void addRoleToGroup(String roleName, String groupName) {
            roleGroupPairs.add(roleName + "->" + groupName);
        }

        @Override
        public void removeRoleFromGroup(String roleName, String groupName) {
            roleGroupPairs.remove(roleName + "->" + groupName);
        }

        @Override
        public WlAppUserRecord findAppLoginUser(String username) {
            return null;
        }

        private static void removePairsByPrefix(Set<String> pairs, String prefix) {
            List<String> toRemove = new ArrayList<String>();
            for (String value : pairs) {
                if (value.startsWith(prefix)) {
                    toRemove.add(value);
                }
            }
            pairs.removeAll(toRemove);
        }

        private static void removePairsBySuffix(Set<String> pairs, String suffix) {
            List<String> toRemove = new ArrayList<String>();
            for (String value : pairs) {
                if (value.endsWith(suffix)) {
                    toRemove.add(value);
                }
            }
            pairs.removeAll(toRemove);
        }

        private static List<String> toSortedList(Set<String> input) {
            List<String> out = new ArrayList<String>(input);
            Collections.sort(out);
            return out;
        }

        private int countUserGroups(String username) {
            int count = 0;
            for (String pair : userGroupPairs) {
                if (pair.startsWith(username + "->")) {
                    count++;
                }
            }
            return count;
        }
    }
}
