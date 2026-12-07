package mos.wl.usermanagement.web.controller;

import mos.wl.usermanagement.service.UmService;
import mos.wl.usermanagement.sync.config.SyncDbProperties;
import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlUserListRecord;
import mos.wl.usermanagement.sync.model.WlUserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/ui/users")
public class UiUsersController {

    private static final Logger log = LoggerFactory.getLogger(UiUsersController.class);

    private final UmService umService;
    private final SyncDbProperties syncDbProperties;
    private final Optional<OracleIdentityDal> oracleDalOptional;

    public UiUsersController(@Qualifier("weblogicUmService") UmService umService,
                             SyncDbProperties syncDbProperties,
                             Optional<OracleIdentityDal> oracleDalOptional) {
        this.umService = umService;
        this.syncDbProperties = syncDbProperties;
        this.oracleDalOptional = oracleDalOptional;
    }

    @GetMapping
    public String list(@RequestParam(value = "q", required = false) String query, Model model) throws Exception {
        List<UserListItem> allRows = new ArrayList<UserListItem>();
        List<UserListItem> rows = new ArrayList<UserListItem>();
        int usersWithGroups = 0;
        int totalGroupMemberships = 0;
        String dataSourceLabel = "Oracle DB";
        String errorMessage = null;

        try {
            allRows = listUserRowsFromDatabase();
            rows = filterByQuery(allRows, query);
            for (UserListItem item : rows) {
                if (item.getGroupsCount() > 0) {
                    usersWithGroups++;
                }
                totalGroupMemberships += item.getGroupsCount();
            }
            log.info("Loaded {} users for /ui/users from Oracle WL_USERS", Integer.valueOf(allRows.size()));
        } catch (Exception ex) {
            errorMessage = resolveMessage(ex);
            dataSourceLabel = "Oracle DB (unavailable)";
            log.error("Failed to load /ui/users from Oracle WL_USERS", ex);
        }

        model.addAttribute("title", "مدیریت کاربران");
        model.addAttribute("items", rows);
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("totalCount", allRows.size());
        model.addAttribute("filteredCount", rows.size());
        model.addAttribute("usersWithGroupsCount", usersWithGroups);
        model.addAttribute("groupMembershipsCount", totalGroupMemberships);
        model.addAttribute("usersSourceLabel", dataSourceLabel);
        if (errorMessage != null) {
            model.addAttribute("errorMessage", "خطا در دریافت کاربران از دیتابیس Oracle: " + errorMessage);
        }
        return "ui/users/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("title", "ایجاد کاربر");
        model.addAttribute("status", "ACTIVE");
        model.addAttribute("locked", false);
        return "ui/users/new";
    }

