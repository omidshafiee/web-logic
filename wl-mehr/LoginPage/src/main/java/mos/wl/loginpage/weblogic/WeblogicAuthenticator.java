package mos.wl.loginpage.weblogic;

public interface WeblogicAuthenticator {

    /**
     * @return true if WebLogic accepts the credentials, false if they are wrong/locked.
     * @throws WeblogicUnavailableException when WebLogic cannot be reached.
     */
    boolean authenticate(String username, String password);
}
