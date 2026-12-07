package mos.wl.loginpage.model;

import java.sql.Timestamp;

/** Row of WL_USERS (only columns used by this app). */
public class UserRecord {

    private String username;
    private String email;
    private String status;
    private boolean locked;
    private Timestamp lockedUntil;
    private String appPasswordHash;

    public boolean isInactive() {
        return "INACTIVE".equalsIgnoreCase(status);
    }

    /** Locked by an administrator (no automatic expiry). */
    public boolean isLockedPermanently() {
        return (locked || "LOCKED".equalsIgnoreCase(status)) && lockedUntil == null;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public Timestamp getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Timestamp lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public String getAppPasswordHash() {
        return appPasswordHash;
    }

    public void setAppPasswordHash(String appPasswordHash) {
        this.appPasswordHash = appPasswordHash;
    }
}
