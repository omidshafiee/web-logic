package mos.wl.loginpage.weblogic;

import mos.wl.loginpage.config.WeblogicAdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import javax.management.MBeanServerConnection;
import javax.management.ObjectName;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import java.util.HashMap;
import java.util.Map;

/** Same JMX approach as UserManagement (domainruntime + DefaultAuthenticator), reduced to what login needs. */
@Component
public class JmxWeblogicUserAdmin implements WeblogicUserAdmin {

    private static final Logger log = LoggerFactory.getLogger(JmxWeblogicUserAdmin.class);
    private static final String[] STR = {"java.lang.String"};
    private static final String[] STR2 = {"java.lang.String", "java.lang.String"};

    private final WeblogicAdminProperties props;
    private JMXConnector connector;
    private MBeanServerConnection mbs;
    private ObjectName authenticator;

    public JmxWeblogicUserAdmin(WeblogicAdminProperties props) {
        this.props = props;
    }

    @Override
    public synchronized boolean userExists(String username) {
        Object r = invoke("userExists", new Object[]{username}, STR);
        return Boolean.TRUE.equals(r);
    }

    @Override
    public synchronized void resetPassword(String username, String newPassword) {
        invoke("resetUserPassword", new Object[]{username, newPassword}, STR2);
    }

    private Object invoke(String op, Object[] params, String[] sig) {
        try {
            return connection().invoke(authenticator(), op, params, sig);
        } catch (Exception e) {
            closeQuietly();
            log.error("WebLogic JMX operation {} failed: {}", op, e.toString());
            throw new WeblogicUnavailableException("WebLogic operation failed: " + op, e);
        }
    }

    private MBeanServerConnection connection() throws Exception {
        if (mbs != null) {
            try {
                mbs.getDefaultDomain();
                return mbs;
            } catch (Exception stale) {
                closeQuietly();
            }
        }
        String url = props.getUrl() == null ? "" : props.getUrl().trim().replace("t3://", "");
        String[] parts = url.split(":");
        String host = parts[0];
        int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 7001;
        if (host.isEmpty() || props.getUsername() == null || props.getUsername().isEmpty()) {
            throw new IllegalStateException("weblogic.admin.* is not configured");
        }
        Map<String, Object> env = new HashMap<String, Object>();
        env.put(JMXConnector.CREDENTIALS, new String[]{props.getUsername(), props.getPassword()});
        env.put(JMXConnectorFactory.PROTOCOL_PROVIDER_PACKAGES, "weblogic.management.remote");
        JMXServiceURL su = new JMXServiceURL("t3", host, port,
                "/jndi/weblogic.management.mbeanservers.domainruntime");
        connector = JMXConnectorFactory.connect(su, env);
        mbs = connector.getMBeanServerConnection();
        return mbs;
    }

    private ObjectName authenticator() throws Exception {
        if (authenticator != null) {
            return authenticator;
        }
        MBeanServerConnection c = connection();
        ObjectName ds = new ObjectName("com.bea:Name=DomainRuntimeService,"
                + "Type=weblogic.management.mbeanservers.domainruntime.DomainRuntimeServiceMBean");
        ObjectName domainConfig = (ObjectName) c.getAttribute(ds, "DomainConfiguration");
        ObjectName secConfig = (ObjectName) c.getAttribute(domainConfig, "SecurityConfiguration");
        ObjectName realm = (ObjectName) c.getAttribute(secConfig, "DefaultRealm");
        ObjectName[] providers = (ObjectName[]) c.getAttribute(realm, "AuthenticationProviders");
        if (providers != null) {
            for (ObjectName p : providers) {
                String type = p.getKeyProperty("Type");
                String name = p.getKeyProperty("Name");
                if ((type != null && type.contains("DefaultAuthenticator"))
                        || (name != null && name.contains("DefaultAuthenticator"))) {
                    authenticator = p;
                    return p;
                }
            }
        }
        throw new IllegalStateException("DefaultAuthenticator not found in default realm");
    }

    @PreDestroy
    public synchronized void closeQuietly() {
        try {
            if (connector != null) {
                connector.close();
            }
        } catch (Exception ignored) {
            // nothing to do
        }
        connector = null;
        mbs = null;
        authenticator = null;
    }
}
