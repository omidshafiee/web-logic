package mos.wl.usermanagement.service.impl;

import mos.wl.usermanagement.service.UmService;
import mos.wl.usermanagement.service.SyncOracleResult;
import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlGroupRecord;
import mos.wl.usermanagement.sync.model.WlRoleRecord;
import mos.wl.usermanagement.sync.model.WlUserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;

@Service("weblogicUmService")
@Primary
public class WeblogicOracleOrchestrationService implements UmService {

    private static final Logger log = LoggerFactory.getLogger(WeblogicOracleOrchestrationService.class);

    private final UmService weblogicBackend;
    private final SyncDbProperties syncDbProperties;
    private final Optional<OracleIdentityDal> oracleDalOptional;

    public WeblogicOracleOrchestrationService(
            @Qualifier("weblogicBackendUmService") UmService weblogicBackend,
            SyncDbProperties syncDbProperties,
            Optional<OracleIdentityDal> oracleDalOptional) {
        this.weblogicBackend = weblogicBackend;
        this.syncDbProperties = syncDbProperties;
        this.oracleDalOptional = oracleDalOptional;
    }

    @Override
    public boolean isBackendAvailable() {
        return weblogicBackend.isBackendAvailable();
    }

    @Override
    public List<String> listUsers() throws Exception {
        return weblogicBackend.listUsers();
    }

    @Override
    public boolean userExists(String username) throws Exception {
        return weblogicBackend.userExists(username);
    }

    @Override
    public String getUserDescription(String username) throws Exception {
        return weblogicBackend.getUserDescription(username);
    }

    @Override
    public List<String> listGroupsForUser(String username) throws Exception {
        return weblogicBackend.listGroupsForUser(username);
    }

    @Override
    public List<String> listGroups() throws Exception {
        return weblogicBackend.listGroups();
    }

    @Override
    public boolean groupExists(String groupName) throws Exception {
        return weblogicBackend.groupExists(groupName);
    }

    @Override
    public String getGroupDescription(String groupName) throws Exception {
        return weblogicBackend.getGroupDescription(groupName);
    }

    @Override
    public List<String> listRoles() throws Exception {
        return weblogicBackend.listRoles();
    }

