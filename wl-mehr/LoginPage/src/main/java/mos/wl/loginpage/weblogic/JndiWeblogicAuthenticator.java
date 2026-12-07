package mos.wl.loginpage.weblogic;

import mos.wl.loginpage.config.WeblogicAdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.naming.AuthenticationException;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.naming.NoPermissionException;
import java.util.Hashtable;

/**
 * Validates credentials by opening a t3 JNDI context as the user.
 * Success of InitialContext creation == WebLogic accepted the credentials.
 */
@Component
public class JndiWeblogicAuthenticator implements WeblogicAuthenticator {

    private static final Logger log = LoggerFactory.getLogger(JndiWeblogicAuthenticator.class);
    private static final String FACTORY = "weblogic.jndi.WLInitialContextFactory";

    private final WeblogicAdminProperties props;

    public JndiWeblogicAuthenticator(WeblogicAdminProperties props) {
        this.props = props;
    }

    @Override
    public boolean authenticate(String username, String password) {
        // WebLogic treats an empty password as anonymous -> must never reach it
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return false;
        }
        if (props.getUrl() == null || props.getUrl().trim().isEmpty()) {
            throw new WeblogicUnavailableException("weblogic.admin.url (WEBLOGIC_ADMIN_URL) is not configured");
        }

        Hashtable<String, Object> env = new Hashtable<String, Object>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, FACTORY);
        env.put(Context.PROVIDER_URL, props.getUrl().trim());
        env.put(Context.SECURITY_PRINCIPAL, username);
        env.put(Context.SECURITY_CREDENTIALS, password);

        Context ctx = null;
        try {
            ctx = new InitialContext(env);
            return true;
        } catch (AuthenticationException e) {
            return false;
        } catch (NoPermissionException e) {
            return false;
        } catch (SecurityException e) {
            return false;
        } catch (NamingException e) {
            Throwable root = e.getRootCause();
            if (root instanceof SecurityException) {
                return false;
            }
            log.error("WebLogic JNDI authentication unavailable: {}", e.toString());
            throw new WeblogicUnavailableException("WebLogic is not reachable", e);
        } finally {
            // closing pops the identity pushed on the current thread
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (NamingException ignored) {
                    // nothing to do
                }
            }
        }
    }
}
