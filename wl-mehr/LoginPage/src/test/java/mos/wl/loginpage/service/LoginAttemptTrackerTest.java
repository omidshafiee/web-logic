package mos.wl.loginpage.service;

import mos.wl.loginpage.config.LockProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptTrackerTest {

    private LoginAttemptTracker tracker(int max, int minutes) {
        LockProperties p = new LockProperties();
        p.setMaxAttempts(max);
        p.setDurationMinutes(minutes);
        return new LoginAttemptTracker(p);
    }

    @Test
    void locksAfterMaxAttemptsAndUnlocksAfterDuration() {
        LoginAttemptTracker t = tracker(3, 15);
        long now = 1000L;
        assertEquals(0L, t.recordFailure("U1", now));
        assertEquals(0L, t.recordFailure("u1", now));
        long until = t.recordFailure("u1", now);
        assertEquals(now + 15 * 60 * 1000L, until);
        assertTrue(t.isLocked("U1", now + 1));
        assertFalse(t.isLocked("u1", until + 1));
    }

    @Test
    void resetClearsCounter() {
        LoginAttemptTracker t = tracker(2, 15);
        t.recordFailure("a", 1L);
        t.reset("a");
        assertEquals(0L, t.recordFailure("a", 2L));
        assertFalse(t.isLocked("a", 3L));
    }
}
