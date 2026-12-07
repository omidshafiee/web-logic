package mos.wl.usermanagement.service;

import java.util.List;

public interface UmService {

    boolean isBackendAvailable();

    List<String> listUsers() throws Exception;

    boolean userExists(String username) throws Exception;

    String getUserDescription(String username) throws Exception;

    List<String> listGroupsForUser(String username) throws Exception;

    List<String> listGroups() throws Exception;

    boolean groupExists(String groupName) throws Exception;

    String getGroupDescription(String groupName) throws Exception;

    List<String> listRoles() throws Exception;

    void createRole(String roleName, String description) throws Exception;

    void deleteRole(String roleName) throws Exception;

    void createUser(String username, String password, String description) throws Exception;

    void deleteUser(String username) throws Exception;

    void resetPasswordAsAdmin(String username, String newPassword) throws Exception;

    void changeUserPassword(String username, String oldPassword, String newPassword) throws Exception;

    void createGroup(String groupName, String description) throws Exception;

    void deleteGroup(String groupName) throws Exception;

    void addUserToGroup(String groupName, String username) throws Exception;

    void removeUserFromGroup(String groupName, String username) throws Exception;

    List<String> listUsersInGroup(String groupName) throws Exception;

    SyncOracleResult syncOracleFromWeblogic() throws Exception;
}
