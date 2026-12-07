package mos.wl.loginpage.service;

import mos.wl.loginpage.config.LockProperties;
import mos.wl.loginpage.dal.UserAuthDal;
import mos.wl.loginpage.model.UserRecord;
import mos.wl.loginpage.weblogic.WeblogicAuthenticator;
import mos.wl.loginpage.weblogic.WeblogicUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginServiceTest {

    private WeblogicAuthenticator auth;
    private UserAuthDal dal;
    private LockProperties lock;
    private LoginService service;

    @BeforeEach
    void setUp() throws Exception {
        auth = mock(WeblogicAuthenticator.class);
        dal = mock(UserAuthDal.class);
        lock = new LockProperties();
        lock.setMaxAttempts(2);
        lock.setDurationMinutes(15);
        service = new LoginService(auth, dal, new LoginAttemptTracker(lock), lock);
        UserRecord u = new UserRecord();
        u.setUsername("john");
        u.setStatus("ACTIVE");
        when(dal.findUser("john")).thenReturn(u);
    }

    @Test
    void successWhenWeblogicAccepts() {
        when(auth.authenticate("john", "pw")).thenReturn(true);
        assertEquals(LoginService.Outcome.SUCCESS, service.login("john", "pw"));
    }

    @Test
    void invalidThenLockedInMemory() {
        when(auth.authenticate(anyString(), anyString())).thenReturn(false);
        assertEquals(LoginService.Outcome.INVALID, service.login("john", "x"));
        assertEquals(LoginService.Outcome.LOCKED, service.login("john", "x"));
        // locked: weblogic must not be asked again (also protects WebLogic's own lockout counter)
        assertEquals(LoginService.Outcome.LOCKED, service.login("john", "right"));
        verify(auth, org.mockito.Mockito.times(2)).authenticate(anyString(), anyString());
    }

    @Test
    void databaseModePersistsLock() throws Exception {
        lock.setMode("DATABASE");
        when(auth.authenticate(anyString(), anyString())).thenReturn(false);
        service.login("john", "x");
        service.login("john", "x");
        verify(dal).lockUser(org.mockito.ArgumentMatchers.eq("john"), any(Timestamp.class));
    }

    @Test
    void memoryModeDoesNotTouchDbLock() throws Exception {
        when(auth.authenticate(anyString(), anyString())).thenReturn(false);
        service.login("john", "x");
        service.login("john", "x");
        verify(dal, never()).lockUser(anyString(), any(Timestamp.class));
    }

    @Test
    void expiredDbLockIsReleased() throws Exception {
        UserRecord u = new UserRecord();
        u.setUsername("john");
        u.setStatus("LOCKED");
        u.setLocked(true);
        u.setLockedUntil(new Timestamp(System.currentTimeMillis() - 1000L));
        when(dal.findUser("john")).thenReturn(u);
        when(auth.authenticate("john", "pw")).thenReturn(true);
        assertEquals(LoginService.Outcome.SUCCESS, service.login("john", "pw"));
        verify(dal).unlockUser("john");
    }

    @Test
    void adminLockWithoutExpiryStaysLocked() throws Exception {
        UserRecord u = new UserRecord();
        u.setUsername("john");
        u.setStatus("LOCKED");
        u.setLocked(true);
        when(dal.findUser("john")).thenReturn(u);
        assertEquals(LoginService.Outcome.LOCKED, service.login("john", "pw"));
    }

    @Test
    void unavailableWhenWeblogicDown() {
        when(auth.authenticate(anyString(), anyString())).thenThrow(new WeblogicUnavailableException("down"));
        assertEquals(LoginService.Outcome.UNAVAILABLE, service.login("john", "pw"));
    }

    @Test
    void emptyPasswordIsInvalid() {
        assertEquals(LoginService.Outcome.INVALID, service.login("john", ""));
    }
}
