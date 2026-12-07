package mos.wl.usermanagement.service.impl;

import mos.wl.usermanagement.config.WeblogicAdminProperties;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.management.MBeanServerConnection;
import javax.management.ObjectName;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WeblogicUmServiceTest {

    @Test
    void resetPasswordAsAdminShouldInvokeResetUserPasswordOperation() throws Exception {
        MBeanServerConnection mbs = mock(MBeanServerConnection.class);
        when(mbs.getDefaultDomain()).thenReturn("base_domain");

        WeblogicUmService service = new WeblogicUmService(adminProperties());
        ObjectName authenticator = new ObjectName("com.bea:Name=myrealmDefaultAuthenticator,Type=DefaultAuthenticator");
        ReflectionTestUtils.setField(service, "mbs", mbs);
        ReflectionTestUtils.setField(service, "defaultAuthenticator", authenticator);

        service.resetPasswordAsAdmin("user1", "N3wP@ss");

        verify(mbs).invoke(
                eq(authenticator),
                eq("resetUserPassword"),
                eq(new Object[]{"user1", "N3wP@ss"}),
                eq(new String[]{"java.lang.String", "java.lang.String"}));
        verify(mbs, never()).invoke(eq(authenticator), eq("changeUserPassword"), any(Object[].class), any(String[].class));
    }

    @Test
    void changeUserPasswordShouldInvokeChangeUserPasswordOperation() throws Exception {
        MBeanServerConnection mbs = mock(MBeanServerConnection.class);
        when(mbs.getDefaultDomain()).thenReturn("base_domain");

        WeblogicUmService service = new WeblogicUmService(adminProperties());
        ObjectName authenticator = new ObjectName("com.bea:Name=myrealmDefaultAuthenticator,Type=DefaultAuthenticator");
        ReflectionTestUtils.setField(service, "mbs", mbs);
        ReflectionTestUtils.setField(service, "defaultAuthenticator", authenticator);

        service.changeUserPassword("user1", "old-pass", "new-pass");

        verify(mbs).invoke(
                eq(authenticator),
                eq("changeUserPassword"),
                eq(new Object[]{"user1", "old-pass", "new-pass"}),
                eq(new String[]{"java.lang.String", "java.lang.String", "java.lang.String"}));
    }

    private static WeblogicAdminProperties adminProperties() {
        WeblogicAdminProperties properties = new WeblogicAdminProperties();
        properties.setUrl("t3://localhost:7001");
        properties.setUsername("weblogic");
        properties.setPassword("secret");
        return properties;
    }
}
