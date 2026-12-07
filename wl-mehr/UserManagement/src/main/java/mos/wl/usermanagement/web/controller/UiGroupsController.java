package mos.wl.usermanagement.web.controller;

import mos.wl.usermanagement.service.UmService;
import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlGroupRecord;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/ui/groups")
public class UiGroupsController {

    private final UmService umService;
    private final SyncDbProperties syncDbProperties;
    private final Optional<OracleIdentityDal> oracleDalOptional;

    public UiGroupsController(@Qualifier("weblogicUmService") UmService umService,
                              SyncDbProperties syncDbProperties,
                              Optional<OracleIdentityDal> oracleDalOptional) {
        this.umService = umService;
        this.syncDbProperties = syncDbProperties;
        this.oracleDalOptional = oracleDalOptional;
    }

    @GetMapping
    public String list(@RequestParam(value = "q", required = false) String query, Model model) throws Exception {
        List<String> visibleUsers = listVisibleUsersForUi();
        Set<String> visibleUsersSet = new HashSet<String>(visibleUsers);
        List<String> allGroups = listVisibleGroupsForUi();
        List<String> filteredGroups = filterByQuery(allGroups, query);
        Map<String, Integer> fallbackCountsByGroup = safeMembersCountsByScanningUsers(visibleUsers);
        List<GroupListItem> rows = new ArrayList<GroupListItem>();
        int emptyGroupsCount = 0;
        int totalMembers = 0;
        for (String groupName : filteredGroups) {
            int membersCount = safeMembersCount(groupName, fallbackCountsByGroup, visibleUsersSet);
            if (membersCount == 0) {
                emptyGroupsCount++;
            }
            totalMembers += membersCount;
            rows.add(new GroupListItem(groupName, resolveGroupDescription(groupName), membersCount));
        }

        model.addAttribute("title", "مدیریت گروه‌ها");
        model.addAttribute("items", rows);
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("totalCount", allGroups.size());
        model.addAttribute("filteredCount", filteredGroups.size());
        model.addAttribute("emptyGroupsCount", emptyGroupsCount);
        model.addAttribute("membersTotalCount", totalMembers);
        return "ui/groups/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("title", "ایجاد گروه");
        return "ui/groups/new";
    }

