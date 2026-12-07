package mos.wl.loginpage.web;

import mos.wl.loginpage.config.OasProperties;
import mos.wl.loginpage.service.LoginService;
import mos.wl.loginpage.service.RequestRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

@Controller
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final LoginService loginService;
    private final OasProperties oas;
    private final RequestRateLimiter limiter;

    public LoginController(LoginService loginService, OasProperties oas, RequestRateLimiter limiter) {
        this.loginService = loginService;
        this.oas = oas;
        this.limiter = limiter;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * On success the response itself is an auto-submitting form that POSTs the credentials to OAS.
     * It is rendered directly (no redirect, no session storage) so the password is never persisted.
     */
    @PostMapping("/login")
    public String doLogin(@RequestParam(name = "username", defaultValue = "") String username,
                          @RequestParam(name = "password", defaultValue = "") String password,
                          HttpServletRequest request, Model model) {
        if (!limiter.allow("login:" + request.getRemoteAddr(), 30, 60000L, System.currentTimeMillis())) {
            model.addAttribute("errorMessage", "تعداد درخواست‌ها زیاد است. کمی بعد دوباره تلاش کنید.");
            return "login";
        }

        LoginService.Outcome outcome = loginService.login(username, password);
        switch (outcome) {
            case SUCCESS:
                if (!oas.isConfigured()) {
                    log.error("OAS_BASE_URL is not configured; cannot forward user to OAS");
                    model.addAttribute("errorMessage", "آدرس سامانه تحلیلی تنظیم نشده است. با مدیر سیستم تماس بگیرید.");
                    return "login";
                }
                model.addAttribute("actionUrl", oas.loginActionUrl());
                model.addAttribute("usernameField", oas.getUsernameField());
                model.addAttribute("passwordField", oas.getPasswordField());
                model.addAttribute("username", username.trim());
                model.addAttribute("password", password);
                model.addAttribute("extraFields", oas.extraFieldMap());
                return "oas-redirect";
            case LOCKED:
                model.addAttribute("errorMessage",
                        "حساب کاربری موقتاً قفل شده است. بعداً دوباره تلاش کنید یا با مدیر سیستم تماس بگیرید.");
                break;
            case UNAVAILABLE:
                model.addAttribute("errorMessage", "سرویس ورود در حال حاضر در دسترس نیست. بعداً تلاش کنید.");
                break;
            default:
                model.addAttribute("errorMessage", "نام کاربری یا رمز عبور اشتباه است.");
                break;
        }
        model.addAttribute("username", username.trim());
        return "login";
    }
}
