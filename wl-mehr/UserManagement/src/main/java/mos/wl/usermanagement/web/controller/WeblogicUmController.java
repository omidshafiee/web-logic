package mos.wl.usermanagement.web.controller;

import mos.wl.usermanagement.dto.GroupRequest;
import mos.wl.usermanagement.dto.MembershipRequest;
import mos.wl.usermanagement.dto.PasswordResetRequest;
import mos.wl.usermanagement.dto.ChangePasswordRequest;
import mos.wl.usermanagement.dto.UserRequest;
import mos.wl.usermanagement.service.SyncOracleResult;
import mos.wl.usermanagement.service.UmService;
import org.springframework.validation.annotation.Validated;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/um")
public class WeblogicUmController {

    private final UmService umService;

    @Autowired
    public WeblogicUmController(@Qualifier("weblogicUmService") UmService umService) {
        this.umService = umService;
    }

    @PostMapping("/sync/oracle")
    public ResponseEntity<SyncOracleResult> syncOracleFromWeblogic() throws Exception {
        return ResponseEntity.ok(umService.syncOracleFromWeblogic());
    }

    // ─── User Operations ──────────────────────────────────────────────────────

    @PostMapping("/users")
    public ResponseEntity<String> createUser(@Valid @RequestBody UserRequest request) throws Exception {
        umService.createUser(request.getUsername(), request.getPassword(), request.getDescription());
        return ResponseEntity.ok("User created successfully.");
    }

    @PutMapping("/users/admin/reset-password")
    public ResponseEntity<String> resetPasswordAsAdmin(@Valid @RequestBody PasswordResetRequest request) throws Exception {
        umService.resetPasswordAsAdmin(request.getUsername(), request.getNewPassword());
        return ResponseEntity.ok("Password reset successfully by administrator.");
    }

    @PutMapping("/users/change-password")
    public ResponseEntity<String> changeUserPassword(@Valid @RequestBody ChangePasswordRequest request) throws Exception {
        umService.changeUserPassword(request.getUsername(), request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.ok("Password changed successfully.");
    }

    @DeleteMapping("/users/{username}")
    public ResponseEntity<String> deleteUser(@PathVariable @NotBlank(message = "username is required") String username) throws Exception {
        umService.deleteUser(username);
        return ResponseEntity.ok("User deleted successfully.");
    }

    @GetMapping("/users")
    public ResponseEntity<List<String>> getAllUsers() throws Exception {
        return ResponseEntity.ok(umService.listUsers());
    }

    @GetMapping("/users/{username}/exists")
    public ResponseEntity<Boolean> userExists(@PathVariable @NotBlank(message = "username is required") String username) throws Exception {
        return ResponseEntity.ok(umService.userExists(username));
    }

    @GetMapping("/users/{username}/description")
    public ResponseEntity<String> getUserDescription(@PathVariable @NotBlank(message = "username is required") String username) throws Exception {
        return ResponseEntity.ok(umService.getUserDescription(username));
    }

    @GetMapping("/users/{username}/groups")
    public ResponseEntity<List<String>> getUserGroups(@PathVariable @NotBlank(message = "username is required") String username) throws Exception {
        return ResponseEntity.ok(umService.listGroupsForUser(username));
    }

    @PostMapping("/users/{username}/groups/{groupName}")
    public ResponseEntity<String> assignUserToGroup(@PathVariable @NotBlank(message = "username is required") String username,
                                                    @PathVariable @NotBlank(message = "groupName is required") String groupName) throws Exception {
        umService.addUserToGroup(groupName, username);
        return ResponseEntity.ok("User assigned to group successfully.");
    }

    @DeleteMapping("/users/{username}/groups/{groupName}")
    public ResponseEntity<String> removeUserFromGroupByPath(@PathVariable @NotBlank(message = "username is required") String username,
                                                             @PathVariable @NotBlank(message = "groupName is required") String groupName) throws Exception {
        umService.removeUserFromGroup(groupName, username);
        return ResponseEntity.ok("User removed from group successfully.");
    }

    // ─── Group Operations ─────────────────────────────────────────────────────

    @PostMapping("/groups")
    public ResponseEntity<String> createGroup(@Valid @RequestBody GroupRequest request) throws Exception {
        umService.createGroup(request.getGroupName(), request.getDescription());
        return ResponseEntity.ok("Group created successfully.");
    }

    @DeleteMapping("/groups/{groupName}")
    public ResponseEntity<String> deleteGroup(@PathVariable @NotBlank(message = "groupName is required") String groupName) throws Exception {
        umService.deleteGroup(groupName);
        return ResponseEntity.ok("Group deleted successfully.");
    }

    @GetMapping("/groups")
    public ResponseEntity<List<String>> getAllGroups() throws Exception {
        return ResponseEntity.ok(umService.listGroups());
    }

    @GetMapping("/groups/{groupName}/exists")
    public ResponseEntity<Boolean> groupExists(@PathVariable @NotBlank(message = "groupName is required") String groupName) throws Exception {
        return ResponseEntity.ok(umService.groupExists(groupName));
    }

    // ─── Group Membership Operations ──────────────────────────────────────────

    @PostMapping("/groups/members")
    public ResponseEntity<String> addUserToGroup(@RequestParam @NotBlank(message = "groupName is required") String groupName,
                                                 @RequestParam @NotBlank(message = "username is required") String username) throws Exception {
        umService.addUserToGroup(groupName, username);
        return ResponseEntity.ok("User added to group successfully.");
    }

    @PostMapping("/groups/members/body")
    public ResponseEntity<String> addUserToGroup(@Valid @RequestBody MembershipRequest request) throws Exception {
        umService.addUserToGroup(request.getGroupName(), request.getUsername());
        return ResponseEntity.ok("User added to group successfully.");
    }

    @DeleteMapping("/groups/members")
    public ResponseEntity<String> removeUserFromGroup(@RequestParam @NotBlank(message = "groupName is required") String groupName,
                                                      @RequestParam @NotBlank(message = "username is required") String username) throws Exception {
        umService.removeUserFromGroup(groupName, username);
        return ResponseEntity.ok("User removed from group successfully.");
    }

    @DeleteMapping("/groups/members/body")
    public ResponseEntity<String> removeUserFromGroup(@Valid @RequestBody MembershipRequest request) throws Exception {
        umService.removeUserFromGroup(request.getGroupName(), request.getUsername());
        return ResponseEntity.ok("User removed from group successfully.");
    }

    @GetMapping("/groups/{groupName}/members")
    public ResponseEntity<List<String>> getGroupMembers(@PathVariable @NotBlank(message = "groupName is required") String groupName) throws Exception {
        return ResponseEntity.ok(umService.listUsersInGroup(groupName));
    }

    // ─── Role Operations ──────────────────────────────────────────────────────

    @GetMapping("/roles")
    public ResponseEntity<List<String>> getAllRoles() throws Exception {
        return ResponseEntity.ok(umService.listRoles());
    }
}
