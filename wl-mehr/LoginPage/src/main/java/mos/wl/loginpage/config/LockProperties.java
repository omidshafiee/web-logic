package mos.wl.loginpage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "login.lock")
public class LockProperties {

    private int maxAttempts = 5;
    private int durationMinutes = 15;
    /** MEMORY | DATABASE */
    private String mode = "MEMORY";

    public boolean isDatabaseMode() {
        return "DATABASE".equalsIgnoreCase(mode == null ? "" : mode.trim());
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
