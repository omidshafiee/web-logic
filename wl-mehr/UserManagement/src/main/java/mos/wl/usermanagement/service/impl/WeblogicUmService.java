package mos.wl.usermanagement.service.impl;

import mos.wl.usermanagement.config.WeblogicAdminProperties;
import mos.wl.usermanagement.exception.ResourceNotFoundException;
import mos.wl.usermanagement.service.SyncOracleResult;
import mos.wl.usermanagement.service.UmService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.management.*;
import javax.management.modelmbean.ModelMBeanInfo;
import javax.management.remote.*;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.lang.reflect.Method;
import java.util.*;

@Service("weblogicBackendUmService")
public class WeblogicUmService implements UmService {

    private static final Logger log = LoggerFactory.getLogger(WeblogicUmService.class);

    private final WeblogicAdminProperties adminProperties;

    private MBeanServerConnection mbs;
    private JMXConnector jmxConnector;
    private ObjectName defaultAuthenticator;

    public WeblogicUmService(WeblogicAdminProperties adminProperties) {
        this.adminProperties = adminProperties;
    }

    // ─── Connection Management ────────────────────────────────────────────────

    private synchronized MBeanServerConnection getMbs() throws Exception {
        if (mbs != null) {
            try {
                mbs.getDefaultDomain();
                return mbs;
            } catch (Exception e) {
                log.warn("JMX connection stale. Reconnecting...");
                closeConnection();
            }
        }

        // User/group JMX operations require an authenticated admin subject.
        // Local JNDI runs as anonymous (principals=[]) and is denied for security MBeans.
        mbs = connectRemoteDomainRuntime();
        if (mbs != null) {
            return mbs;
        }

        mbs = connectLocalDomainRuntime();
        if (mbs != null) {
            log.warn("Connected via local JNDI without admin credentials; security operations may be denied");
            return mbs;
        }

        throw new IllegalStateException("Unable to connect to WebLogic Domain Runtime MBean server.");
    }

    private MBeanServerConnection connectRemoteDomainRuntime() throws Exception {
        Map<String, Object> env = new HashMap<>();
        env.put(JMXConnector.CREDENTIALS, new String[]{adminProperties.getUsername(), adminProperties.getPassword()});
        env.put(JMXConnectorFactory.PROTOCOL_PROVIDER_PACKAGES, "weblogic.management.remote");

        String adminUrl = adminProperties.getUrl();
        String stripped = adminUrl.trim().replace("t3://", "");
        String[] parts = stripped.split(":");
        String host = parts[0];
        int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 7001;

        if (host.isEmpty()) {
            throw new IllegalStateException(
                    "weblogic.admin.url (env WEBLOGIC_ADMIN_URL) is not a valid t3://host:port URL: '"
                            + adminUrl + "'");
        }

        JMXServiceURL serviceUrl = new JMXServiceURL(
                "t3", host, port, "/jndi/weblogic.management.mbeanservers.domainruntime");

        jmxConnector = JMXConnectorFactory.connect(serviceUrl, env);
        MBeanServerConnection connection = jmxConnector.getMBeanServerConnection();
        log.info("Connected to WebLogic Domain Runtime via remote JMX at {}", adminUrl);
        return connection;
    }

    private MBeanServerConnection connectLocalDomainRuntime() {
        for (String jndiName : new String[]{"java:comp/env/jmx/domainRuntime", "java:comp/jmx/domainRuntime"}) {
            try {
                InitialContext ctx = new InitialContext();
                Object ref = ctx.lookup(jndiName);
                if (ref instanceof MBeanServerConnection) {
                    log.debug("Using local MBeanServerConnection from {}", jndiName);
                    return (MBeanServerConnection) ref;
                }
                if (ref instanceof MBeanServer) {
                    log.debug("Wrapping local MBeanServer from {}", jndiName);
                    return wrapLocalMBeanServer((MBeanServer) ref);
                }
            } catch (NamingException e) {
                log.debug("JNDI lookup failed for {}: {}", jndiName, e.getMessage());
            } catch (Exception e) {
                log.debug("Local connection failed for {}: {}", jndiName, e.getMessage());
            }
        }
        return null;
    }