    @PostMapping("/new")
    public String create(@RequestParam("groupName") String groupName,
                         @RequestParam(value = "description", required = false) String description,
                         RedirectAttributes redirectAttributes) {
        try {
            umService.createGroup(groupName, description);
            upsertGroupProfile(groupName, description);
            redirectAttributes.addFlashAttribute("successMessage", "گروه با موفقیت ایجاد شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/groups";
    }

    @GetMapping("/{groupName}/edit")
    public String edit(@PathVariable("groupName") String groupName, Model model) throws Exception {
        model.addAttribute("title", "ویرایش گروه");
        model.addAttribute("groupName", groupName);
        List<String> visibleUsers = listVisibleUsersForUi();
        Set<String> visibleUsersSet = new HashSet<String>(visibleUsers);
        WlGroupRecord groupRecord = loadGroupRecord(groupName);
        model.addAttribute("description", groupRecord.getDescription());
        model.addAttribute("members", safeMembersList(groupName, visibleUsersSet));
        model.addAttribute("allUsers", visibleUsers);
        return "ui/groups/edit";
    }

    @PostMapping("/{groupName}/profile")
    public String updateProfile(@PathVariable("groupName") String groupName,
                                @RequestParam(value = "description", required = false) String description,
                                RedirectAttributes redirectAttributes) {
        try {
            upsertGroupProfile(groupName, description);
            redirectAttributes.addFlashAttribute("successMessage", "مشخصات گروه در پایگاه داده همگام‌سازی شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/groups/" + groupName + "/edit";
    }

    @PostMapping("/{groupName}/members/add")
    public String addMember(@PathVariable("groupName") String groupName,
                            @RequestParam("username") String username,
                            RedirectAttributes redirectAttributes) {
        try {
            umService.addUserToGroup(groupName, username);
            redirectAttributes.addFlashAttribute("successMessage", "کاربر به گروه اضافه شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/groups/" + groupName + "/edit";
    }

    @PostMapping("/{groupName}/members/remove")
    public String removeMember(@PathVariable("groupName") String groupName,
                               @RequestParam("username") String username,
                               RedirectAttributes redirectAttributes) {
        try {
            umService.removeUserFromGroup(groupName, username);
            redirectAttributes.addFlashAttribute("successMessage", "کاربر از گروه حذف شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/groups/" + groupName + "/edit";
    }

    @PostMapping("/{groupName}/delete")
    public String delete(@PathVariable("groupName") String groupName,
                         RedirectAttributes redirectAttributes) {
        try {
            umService.deleteGroup(groupName);
            redirectAttributes.addFlashAttribute("successMessage", "گروه حذف شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/groups";
    }

    private static List<String> filterByQuery(List<String> input, String query) {
        if (query == null || query.trim().isEmpty()) {
            List<String> copy = new ArrayList<String>(input);
            Collections.sort(copy);
            return copy;
        }
        String q = query.toLowerCase();
        List<String> output = new ArrayList<String>();
        for (String item : input) {
            if (item != null && item.toLowerCase().contains(q)) {
                output.add(item);
            }
        }
        Collections.sort(output);
        return output;
    }

    private int safeMembersCount(
            String groupName,
            Map<String, Integer> fallbackCountsByGroup,
            Set<String> visibleUsersSet) {
        try {
            List<String> directMembers = umService.listUsersInGroup(groupName);
            int directCount = 0;
            for (String member : directMembers) {
                if (visibleUsersSet.contains(member)) {
                    directCount++;
                }
            }
            if (directCount > 0) {
                return directCount;
            }
        } catch (Exception ignored) {
            // Fall back to membership scan via listGroupsForUser for built-in WebLogic groups.
        }
        Integer fallbackCount = fallbackCountsByGroup.get(groupName);
        return fallbackCount == null ? 0 : fallbackCount.intValue();
    }

    private List<String> safeMembersList(String groupName, Set<String> visibleUsersSet) {
        try {
            List<String> directMembers = umService.listUsersInGroup(groupName);
            List<String> filtered = new ArrayList<String>();
            for (String member : directMembers) {
                if (visibleUsersSet.contains(member)) {
                    filtered.add(member);
                }
            }
            if (!filtered.isEmpty()) {
                Collections.sort(filtered);
                return filtered;
            }
        } catch (Exception ignored) {
            // Fall through to fallback resolution.
        }

        Set<String> members = new HashSet<String>();
        try {
            for (String username : visibleUsersSet) {
                List<String> groups = umService.listGroupsForUser(username);
                if (groups.contains(groupName)) {
                    members.add(username);
                }
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<String>(members);
        Collections.sort(result);
        return result;
    }

    private Map<String, Integer> safeMembersCountsByScanningUsers(List<String> usernames) {
        Map<String, Integer> countsByGroup = new HashMap<String, Integer>();
        try {
            for (String username : usernames) {
                List<String> groups = umService.listGroupsForUser(username);
                Set<String> uniqueGroups = new HashSet<String>(groups);
                for (String groupName : uniqueGroups) {
                    Integer current = countsByGroup.get(groupName);
                    countsByGroup.put(groupName, current == null ? Integer.valueOf(1) : Integer.valueOf(current.intValue() + 1));
                }
            }
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
        return countsByGroup;
    }

    private static class GroupListItem {
        private final String groupName;
        private final String description;
        private final int membersCount;

        private GroupListItem(String groupName, String description, int membersCount) {
            this.groupName = groupName;
            this.description = description;
            this.membersCount = membersCount;
        }

        public String getGroupName() {
            return groupName;
        }

        public String getDescription() {
            return description;
        }

        public int getMembersCount() {
            return membersCount;
        }
    }

    private List<String> listVisibleGroupsForUi() throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            return oracleDalOptional.get().listVisibleGroups();
        }
        return filterOutDefaultWeblogicGroups(umService.listGroups());
    }

    private List<String> listVisibleUsersForUi() throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            return oracleDalOptional.get().listVisibleUsers();
        }
        return filterOutDefaultWeblogicUsers(umService.listUsers());
    }

    private WlGroupRecord loadGroupRecord(String groupName) throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            WlGroupRecord fromDb = oracleDalOptional.get().findGroup(groupName);
            if (fromDb != null) {
                return fromDb;
            }
        }
        WlGroupRecord defaults = new WlGroupRecord();
        defaults.setGroupName(groupName);
        defaults.setShowInUi(true);
        return defaults;
    }

    private String resolveGroupDescription(String groupName) {
        if (!syncDbProperties.isEnabled() || !oracleDalOptional.isPresent()) {
            return null;
        }
        try {
            WlGroupRecord record = oracleDalOptional.get().findGroup(groupName);
            return record == null ? null : record.getDescription();
        } catch (Exception ignored) {
            return null;
        }
    }

    private void upsertGroupProfile(String groupName, String description) throws Exception {
        if (!syncDbProperties.isEnabled()) {
            return;
        }
        if (!oracleDalOptional.isPresent()) {
            throw new IllegalStateException("همگام‌سازی Oracle فعال است اما DAL در دسترس نیست.");
        }
        WlGroupRecord record = new WlGroupRecord();
        record.setGroupName(groupName);
        record.setDescription(normalize(description));
        record.setStatus("ACTIVE");
        WlGroupRecord existing = oracleDalOptional.get().findGroup(groupName);
        record.setShowInUi(existing == null || existing.isShowInUi());
        oracleDalOptional.get().upsertGroup(record);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private static List<String> filterOutDefaultWeblogicUsers(List<String> input) {
        List<String> output = new ArrayList<String>();
        for (String username : input) {
            if (!isDefaultWeblogicUser(username)) {
                output.add(username);
            }
        }
        Collections.sort(output);
        return output;
    }

    private static List<String> filterOutDefaultWeblogicGroups(List<String> input) {
        List<String> output = new ArrayList<String>();
        for (String groupName : input) {
            if (!isDefaultWeblogicGroup(groupName)) {
                output.add(groupName);
            }
        }
        Collections.sort(output);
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
