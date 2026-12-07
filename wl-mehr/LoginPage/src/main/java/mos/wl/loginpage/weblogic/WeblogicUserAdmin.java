package mos.wl.loginpage.weblogic;

public interface WeblogicUserAdmin {

    boolean userExists(String username);

    /** Admin reset (no old password needed) on the DefaultAuthenticator. */
    void resetPassword(String username, String newPassword);
}
