package mos.wl.loginpage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "oas")
public class OasProperties {

    private String baseUrl = "";
    private String analyticsPath = "/analytics";
    private String loginActionPath = "/bi-security-login/j_security_check";
    private String usernameField = "j_username";
    private String passwordField = "j_password";
    private String extraFields = "";

    public boolean isConfigured() {
        return baseUrl != null && !baseUrl.trim().isEmpty();
    }

    private String base() {
        String b = baseUrl == null ? "" : baseUrl.trim();
        while (b.endsWith("/")) {
            b = b.substring(0, b.length() - 1);
        }
        return b;
    }

    /** scheme://host:port of OAS (used in CSP form-action). */
    public String origin() {
        return base();
    }

    public String loginActionUrl() {
        return base() + loginActionPath;
    }

    public String analyticsUrl() {
        return base() + analyticsPath;
    }

    /** Parses "a=b;c=d" into an ordered map. */
    public Map<String, String> extraFieldMap() {
        Map<String, String> map = new LinkedHashMap<String, String>();
        if (extraFields == null || extraFields.trim().isEmpty()) {
            return map;
        }
        for (String pair : extraFields.split(";")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                map.put(pair.substring(0, idx).trim(), pair.substring(idx + 1).trim());
            }
        }
        return map;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAnalyticsPath() {
        return analyticsPath;
    }

    public void setAnalyticsPath(String analyticsPath) {
        this.analyticsPath = analyticsPath;
    }

    public String getLoginActionPath() {
        return loginActionPath;
    }

    public void setLoginActionPath(String loginActionPath) {
        this.loginActionPath = loginActionPath;
    }

    public String getUsernameField() {
        return usernameField;
    }

    public void setUsernameField(String usernameField) {
        this.usernameField = usernameField;
    }

    public String getPasswordField() {
        return passwordField;
    }

    public void setPasswordField(String passwordField) {
        this.passwordField = passwordField;
    }

    public String getExtraFields() {
        return extraFields;
    }

    public void setExtraFields(String extraFields) {
        this.extraFields = extraFields;
    }
}
