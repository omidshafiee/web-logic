package mos.wl.loginpage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "password-reset")
public class PasswordResetProperties {

    private int tokenMinutes = 20;
    private int requestIntervalSeconds = 60;
    private List<String> exemptUsers = new ArrayList<String>();
    private String publicBaseUrl = "";

    public boolean isExempt(String username) {
        if (username == null) {
            return true;
        }
        for (String u : exemptUsers) {
            if (u != null && u.trim().equalsIgnoreCase(username.trim())) {
                return true;
            }
        }
        return false;
    }

    public int getTokenMinutes() {
        return tokenMinutes;
    }

    public void setTokenMinutes(int tokenMinutes) {
        this.tokenMinutes = tokenMinutes;
    }

    public int getRequestIntervalSeconds() {
        return requestIntervalSeconds;
    }

    public void setRequestIntervalSeconds(int requestIntervalSeconds) {
        this.requestIntervalSeconds = requestIntervalSeconds;
    }

    public List<String> getExemptUsers() {
        return exemptUsers;
    }

    public void setExemptUsers(List<String> exemptUsers) {
        this.exemptUsers = exemptUsers;
    }

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }
}