    @PostMapping("/new")
    public String create(@RequestParam("username") String username,
                         @RequestParam("password") String password,
                         @RequestParam(value = "displayName", required = false) String displayName,
                         @RequestParam(value = "email", required = false) String email,
                         @RequestParam(value = "mobile", required = false) String mobile,
                         @RequestParam(value = "description", required = false) String description,
                         @RequestParam(value = "department", required = false) String department,
                         @RequestParam(value = "branch", required = false) String branch,
                         @RequestParam(value = "jobTitle", required = false) String jobTitle,
                         @RequestParam(value = "status", required = false) String status,
                         @RequestParam(value = "locked", required = false) String locked,
                         RedirectAttributes redirectAttributes) {
        try {
            umService.createUser(username, password, description);
            upsertUserProfile(
                    username,
                    displayName,
                    email,
                    mobile,
                    description,
                    department,
                    branch,
                    jobTitle,
                    status,
                    parseBoolean(locked));
            redirectAttributes.addFlashAttribute("successMessage", "کاربر با موفقیت ایجاد شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users";
    }

    @GetMapping("/{username}/edit")
    public String editForm(@PathVariable("username") String username, Model model) throws Exception {
        model.addAttribute("title", "ویرایش کاربر");
        model.addAttribute("username", username);
        String description = umService.getUserDescription(username);
        WlUserRecord userRecord = loadUserRecord(username, description);
        model.addAttribute("displayName", userRecord.getDisplayName());
        model.addAttribute("email", userRecord.getEmail());
        model.addAttribute("mobile", userRecord.getMobile());
        model.addAttribute("description", userRecord.getDescription());
        model.addAttribute("department", userRecord.getDepartment());
        model.addAttribute("branch", userRecord.getBranch());
        model.addAttribute("jobTitle", userRecord.getJobTitle());
        model.addAttribute("status", userRecord.getStatus());
        model.addAttribute("locked", userRecord.isLocked());
        List<String> visibleGroups = listVisibleGroups();
        model.addAttribute("groups", filterVisibleGroupNames(umService.listGroupsForUser(username), visibleGroups));
        model.addAttribute("allGroups", visibleGroups);
        return "ui/users/edit";
    }

    @PostMapping("/{username}/profile")
    public String updateProfile(@PathVariable("username") String username,
                                @RequestParam(value = "displayName", required = false) String displayName,
                                @RequestParam(value = "email", required = false) String email,
                                @RequestParam(value = "mobile", required = false) String mobile,
                                @RequestParam(value = "description", required = false) String description,
                                @RequestParam(value = "department", required = false) String department,
                                @RequestParam(value = "branch", required = false) String branch,
                                @RequestParam(value = "jobTitle", required = false) String jobTitle,
                                @RequestParam(value = "status", required = false) String status,
                                @RequestParam(value = "locked", required = false) String locked,
                                RedirectAttributes redirectAttributes) {
        try {
            upsertUserProfile(
                    username,
                    displayName,
                    email,
                    mobile,
                    description,
                    department,
                    branch,
                    jobTitle,
                    status,
                    parseBoolean(locked));
            redirectAttributes.addFlashAttribute("successMessage", "مشخصات کاربر در پایگاه داده همگام‌سازی شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users/" + username + "/edit";
    }

    @PostMapping("/{username}/reset-password")
    public String resetPassword(@PathVariable("username") String username,
                                @RequestParam("newPassword") String newPassword,
                                RedirectAttributes redirectAttributes) {
        try {
            umService.resetPasswordAsAdmin(username, newPassword);
            redirectAttributes.addFlashAttribute("successMessage", "رمز عبور کاربر با موفقیت بازنشانی شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users/" + username + "/edit";
    }

    @PostMapping("/{username}/groups/add")
    public String addUserToGroup(@PathVariable("username") String username,
                                 @RequestParam("groupName") String groupName,
                                 RedirectAttributes redirectAttributes) {
        try {
            umService.addUserToGroup(groupName, username);
            redirectAttributes.addFlashAttribute("successMessage", "کاربر به گروه افزوده شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users/" + username + "/edit";
    }

    @PostMapping("/{username}/groups/remove")
    public String removeUserFromGroup(@PathVariable("username") String username,
                                      @RequestParam("groupName") String groupName,
                                      RedirectAttributes redirectAttributes) {
        try {
            umService.removeUserFromGroup(groupName, username);
            redirectAttributes.addFlashAttribute("successMessage", "کاربر از گروه حذف شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users/" + username + "/edit";
    }

    @PostMapping("/{username}/delete")
    public String delete(@PathVariable("username") String username,
                         RedirectAttributes redirectAttributes) {
        try {
            umService.deleteUser(username);
            redirectAttributes.addFlashAttribute("successMessage", "کاربر حذف شد.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ui/users";
    }

    private static List<UserListItem> filterByQuery(List<UserListItem> input, String query) {
        List<UserListItem> sorted = new ArrayList<UserListItem>(input);
        Collections.sort(sorted, (left, right) -> {
            String leftUsername = left.getUsername() == null ? "" : left.getUsername();
            String rightUsername = right.getUsername() == null ? "" : right.getUsername();
            return leftUsername.compareToIgnoreCase(rightUsername);
        });
        if (query == null || query.trim().isEmpty()) {
            return sorted;
        }
        String q = query.toLowerCase();
        List<UserListItem> output = new ArrayList<UserListItem>();
        for (UserListItem item : sorted) {
            if (item.getUsername() != null && item.getUsername().toLowerCase().contains(q)) {
                output.add(item);
            }
        }
        return output;
    }

    private WlUserRecord loadUserRecord(String username, String fallbackDescription) throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            WlUserRecord fromDb = oracleDalOptional.get().findUser(username);
            if (fromDb != null) {
                if (fromDb.getDisplayName() == null || fromDb.getDisplayName().trim().isEmpty()) {
                    fromDb.setDisplayName(username);
                }
                if (fromDb.getStatus() == null || fromDb.getStatus().trim().isEmpty()) {
                    fromDb.setStatus("ACTIVE");
                }
                return fromDb;
            }
        }

        WlUserRecord defaults = new WlUserRecord();
        defaults.setUsername(username);
        defaults.setDisplayName(username);
        defaults.setDescription(fallbackDescription);
        defaults.setStatus("ACTIVE");
        defaults.setLocked(false);
        defaults.setShowInUi(true);
        return defaults;
    }

    private void upsertUserProfile(String username,
                                   String displayName,
                                   String email,
                                   String mobile,
                                   String description,
                                   String department,
                                   String branch,
                                   String jobTitle,
                                   String status,
                                   boolean locked) throws Exception {
        if (!syncDbProperties.isEnabled()) {
            return;
        }
        if (!oracleDalOptional.isPresent()) {
            throw new IllegalStateException("همگام‌سازی Oracle فعال است اما DAL در دسترس نیست.");
        }

        WlUserRecord record = new WlUserRecord();
        record.setUsername(username);
        record.setDisplayName(normalize(displayName) == null ? username : normalize(displayName));
        record.setEmail(normalize(email));
        record.setMobile(normalize(mobile));
        record.setDescription(normalize(description));
        record.setDepartment(normalize(department));
        record.setBranch(normalize(branch));
        record.setJobTitle(normalize(jobTitle));
        record.setStatus(normalizeStatus(status));
        record.setLocked(locked);
        WlUserRecord existing = oracleDalOptional.get().findUser(username);
        record.setShowInUi(existing == null || existing.isShowInUi());
        oracleDalOptional.get().upsertUser(record);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private static String normalizeStatus(String status) {
        String normalized = normalize(status);
        if (normalized == null) {
            return "ACTIVE";
        }
        return normalized.toUpperCase();
    }

    private static boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value) || "1".equals(value);
    }

    private List<String> listVisibleGroups() throws Exception {
        if (syncDbProperties.isEnabled() && oracleDalOptional.isPresent()) {
            return oracleDalOptional.get().listVisibleGroups();
        }
        return filterOutDefaultWeblogicGroups(umService.listGroups());
    }

    private static List<String> filterVisibleGroupNames(List<String> groups, List<String> visibleGroups) {
        if (groups == null || groups.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> visibleSet = new HashSet<String>(visibleGroups);
        List<String> output = new ArrayList<String>();
        for (String groupName : groups) {
            if (visibleSet.contains(groupName)) {
                output.add(groupName);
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

    private List<UserListItem> listUserRowsFromDatabase() throws Exception {
        if (!syncDbProperties.isEnabled() || !oracleDalOptional.isPresent()) {
            throw new IllegalStateException("نمایش فهرست کاربران نیازمند فعال بودن sync.db و اتصال به Oracle است.");
        }
        try {
            List<WlUserListRecord> records = oracleDalOptional.get().listUsersWithGroupCounts();
            List<UserListItem> rows = new ArrayList<UserListItem>();
            for (WlUserListRecord record : records) {
                String username = record.getUsername();
                String displayName = normalize(record.getDisplayName());
                rows.add(new UserListItem(
                        username,
                        displayName == null ? username : displayName,
                        record.getDepartment(),
                        record.getBranch(),
                        record.getGroupsCount()));
            }
            return rows;
        } catch (Exception ex) {
            throw new IllegalStateException("خطا در خواندن فهرست کاربران از Oracle.", ex);
        }
    }

    private static String resolveMessage(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().trim().isEmpty()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return ex.getClass().getSimpleName();
    }

    private static class UserListItem {
        private final String username;
        private final String displayName;
        private final String department;
        private final String branch;
        private final int groupsCount;

        private UserListItem(String username, String displayName, String department, String branch, int groupsCount) {
            this.username = username;
            this.displayName = displayName;
            this.department = department;
            this.branch = branch;
            this.groupsCount = groupsCount;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDepartment() {
            return department;
        }

        public String getBranch() {
            return branch;
        }

        public int getGroupsCount() {
            return groupsCount;
        }
    }
}
