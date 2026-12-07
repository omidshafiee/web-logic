package mos.wl.loginpage.service;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Fixed-window in-memory limiter (per key, e.g. client IP). */
@Component
public class RequestRateLimiter {

    private static final class Window {
        long start;
        int count;
    }

    private final Map<String, Window> windows = new HashMap<String, Window>();

    /** @return true if the request is allowed. */
    public synchronized boolean allow(String key, int max, long windowMillis, long now) {
        if (windows.size() > 10000) {
            Iterator<Map.Entry<String, Window>> it = windows.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue().start > windowMillis) {
                    it.remove();
                }
            }
        }
        Window w = windows.get(key);
        if (w == null || now - w.start > windowMillis) {
            w = new Window();
            w.start = now;
            windows.put(key, w);
        }
        w.count++;
        return w.count <= max;
    }
}
