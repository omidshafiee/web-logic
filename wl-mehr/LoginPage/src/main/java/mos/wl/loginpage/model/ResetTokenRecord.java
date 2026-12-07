package mos.wl.loginpage.model;

import java.sql.Timestamp;

/** Row of WL_PASSWORD_RESET_TOKENS. */
public class ResetTokenRecord {

    private String username;
    private Timestamp expiresAt;
    private Timestamp usedAt;

    public ResetTokenRecord() {
    }

    public ResetTokenRecord(String username, Timestamp expiresAt, Timestamp usedAt) {
        this.username = username;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Timestamp getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Timestamp expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Timestamp getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(Timestamp usedAt) {
        this.usedAt = usedAt;
    }
}
