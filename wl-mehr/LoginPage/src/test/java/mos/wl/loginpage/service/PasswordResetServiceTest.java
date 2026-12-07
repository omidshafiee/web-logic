package mos.wl.loginpage.service;

import mos.wl.loginpage.config.PasswordProperties;
import mos.wl.loginpage.config.PasswordResetProperties;
import mos.wl.loginpage.dal.UserAuthDal;
import mos.wl.loginpage.model.ResetTokenRecord;
import mos.wl.loginpage.model.UserRecord;
import mos.wl.loginpage.weblogic.WeblogicUnavailableException;
import mos.wl.loginpage.weblogic.WeblogicUserAdmin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.sql.Timestamp;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest {

    private static final String GOOD_PW = "Str0ng!Passw0rd#";

    private UserAuthDal dal;
    private WeblogicUserAdmin weblogic;
    private MailService mail;
    private PasswordResetService service;
    private PasswordResetProperties props;

    @BeforeEach
    void setUp() throws Exception {
        dal = mock(UserAuthDal.class);
        weblogic = mock(WeblogicUserAdmin.class);
        mail = mock(MailService.class);
        props = new PasswordResetProperties();
        props.setExemptUsers(Arrays.asList("weblogic", "admin1"));
        service = new PasswordResetService(dal, weblogic, mail,
                new PasswordPolicy(new PasswordProperties()), props);

        UserRecord u = new UserRecord();
        u.setUsername("john");
        u.setEmail("John@Mail.com");
        u.setStatus("ACTIVE");
        u.setAppPasswordHash("oldhash");
        when(dal.findUser("john")).thenReturn(u);
        when(weblogic.userExists("john")).thenReturn(true);
    }

    private String requestAndCaptureToken() {
        service.requestReset("john", "john@mail.com", "http://h/OAS-login", "1.1.1.1");
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mail).send(eq("John@Mail.com"), anyString(), body.capture());
        String text = body.getValue();
        int i = text.indexOf("token=");
        return text.substring(i + 6, i + 6 + 64);
    }

    @Test
    void requestStoresOnlyHashAndSendsLink() throws Exception {
        String token = requestAndCaptureToken();
        ArgumentCaptor<String> stored = ArgumentCaptor.forClass(String.class);
        verify(dal).insertToken(eq("john"), stored.capture(), any(Timestamp.class), anyString());
        assertEquals(PasswordResetService.sha256(token), stored.getValue());
        assertTrue(!stored.getValue().equals(token));
    }

    @Test
    void wrongEmailOrExemptUserSendsNothing() {
        service.requestReset("john", "other@mail.com", "http://h", "ip");
        service.requestReset("admin1", "x@y.com", "http://h", "ip");
        service.requestReset("nobody", "x@y.com", "http://h", "ip");
        verify(mail, never()).send(anyString(), anyString(), anyString());
    }

    private void validToken(String token) throws Exception {
        String h = PasswordResetService.sha256(token);
        when(dal.findToken(h)).thenReturn(new ResetTokenRecord("john",
                new Timestamp(System.currentTimeMillis() + 60000L), null));
        when(dal.consumeToken(eq(h), any(Timestamp.class))).thenReturn(true);
    }

    private static String tok() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 64; i++) {
            sb.append('a');
        }
        return sb.toString();
    }

    @Test
    void successUpdatesOracleHashAndWeblogic() throws Exception {
        String t = tok();
        validToken(t);
        assertEquals(ResetResult.Status.SUCCESS, service.resetPassword(t, GOOD_PW, GOOD_PW).getStatus());
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(dal).updatePasswordHash(eq("john"), hash.capture());
        assertTrue(hash.getValue().startsWith("$2"));          // BCrypt, never plain text
        verify(weblogic).resetPassword("john", GOOD_PW);
    }

    @Test
    void weblogicFailureRollsBackOracleAndReactivatesToken() throws Exception {
        String t = tok();
        validToken(t);
        doThrow(new WeblogicUnavailableException("down")).when(weblogic).resetPassword(anyString(), anyString());
        assertEquals(ResetResult.Status.FAILED, service.resetPassword(t, GOOD_PW, GOOD_PW).getStatus());
        verify(dal).updatePasswordHash("john", "oldhash");
        verify(dal).reactivateToken(PasswordResetService.sha256(t));
    }

    @Test
    void policyAndMismatchAndInvalidToken() throws Exception {
        String t = tok();
        validToken(t);
        assertEquals(ResetResult.Status.POLICY, service.resetPassword(t, "weak", "weak").getStatus());
        assertEquals(ResetResult.Status.MISMATCH, service.resetPassword(t, GOOD_PW, "different").getStatus());
        assertEquals(ResetResult.Status.INVALID_TOKEN, service.resetPassword("zzz", GOOD_PW, GOOD_PW).getStatus());
        verify(weblogic, never()).resetPassword(anyString(), anyString());
    }

    @Test
    void usedOrExpiredTokenRejected() throws Exception {
        String t = tok();
        when(dal.findToken(PasswordResetService.sha256(t))).thenReturn(new ResetTokenRecord("john",
                new Timestamp(System.currentTimeMillis() - 1000L), null));
        assertEquals(ResetResult.Status.INVALID_TOKEN, service.resetPassword(t, GOOD_PW, GOOD_PW).getStatus());
    }
}