    private static MBeanServerConnection wrapLocalMBeanServer(MBeanServer server) throws Exception {
        Class<?> handlerClass = Class.forName("weblogic.management.MBeanServerInvocationHandler");
        Method method = handlerClass.getMethod("newMBeanServerConnection", MBeanServer.class);
        return (MBeanServerConnection) method.invoke(null, server);
    }

    private synchronized void closeConnection() {
        try {
            if (jmxConnector != null) {
                jmxConnector.close();
            }
        } catch (Exception ignored) {
        }
        jmxConnector = null;
        mbs = null;
        defaultAuthenticator = null;
    }

    // ─── Centralized Invocation ───────────────────────────────────────────────

    private Object safeInvoke(ObjectName on, String op, Object[] params, String[] sig) throws Exception {
        try {
            return getMbs().invoke(on, op, params, sig);
        } catch (Exception e) {
            throw translateJmxException(op, on, e);
        }
    }

    private Object safeGetAttribute(ObjectName on, String attribute) throws Exception {
        try {
            return getMbs().getAttribute(on, attribute);
        } catch (Exception e) {
            throw translateJmxException("getAttribute:" + attribute, on, e);
        }
    }

    private RuntimeException translateJmxException(String op, ObjectName on, Exception e) {
        ResourceNotFoundException notFound = toNotFoundException(e);
        if (notFound != null) {
            log.warn("{} on {}: {}", op, on, notFound.getMessage());
            return notFound;
        }

        String msg = String.format(
                "JMX operation '%s' failed on %s: %s",
                op, on, resolveExceptionMessage(e));
        log.error(msg, e);
        return new RuntimeException(msg, e);
    }

    private static ResourceNotFoundException toNotFoundException(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof MBeanException && ((MBeanException) current).getTargetException() != null) {
                current = ((MBeanException) current).getTargetException();
                continue;
            }

