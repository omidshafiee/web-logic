package mos.wl.usermanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "um.api.security.username=test-admin",
        "um.api.security.password=test-password",
        "weblogic.admin.url=t3://localhost:7001",
        "weblogic.admin.username=test-weblogic",
        "weblogic.admin.password=test-secret"
})
class UserManagementApplicationTests {

    @Test
    void contextLoads() {
    }

}
