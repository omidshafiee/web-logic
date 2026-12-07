package mos.wl.loginpage.service;

import mos.wl.loginpage.config.LockProperties;
import mos.wl.loginpage.dal.UserAuthDal;
import mos.wl.loginpage.model.UserRecord;
import mos.wl.loginpage.weblogic.WeblogicAuthenticator;
import mos.wl.loginpage.weblogic.WeblogicUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.sql.Timestamp;

@Service
public class LoginService {

    public enum Outcome { SUCCESS, INVALID, LOCKED, UNAVAILABLE }

    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    private final WeblogicAuthenticator authenticator;
    private final UserAuthDal dal;
    private final LoginAttemptTracker tracker;
    private final LockProperties lockProps;

    public LoginService(WeblogicAuthenticator authenticator, UserAuthDal dal,
                        LoginAttemptTracker tracker, LockProperties lockProps) {
        this.authenticator = authenticator;
        this.dal = dal;
        this.tracker = tracker;
        this.lockProps = lockProps;
    }

    public Outcome login(String rawUsername, String password) {
        String username = rawUsername == null ? "" : rawUsername.trim();
        if (username.isEmpty() || username.length() > 128 || password == null || password.isEmpty()) {
            return Outcome.INVALID;
        }
        long now = System.currentTimeMillis();

        UserRecord user;
        try {
            user = dal.findUser(username);
        } catch (SQLException | RuntimeException e) {
            log.error("Oracle lookup failed during login: {}", e.toString());
            return Outcome.UNAVAILABLE;
        }

        if (tracker.isLocked(username, now)) {
            return Outcome.LOCKED;
        }
        if (user != null) {
            if (user.isInactive()) {
                return Outcome.INVALID;
            }
            if (user.isLockedPermanently()) {
                return Outcome.LOCKED;
            }
            if (user.getLockedUntil() != null && (user.isLocked()
                    || "LOCKED".equalsIgnoreCase(user.getStatus()))) {
                if (user.getLockedUntil().getTime() > now) {
                    return Outcome.LOCKED;
                }
                try {
                    dal.unlockUser(username); // temporary lock expired
                } catch (SQLException | RuntimeException e) {
                    log.error("Could not release expired DB lock: {}", e.toString());
                    return Outcome.UNAVAILABLE;
                }
            }
        }

        boolean ok;
        try {
            ok = authenticator.authenticate(username, password);
        } catch (WeblogicUnavailableException e) {
            return Outcome.UNAVAILABLE;
        }

        if (ok) {
            tracker.reset(username);
            return Outcome.SUCCESS;
        }

        long lockedUntil = tracker.recordFailure(username, now);
        if (lockedUntil > 0L) {
            log.warn("User '{}' locked after {} failed attempts", username, lockProps.getMaxAttempts());
            if (lockProps.isDatabaseMode() && user != null) {
                try {
                    dal.lockUser(username, new Timestamp(lockedUntil));
                    tracker.reset(username); // DB is the single source of the lock
                } catch (SQLException | RuntimeException e) {
                    log.error("Could not persist lock in WL_USERS (memory lock kept): {}", e.toString());
                }
            }
            return Outcome.LOCKED;
        }
        return Outcome.INVALID;
    }
}