    @Override
    public void createRole(String roleName, String description) throws Exception {
        weblogicBackend.createRole(roleName, description);
        try {
            syncCreateOrUpdateRole(roleName, description);
        } catch (Exception dbException) {
            rollback("createRole", roleName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.deleteRole(roleName);
                }
            });
        }
    }

    @Override
    public void deleteRole(String roleName) throws Exception {
        weblogicBackend.deleteRole(roleName);
        try {
            syncDeleteRole(roleName);
        } catch (Exception dbException) {
            rollback("deleteRole", roleName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.createRole(roleName, "Rollback recreation after DB failure");
                }
            });
        }
    }

    @Override
    public void createUser(String username, String password, String description) throws Exception {
        weblogicBackend.createUser(username, password, description);
        try {
            syncCreateOrUpdateUser(username, description);
        } catch (Exception dbException) {
            rollback("createUser", username, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.deleteUser(username);
                }
            });
        }
    }

    @Override
    public void deleteUser(String username) throws Exception {
        weblogicBackend.deleteUser(username);
        try {
            syncDeleteUser(username);
        } catch (Exception dbException) {
            throw new IllegalStateException(
                    "Database synchronization failed after WebLogic user deletion for '" + username
                            + "'. This operation is not safely reversible because original password is unavailable.",
                    dbException);
        }
    }

    @Override
    public void resetPasswordAsAdmin(String username, String newPassword) throws Exception {
        weblogicBackend.resetPasswordAsAdmin(username, newPassword);
        syncCreateOrUpdateUser(username, safeDescription(username));
    }

    @Override
    public void changeUserPassword(String username, String oldPassword, String newPassword) throws Exception {
        weblogicBackend.changeUserPassword(username, oldPassword, newPassword);
        syncCreateOrUpdateUser(username, safeDescription(username));
    }

    @Override
    public void createGroup(String groupName, String description) throws Exception {
        weblogicBackend.createGroup(groupName, description);
        try {
            syncCreateOrUpdateGroup(groupName, description);
        } catch (Exception dbException) {
            rollback("createGroup", groupName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.deleteGroup(groupName);
                }
            });
        }
    }

    @Override
    public void deleteGroup(String groupName) throws Exception {
        weblogicBackend.deleteGroup(groupName);
        try {
            syncDeleteGroup(groupName);
        } catch (Exception dbException) {
            rollback("deleteGroup", groupName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.createGroup(groupName, "Rollback recreation after DB failure");
                }
            });
        }
    }

    @Override
    public void addUserToGroup(String groupName, String username) throws Exception {
        weblogicBackend.addUserToGroup(groupName, username);
        try {
            syncAddUserToGroup(username, groupName);
        } catch (Exception dbException) {
            rollback("addUserToGroup", username + "->" + groupName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.removeUserFromGroup(groupName, username);
                }
            });
        }
    }

    @Override
    public void removeUserFromGroup(String groupName, String username) throws Exception {
        weblogicBackend.removeUserFromGroup(groupName, username);
        try {
            syncRemoveUserFromGroup(username, groupName);
        } catch (Exception dbException) {
            rollback("removeUserFromGroup", username + "->" + groupName, dbException, new RollbackAction() {
                @Override
                public void run() throws Exception {
                    weblogicBackend.addUserToGroup(groupName, username);
                }
            });
        }
    }

    @Override
    public List<String> listUsersInGroup(String groupName) throws Exception {
        return weblogicBackend.listUsersInGroup(groupName);
    }

    @Override
    public SyncOracleResult syncOracleFromWeblogic() throws Exception {
        OracleIdentityDal dal = requireDal();

        List<String> users = weblogicBackend.listUsers();
        List<String> groups = weblogicBackend.listGroups();
        List<String> roles = weblogicBackend.listRoles();
        Set<String> memberships = new HashSet<String>();

        for (String groupName : groups) {
            if (groupName == null || groupName.trim().isEmpty()) {
                continue;
            }
            syncCreateOrUpdateGroupWithDal(dal, groupName, safeGroupDescription(groupName));
        }

        for (String username : users) {
            if (username == null || username.trim().isEmpty()) {
                continue;
            }
            syncCreateOrUpdateUserWithDal(dal, username, safeDescription(username));
        }

        for (String roleName : roles) {
            if (roleName == null || roleName.trim().isEmpty()) {
                continue;
            }
            syncCreateOrUpdateRoleWithDal(dal, roleName, "Synchronized from WebLogic");
        }

        for (String username : users) {
            if (username == null || username.trim().isEmpty()) {
                continue;
            }
            List<String> userGroups = weblogicBackend.listGroupsForUser(username);
            for (String groupName : userGroups) {
                if (groupName == null || groupName.trim().isEmpty()) {
                    continue;
                }
                dal.addUserToGroup(username, groupName);
                memberships.add(username + "->" + groupName);
            }
        }

        log.info(
                "WebLogic-to-Oracle sync completed: users={}, groups={}, roles={}, memberships={}",
                Integer.valueOf(users.size()),
                Integer.valueOf(groups.size()),
                Integer.valueOf(roles.size()),
                Integer.valueOf(memberships.size()));

        return new SyncOracleResult(users.size(), groups.size(), roles.size(), memberships.size());
    }

    private void syncCreateOrUpdateUser(String username, String description) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        syncCreateOrUpdateUserWithDal(requireDal(), username, description);
    }

    private static void syncCreateOrUpdateUserWithDal(OracleIdentityDal dal, String username, String description) throws Exception {
        WlUserRecord record = new WlUserRecord();
        record.setUsername(username);
        record.setDisplayName(username);
        record.setDescription(description);
        record.setStatus("ACTIVE");
        record.setLocked(false);
        record.setShowInUi(shouldShowUserInUi(username));
        dal.upsertUser(record);
    }

    private void syncDeleteUser(String username) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        requireDal().deleteUser(username);
    }

    private void syncCreateOrUpdateGroup(String groupName, String description) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        syncCreateOrUpdateGroupWithDal(requireDal(), groupName, description);
    }

    private static void syncCreateOrUpdateGroupWithDal(OracleIdentityDal dal, String groupName, String description) throws Exception {
        WlGroupRecord record = new WlGroupRecord();
        record.setGroupName(groupName);
        record.setDescription(description);
        record.setStatus("ACTIVE");
        record.setShowInUi(shouldShowGroupInUi(groupName));
        dal.upsertGroup(record);
    }

    private static boolean shouldShowUserInUi(String username) {
        if (username == null) {
            return true;
        }
        String normalized = username.trim().toUpperCase();
        return !("WEBLOGIC".equals(normalized) || "SYSTEM".equals(normalized));
    }

    private static boolean shouldShowGroupInUi(String groupName) {
        if (groupName == null) {
            return true;
        }
        String normalized = groupName.trim().toUpperCase();
        return !(
                "ADMINISTRATORS".equals(normalized)
                        || "OPERATORS".equals(normalized)
                        || "MONITORS".equals(normalized)
                        || "DEPLOYERS".equals(normalized)
                        || "APPTESTERS".equals(normalized)
                        || "CROSSDOMAINCONNECTORS".equals(normalized)
        );
    }

    private void syncDeleteGroup(String groupName) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        requireDal().deleteGroup(groupName);
    }

    private void syncCreateOrUpdateRole(String roleName, String description) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        syncCreateOrUpdateRoleWithDal(requireDal(), roleName, description);
    }

    private static void syncCreateOrUpdateRoleWithDal(OracleIdentityDal dal, String roleName, String description) throws Exception {
        WlRoleRecord record = new WlRoleRecord();
        record.setRoleName(roleName);
        record.setDescription(description);
        record.setStatus("ACTIVE");
        dal.upsertRole(record);
    }

    private void syncDeleteRole(String roleName) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        requireDal().deleteRole(roleName);
    }

    private void syncAddUserToGroup(String username, String groupName) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        requireDal().addUserToGroup(username, groupName);
    }

    private void syncRemoveUserFromGroup(String username, String groupName) throws Exception {
        if (!isDbSyncEnabled()) {
            return;
        }
        requireDal().removeUserFromGroup(username, groupName);
    }

    private OracleIdentityDal requireDal() {
        if (!syncDbProperties.isEnabled()) {
            throw new IllegalStateException("Oracle sync DAL requested while sync.db.enabled=false");
        }
        if (!oracleDalOptional.isPresent()) {
            throw new IllegalStateException(
                    "Oracle DAL bean is not available while sync.db.enabled=true. Verify sync DB configuration.");
        }
        return oracleDalOptional.get();
    }

    private boolean isDbSyncEnabled() {
        return syncDbProperties.isEnabled();
    }

    private String safeDescription(String username) {
        try {
            return weblogicBackend.getUserDescription(username);
        } catch (Exception ignored) {
            return "Synchronized from WebLogic";
        }
    }

    private String safeGroupDescription(String groupName) {
        try {
            return weblogicBackend.getGroupDescription(groupName);
        } catch (Exception ignored) {
            return "Synchronized from WebLogic";
        }
    }

    private void rollback(String operation, String key, Exception dbException, RollbackAction action) throws Exception {
        try {
            action.run();
        } catch (Exception rollbackException) {
            log.error("Rollback failed for operation {} and key {}", operation, key, rollbackException);
            throw new IllegalStateException(
                    "Database synchronization failed and WebLogic rollback also failed for operation "
                            + operation + " (" + key + ").",
                    dbException);
        }
        throw new IllegalStateException(
                "Database synchronization failed; WebLogic change rolled back for operation "
                        + operation + " (" + key + ").",
                dbException);
    }

    private interface RollbackAction {
        void run() throws Exception;
    }
}
