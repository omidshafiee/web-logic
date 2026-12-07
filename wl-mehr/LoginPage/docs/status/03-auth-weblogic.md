# 03 WebLogic auth + admin password reset — DONE (untested on live WebLogic)

- `weblogic/JndiWeblogicAuthenticator`: `InitialContext` with `weblogic.jndi.WLInitialContextFactory`, PROVIDER_URL=`WEBLOGIC_ADMIN_URL`, principal/credentials = the user. Success = valid. Empty password is rejected before reaching WebLogic (would be anonymous). Auth/permission errors → false; connectivity errors → `WeblogicUnavailableException`.
- `weblogic/JmxWeblogicUserAdmin`: same JMX approach as UserManagement (domainruntime → DefaultAuthenticator), only `userExists` and `resetUserPassword` (admin credentials, no old password).
- Risk to verify live: WebLogic's own lockout counter also counts our failed logins; our lock (5/15 min) is set so we stop calling WebLogic once locked.
