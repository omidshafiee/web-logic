package mos.wl.loginpage.service;

import mos.wl.loginpage.config.LockProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/** In-memory failed-attempt counter and temporary lock (cleared on restart). */
@Component
public class LoginAttemptTracker {

    private static final int MAX_ENTRIES = 10000;

    private static final class Entry {
        int failures;
        long lockedUntil;
        long lastTouched;
    }

    private final LockProperties props;
    private final Map<String, Entry> entries = new HashMap<String, Entry>();

    public LoginAttemptTracker(LockProperties props) {
        this.props = props;
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    public synchronized boolean isLocked(String username, long now) {
        Entry e = entries.get(key(username));
        if (e == null || e.lockedUntil == 0L) {
            return false;
        }
        if (e.lockedUntil > now) {
            return true;
        }
        entries.remove(key(username)); // lock expired
        return false;
    }

    /** @return the lock-expiry millis if this failure caused a lock, otherwise 0. */
    public synchronized long recordFailure(String username, long now) {
        purgeIfNeeded(now);
        Entry e = entries.get(key(username));
        if (e == null) {
            e = new Entry();
            entries.put(key(username), e);
        }
        e.lastTouched = now;
        e.failures++;
        if (e.failures >= props.getMaxAttempts()) {
            e.lockedUntil = now + props.getDurationMinutes() * 60L * 1000L;
            e.failures = 0;
            return e.lockedUntil;
        }
        return 0L;
    }

    public synchronized void reset(String username) {
        entries.remove(key(username));
    }

    private void purgeIfNeeded(long now) {
        if (entries.size() < MAX_ENTRIES) {
            return;
        }
        long maxAge = Math.max(props.getDurationMinutes(), 1) * 60L * 1000L;
        Iterator<Map.Entry<String, Entry>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            Entry e = it.next().getValue();
            boolean lockExpired = e.lockedUntil != 0L && e.lockedUntil <= now;
            boolean stale = e.lockedUntil == 0L && now - e.lastTouched > maxAge;
            if (lockExpired || stale) {
                it.remove();
            }
        }
        if (entries.size() >= MAX_ENTRIES) {
            entries.clear();
        }
    }
}
