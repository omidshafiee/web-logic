package mos.wl.loginpage.web;

import mos.wl.loginpage.config.PasswordResetProperties;
import mos.wl.loginpage.service.PasswordResetService;
import mos.wl.loginpage.service.RequestRateLimiter;
import mos.wl.loginpage.service.ResetResult;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

@Controller
public class PasswordResetController {

    private final PasswordResetService service;
    private final PasswordResetProperties props;
    private final RequestRateLimiter limiter;

    public PasswordResetController(PasswordResetService service, PasswordResetProperties props,
                                   RequestRateLimiter limiter) {
        this.service = service;
        this.props = props;
        this.limiter = limiter;
    }

    @GetMapping("/forgot-password")
    public String forgotForm() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotSubmit(@RequestParam(name = "username", defaultValue = "") String username,
                               @RequestParam(name = "email", defaultValue = "") String email,
                               HttpServletRequest request, Model model) {
        String ip = request.getRemoteAddr();
        if (!limiter.allow("forgot:" + ip, 5, 10 * 60000L, System.currentTimeMillis())) {
            model.addAttribute("errorMessage", "تعداد درخواست‌ها زیاد است. چند دقیقه بعد دوباره تلاش کنید.");
            return "forgot-password";
        }
        if (username.trim().isEmpty() || email.trim().isEmpty() || username.length() > 128 || email.length() > 254) {
            model.addAttribute("errorMessage", "نام کاربری و ایمیل ثبت‌شده را وارد کنید.");
            return "forgot-password";
        }
        service.requestReset(username, email, baseUrl(request), ip);
        // identical answer whether or not the user exists
        model.addAttribute("sent", true);
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam(name = "token", defaultValue = "") String token, Model model) {
        if (!service.isTokenValid(token)) {
            return "reset-invalid";
        }
        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetSubmit(@RequestParam(name = "token", defaultValue = "") String token,
                              @RequestParam(name = "password", defaultValue = "") String password,
                              @RequestParam(name = "confirm", defaultValue = "") String confirm,
                              HttpServletRequest request, Model model) {
        if (!limiter.allow("reset:" + request.getRemoteAddr(), 10, 10 * 60000L, System.currentTimeMillis())) {
            model.addAttribute("token", token);
            model.addAttribute("errors", java.util.Collections.singletonList("تعداد درخواست‌ها زیاد است. بعداً تلاش کنید."));
            return "reset-password";
        }
        ResetResult result = service.resetPassword(token, password, confirm);
        switch (result.getStatus()) {
            case SUCCESS:
                return "reset-success";
            case INVALID_TOKEN:
                return "reset-invalid";
            case MISMATCH:
                model.addAttribute("token", token);
                model.addAttribute("errors", java.util.Collections.singletonList("رمز عبور و تکرار آن یکسان نیست."));
                return "reset-password";
            case POLICY:
                model.addAttribute("token", token);
                model.addAttribute("errors", result.getErrors());
                return "reset-password";
            default:
                model.addAttribute("token", token);
                model.addAttribute("errors", java.util.Collections.singletonList(
                        "تغییر رمز عبور انجام نشد. دوباره تلاش کنید یا با مدیر سیستم تماس بگیرید."));
                return "reset-password";
        }
    }

    private String baseUrl(HttpServletRequest request) {
        String configured = props.getPublicBaseUrl();
        if (configured != null && !configured.trim().isEmpty()) {
            String b = configured.trim();
            while (b.endsWith("/")) {
                b = b.substring(0, b.length() - 1);
            }
            return b;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(request.getScheme()).append("://").append(request.getServerName());
        int port = request.getServerPort();
        boolean def = ("http".equals(request.getScheme()) && port == 80)
                || ("https".equals(request.getScheme()) && port == 443);
        if (!def) {
            sb.append(':').append(port);
        }
        return sb.append(request.getContextPath()).toString();
    }
}
