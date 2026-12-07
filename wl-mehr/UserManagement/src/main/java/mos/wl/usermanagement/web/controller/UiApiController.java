package mos.wl.usermanagement.web.controller;

import mos.wl.usermanagement.dto.HealthStatusResponse;
import mos.wl.usermanagement.service.UmService;
import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/ui/api")
public class UiApiController {

    private final UmService umService;
    private final SyncDbProperties syncDbProperties;
    private final Optional<OracleIdentityDal> oracleDalOptional;

    public UiApiController(@Qualifier("weblogicUmService") UmService umService,
                           SyncDbProperties syncDbProperties,
                           Optional<OracleIdentityDal> oracleDalOptional) {
        this.umService = umService;
        this.syncDbProperties = syncDbProperties;
        this.oracleDalOptional = oracleDalOptional;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() throws Exception {
        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("usersCount", visibleUsersCount());
        response.put("groupsCount", visibleGroupsCount());
        response.put("backendAvailable", umService.isBackendAvailable());
        return response;
    }

    @GetMapping("/health")
    public HealthStatusResponse health() {
        boolean backendAvailable = umService.isBackendAvailable();
        return new HealthStatusResponse(backendAvailable ? "UP" : "DEGRADED", backendAvailable);
    }

    private int visibleUsersCount() throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            return oracleDalOptional.get().listVisibleUsers().size();
        }
        return filterOutDefaultWeblogicUsers(umService.listUsers()).size();
    }

    private int visibleGroupsCount() throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            return oracleDalOptional.get().listVisibleGroups().size();
        }
        return filterOutDefaultWeblogicGroups(umService.listGroups()).size();
    }

    private static List<String> filterOutDefaultWeblogicUsers(List<String> users) {
        List<String> output = new ArrayList<String>();
        for (String username : users) {
            if (!isDefaultWeblogicUser(username)) {
                output.add(username);
            }
        }
        return output;
    }

    private static List<String> filterOutDefaultWeblogicGroups(List<String> groups) {
        List<String> output = new ArrayList<String>();
        for (String group : groups) {
            if (!isDefaultWeblogicGroup(group)) {
                output.add(group);
            }
        }
        return output;
    }

    private static boolean isDefaultWeblogicUser(String username) {
        if (username == null) {
            return false;
        }
        String normalized = username.trim().toUpperCase();
        return "WEBLOGIC".equals(normalized) || "SYSTEM".equals(normalized);
    }

    private static boolean isDefaultWeblogicGroup(String groupName) {
        if (groupName == null) {
            return false;
        }
        String normalized = groupName.trim().toUpperCase();
        return "ADMINISTRATORS".equals(normalized)
                || "OPERATORS".equals(normalized)
                || "MONITORS".equals(normalized)
                || "DEPLOYERS".equals(normalized)
                || "APPTESTERS".equals(normalized)
                || "CROSSDOMAINCONNECTORS".equals(normalized);
    }
}
