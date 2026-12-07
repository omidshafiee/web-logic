# 07 Tests / build — DONE

26 tests, all green: `LoginAttemptTrackerTest` (2), `LoginServiceTest` (8), `PasswordPolicyTest` (4), `PasswordResetServiceTest` (6, incl. rollback), `WebFlowTest` (6, MockMvc: pages, CSRF reject, OAS auto-submit form, uniform forgot answer).
Output: `target/OAS-login.war` (contains jakarta.mail, spring-security-crypto, weblogic.xml; no tomcat-embed).
Not covered: real WebLogic JNDI/JMX, real Oracle SQL, real SMTP, real OAS (integration only possible on the owner's environment).
