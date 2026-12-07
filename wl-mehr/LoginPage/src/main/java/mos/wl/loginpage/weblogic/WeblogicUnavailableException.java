package mos.wl.loginpage.weblogic;

/** WebLogic (JNDI/JMX) could not be reached or is misconfigured - not a bad-credentials condition. */
public class WeblogicUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WeblogicUnavailableException(String message) {
        super(message);
    }

    public WeblogicUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
