package mos.wl.loginpage.service;

import mos.wl.loginpage.config.PasswordProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy(new PasswordProperties());

    @Test
    void acceptsStrongPassword() {
        assertTrue(policy.validate("Str0ng!Passw0rd#", "user1").isEmpty());
    }

    @Test
    void rejectsShortPassword() {
        assertEquals(1, policy.validate("Ab!cdefghij", "user1").size());
    }

    @Test
    void rejectsMissingClasses() {
        assertEquals(1, policy.validate("alllowercase!!!!", "user1").size());   // no upper
        assertEquals(1, policy.validate("ALLUPPERCASE!!!!", "user1").size());   // no lower
        assertEquals(1, policy.validate("NoSpecialChars1234", "user1").size()); // no special
    }

    @Test
    void rejectsPasswordContainingUsername() {
        assertEquals(1, policy.validate("MyUser1!Password", "user1").size());
    }
}