            String className = current.getClass().getName();
            String message = current.getMessage();
            if (className.endsWith("NotFoundException")
                    || (message != null && message.contains("can not be found"))) {
                return new ResourceNotFoundException(simplifyWebLogicNotFoundMessage(message));
            }
            current = current.getCause();
        }
        return null;
    }

    private static String simplifyWebLogicNotFoundMessage(String message) {
        if (message == null || message.isEmpty()) {
            return "Resource not found.";
        }
        int bracketEnd = message.indexOf(']');
        if (bracketEnd >= 0 && bracketEnd + 1 < message.length()) {
            return message.substring(bracketEnd + 1).trim();
        }
        return message;
    }

    private static String resolveExceptionMessage(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isEmpty()) {
                return current.getMessage();
            }
            if (current instanceof MBeanException && ((MBeanException) current).getTargetException() != null) {
                current = ((MBeanException) current).getTargetException();
                continue;
            }
            current = current.getCause();
        }
        return ex.getClass().getSimpleName();
    }

    // ─── Realm & Provider Helpers ─────────────────────────────────────────────

    private ObjectName getDefaultRealm() throws Exception {
        ObjectName ds = new ObjectName(
                "com.bea:Name=DomainRuntimeService,Type=weblogic.management.mbeanservers.domainruntime.DomainRuntimeServiceMBean");
        ObjectName domainConfig = (ObjectName) safeGetAttribute(ds, "DomainConfiguration");
        ObjectName secConfig = (ObjectName) safeGetAttribute(domainConfig, "SecurityConfiguration");
        ObjectName realm = (ObjectName) safeGetAttribute(secConfig, "DefaultRealm");
        if (realm == null) {
            throw new IllegalStateException("Default security realm not found.");
        }
        return realm;
    }

    /**
     * DefaultAuthenticator implements UserReader, UserEditor, GroupReader, GroupEditor, GroupMemberLister.
     */
    private ObjectName getDefaultAuthenticator() throws Exception {
        if (defaultAuthenticator != null) {
            return defaultAuthenticator;
        }

        ObjectName[] providers = (ObjectName[]) safeGetAttribute(getDefaultRealm(), "AuthenticationProviders");
        if (providers == null || providers.length == 0) {
            throw new IllegalStateException("No authentication providers found in default realm.");
        }

        for (ObjectName provider : providers) {
            String type = provider.getKeyProperty("Type");
            String name = provider.getKeyProperty("Name");
            if ((type != null && type.contains("DefaultAuthenticator"))
                    || (name != null && name.contains("DefaultAuthenticator"))) {
                defaultAuthenticator = provider;
                log.info("Using authentication provider {}", defaultAuthenticator);
                return defaultAuthenticator;
            }
        }

        for (ObjectName provider : providers) {
            MBeanInfo info = getMbs().getMBeanInfo(provider);
            if (info instanceof ModelMBeanInfo) {
                String className = (String) ((ModelMBeanInfo) info).getMBeanDescriptor().getFieldValue("interfaceClassName");
                if (className != null && className.contains("DefaultAuthenticator")) {
                    defaultAuthenticator = provider;
                    log.info("Using authentication provider {} ({})", defaultAuthenticator, className);
                    return defaultAuthenticator;
                }
            }
            for (MBeanOperationInfo operation : info.getOperations()) {
                if ("listUsers".equals(operation.getName())) {
                    defaultAuthenticator = provider;
                    log.info("Using authentication provider {} (supports listUsers)", defaultAuthenticator);
                    return defaultAuthenticator;
                }
            }
        }

        throw new IllegalStateException(
                "DefaultAuthenticator not found. Available providers: " + Arrays.toString(providers));
    }

    // ─── Cursor Handler ───────────────────────────────────────────────────────

    private List<String> fetchFromCursor(ObjectName provider, String listMethod, Object[] params, String[] sig) throws Exception {
        Object result = invokeListRaw(provider, listMethod, params, sig);
        if (!(result instanceof String)) {
            throw new IllegalStateException("Expected cursor identifier from " + listMethod + " but got "
                    + (result == null ? "null" : result.getClass().getName()));
        }
        String cursor = (String) result;
        List<String> results = new ArrayList<>();
        try {
            while (Boolean.TRUE.equals(safeInvoke(
                    provider, "haveCurrent", new Object[]{cursor}, new String[]{"java.lang.String"}))) {
                results.add((String) safeInvoke(
                        provider, "getCurrentName", new Object[]{cursor}, new String[]{"java.lang.String"}));
                safeInvoke(provider, "advance", new Object[]{cursor}, new String[]{"java.lang.String"});
            }
        } finally {
            safeInvoke(provider, "close", new Object[]{cursor}, new String[]{"java.lang.String"});
        }
        return results;
    }

    private List<String> fetchListWithFallback(ObjectName provider, String listMethod, InvocationCandidate[] candidates)
            throws Exception {
        Exception lastMethodMismatch = null;
        for (InvocationCandidate candidate : candidates) {
            try {
                Object result = invokeListRaw(provider, listMethod, candidate.params, candidate.signature);
                return toListResult(provider, result);
            } catch (Exception ex) {
                if (isMethodMismatch(ex)) {
                    lastMethodMismatch = ex;
                    continue;
                }
                throw translateJmxException(listMethod, provider, ex);
            }
        }
        if (lastMethodMismatch != null) {
            throw translateJmxException(listMethod, provider, lastMethodMismatch);
        }
        return Collections.emptyList();
    }

    private Object invokeListRaw(ObjectName provider, String listMethod, Object[] params, String[] sig) throws Exception {
        return getMbs().invoke(provider, listMethod, params, sig);
    }

    private List<String> toListResult(ObjectName provider, Object result) throws Exception {
        if (result == null) {
            return Collections.emptyList();
        }
        if (result instanceof String) {
            String cursor = (String) result;
            List<String> results = new ArrayList<String>();
            try {
                while (Boolean.TRUE.equals(safeInvoke(
                        provider, "haveCurrent", new Object[]{cursor}, new String[]{"java.lang.String"}))) {
                    results.add((String) safeInvoke(
                            provider, "getCurrentName", new Object[]{cursor}, new String[]{"java.lang.String"}));
                    safeInvoke(provider, "advance", new Object[]{cursor}, new String[]{"java.lang.String"});
                }
            } finally {
                safeInvoke(provider, "close", new Object[]{cursor}, new String[]{"java.lang.String"});
            }
            return results;
        }
        if (result instanceof String[]) {
            return Arrays.asList((String[]) result);
        }
        if (result instanceof Collection) {
            List<String> values = new ArrayList<String>();
            for (Object item : (Collection<?>) result) {
                values.add(item == null ? null : item.toString());
            }
            return values;
        }
        throw new IllegalStateException("Unsupported list result type: " + result.getClass().getName());
    }

    private boolean isMethodMismatch(Exception ex) {
        String message = resolveExceptionMessage(ex);
        return message != null
                && (message.contains("Cannot find the method")
                || message.contains("No such operation")
                || message.contains("No operation")
                || message.contains("not found"));
    }

    private static InvocationCandidate candidate(Object[] params, String[] signature) {
        return new InvocationCandidate(params, signature);
    }

    private static final class InvocationCandidate {
        private final Object[] params;
        private final String[] signature;

        private InvocationCandidate(Object[] params, String[] signature) {
            this.params = params;
            this.signature = signature;
        }
    }

    // ─── Service Methods ────────────────────────────────────────────────────────

    @Override
    public List<String> listUsers() throws Exception {
        ObjectName auth = getDefaultAuthenticator();
        return fetchListWithFallback(auth, "listUsers", new InvocationCandidate[]{
                candidate(new Object[]{"*", Integer.valueOf(Integer.MAX_VALUE)}, new String[]{"java.lang.String", "int"}),
                candidate(new Object[]{"*", Integer.valueOf(Integer.MAX_VALUE)}, new String[]{"java.lang.String", "java.lang.Integer"}),
                candidate(new Object[]{"*", 0}, new String[]{"java.lang.String", "int"}),
                candidate(new Object[]{"*", Integer.valueOf(0)}, new String[]{"java.lang.String", "java.lang.Integer"}),
                candidate(new Object[]{"*"}, new String[]{"java.lang.String"})
        });
    }

    @Override
    public boolean userExists(String username) throws Exception {
        Object result = safeInvoke(
                getDefaultAuthenticator(), "userExists", new Object[]{username}, new String[]{"java.lang.String"});
        return Boolean.TRUE.equals(result);
    }

    @Override
    public List<String> listGroups() throws Exception {
        ObjectName auth = getDefaultAuthenticator();
        return fetchListWithFallback(auth, "listGroups", new InvocationCandidate[]{
                candidate(new Object[]{"*", Integer.valueOf(Integer.MAX_VALUE)}, new String[]{"java.lang.String", "int"}),
                candidate(new Object[]{"*", Integer.valueOf(Integer.MAX_VALUE)}, new String[]{"java.lang.String", "java.lang.Integer"}),
                candidate(new Object[]{"*", 0}, new String[]{"java.lang.String", "int"}),
                candidate(new Object[]{"*", Integer.valueOf(0)}, new String[]{"java.lang.String", "java.lang.Integer"}),
                candidate(new Object[]{"*"}, new String[]{"java.lang.String"})
        });
    }

    @Override
    public List<String> listRoles() throws Exception {
        return listGroups();
    }

    @Override
    public String getGroupDescription(String groupName) throws Exception {
        Object result = safeInvoke(
                getDefaultAuthenticator(), "getGroupDescription", new Object[]{groupName}, new String[]{"java.lang.String"});
        return result == null ? "" : result.toString();
    }

    @Override
    public void createRole(String roleName, String description) throws Exception {
        createGroup(roleName, description);
    }

    @Override
    public void deleteRole(String roleName) throws Exception {
        deleteGroup(roleName);
    }

    @Override
    public boolean isBackendAvailable() {
        try {
            MBeanServerConnection connection = getMbs();
            return connection != null && connection.getDefaultDomain() != null;
        } catch (Exception ex) {
            log.warn("WebLogic backend is not available: {}", resolveExceptionMessage(ex));
            return false;
        }
    }

    @Override
    public String getUserDescription(String username) throws Exception {
        Object result = safeInvoke(
                getDefaultAuthenticator(), "getUserDescription", new Object[]{username}, new String[]{"java.lang.String"});
        return result == null ? "" : result.toString();
    }

    @Override
    public List<String> listGroupsForUser(String username) throws Exception {
        if (!userExists(username)) {
            throw new ResourceNotFoundException("User " + username + " can not be found.");
        }
        ObjectName auth = getDefaultAuthenticator();
        return fetchListWithFallback(auth, "listMemberGroups", new InvocationCandidate[]{
                candidate(
                        new Object[]{username, "*", Integer.valueOf(Integer.MAX_VALUE)},
                        new String[]{"java.lang.String", "java.lang.String", "int"}),
                candidate(
                        new Object[]{username, "*", Integer.valueOf(Integer.MAX_VALUE)},
                        new String[]{"java.lang.String", "java.lang.String", "java.lang.Integer"}),
                candidate(
                        new Object[]{username, "*", 0},
                        new String[]{"java.lang.String", "java.lang.String", "int"}),
                candidate(
                        new Object[]{username, "*", Integer.valueOf(0)},
                        new String[]{"java.lang.String", "java.lang.String", "java.lang.Integer"}),
                candidate(
                        new Object[]{username, "*"},
                        new String[]{"java.lang.String", "java.lang.String"}),
                candidate(
                        new Object[]{username},
                        new String[]{"java.lang.String"})
        });
    }

    @Override
    public void createUser(String u, String p, String d) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "createUser",
                new Object[]{u, p, d},
                new String[]{"java.lang.String", "java.lang.String", "java.lang.String"});
    }

    @Override
    public void deleteUser(String u) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "removeUser", new Object[]{u}, new String[]{"java.lang.String"});
    }

    @Override
    public void resetPasswordAsAdmin(String u, String p) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "resetUserPassword",
                new Object[]{u, p},
                new String[]{"java.lang.String", "java.lang.String"});
    }

    @Override
    public void changeUserPassword(String u, String oldPassword, String newPassword) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "changeUserPassword",
                new Object[]{u, oldPassword, newPassword},
                new String[]{"java.lang.String", "java.lang.String", "java.lang.String"});
    }

    @Override
    public void createGroup(String g, String d) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "createGroup",
                new Object[]{g, d},
                new String[]{"java.lang.String", "java.lang.String"});
    }

    @Override
    public void deleteGroup(String g) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "removeGroup", new Object[]{g}, new String[]{"java.lang.String"});
    }

    @Override
    public void addUserToGroup(String g, String u) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "addMemberToGroup",
                new Object[]{g, u},
                new String[]{"java.lang.String", "java.lang.String"});
    }

    @Override
    public void removeUserFromGroup(String g, String u) throws Exception {
        safeInvoke(getDefaultAuthenticator(), "removeMemberFromGroup",
                new Object[]{g, u},
                new String[]{"java.lang.String", "java.lang.String"});
    }

    @Override
    public List<String> listUsersInGroup(String g) throws Exception {
        if (!groupExists(g)) {
            throw new ResourceNotFoundException("Group " + g + " can not be found.");
        }
        ObjectName auth = getDefaultAuthenticator();
        return fetchListWithFallback(auth, "listGroupMembers", new InvocationCandidate[]{
                candidate(
                        new Object[]{g, "*", Integer.valueOf(Integer.MAX_VALUE)},
                        new String[]{"java.lang.String", "java.lang.String", "int"}),
                candidate(
                        new Object[]{g, "*", Integer.valueOf(Integer.MAX_VALUE)},
                        new String[]{"java.lang.String", "java.lang.String", "java.lang.Integer"}),
                candidate(
                        new Object[]{g, "*", 0},
                        new String[]{"java.lang.String", "java.lang.String", "int"}),
                candidate(
                        new Object[]{g, "*", Integer.valueOf(0)},
                        new String[]{"java.lang.String", "java.lang.String", "java.lang.Integer"}),
                candidate(
                        new Object[]{g, "*"},
                        new String[]{"java.lang.String", "java.lang.String"}),
                candidate(
                        new Object[]{g},
                        new String[]{"java.lang.String"})
        });
    }

    @Override
    public SyncOracleResult syncOracleFromWeblogic() {
        throw new UnsupportedOperationException(
                "Direct WebLogic backend service cannot sync Oracle. Use orchestrated 'weblogicUmService'.");
    }

    @Override
    public boolean groupExists(String groupName) throws Exception {
        Object result = safeInvoke(
                getDefaultAuthenticator(), "groupExists", new Object[]{groupName}, new String[]{"java.lang.String"});
        return Boolean.TRUE.equals(result);
    }
}
