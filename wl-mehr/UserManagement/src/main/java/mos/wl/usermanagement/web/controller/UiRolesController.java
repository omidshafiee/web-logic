package mos.wl.usermanagement.web.controller;

import mos.wl.usermanagement.service.UmService;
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
import java.util.List;

@Controller
@RequestMapping("/ui/roles")
public class UiRolesController {

    private final UmService umService;

    public UiRolesController(@Qualifier("weblogicUmService") UmService umService) {
        this.umService = umService;
    }

    @GetMapping
    public String list(@RequestParam(value = "q", required = false) String query, Model model) throws Exception {
        return "redirect:/ui";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return "redirect:/ui";
    }

    @PostMapping("/new")
    public String create(@RequestParam("roleName") String roleName,
                         @RequestParam(value = "description", required = false) String description,
                         RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", "بخش نقش‌ها در رابط کاربری غیرفعال شده است.");
        return "redirect:/ui";
    }

    @GetMapping("/{roleName}/edit")
    public String edit(@PathVariable("roleName") String roleName, Model model) throws Exception {
        return "redirect:/ui";
    }

    @PostMapping("/{roleName}/delete")
    public String delete(@PathVariable("roleName") String roleName,
                         RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", "بخش نقش‌ها در رابط کاربری غیرفعال شده است.");
        return "redirect:/ui";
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

    private int safeAssignedUsersCount(String roleName) {
        try {
            return umService.listUsersInGroup(roleName).size();
        } catch (Exception ignored) {
            return 0;
        }
    }

    private static class RoleListItem {
        private final String roleName;
        private final int assignedUsersCount;

        private RoleListItem(String roleName, int assignedUsersCount) {
            this.roleName = roleName;
            this.assignedUsersCount = assignedUsersCount;
        }

        public String getRoleName() {
            return roleName;
        }

        public int getAssignedUsersCount() {
            return assignedUsersCount;
        }
    }
}
