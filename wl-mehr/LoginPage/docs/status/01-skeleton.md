# 01 Skeleton / config — DONE

Files: `pom.xml` (copied; added `spring-boot-starter-mail`, test `spring-security-test`, finalName=`OAS-login`),
`LoginPageApplication` (excludes `UserDetailsServiceAutoConfiguration`), `webapp/WEB-INF/web.xml`,
`weblogic.xml` (context-root `OAS-login`, session cookie `OASLOGINSESSIONID`, prefer-application-packages incl. javax.mail/com.sun.mail),
`application.properties`, `.env` (new keys appended, values empty), `.gitignore`,
`config/*Properties` (WeblogicAdmin, Db, Oas, Lock, Password, PasswordReset, Mail).
Static assets copied from UserManagement (bootstrap, app.css, all.min.css, webfonts, Yekan, logos); duplicate `fontawesome.min.css` removed.

Property keys (all env-overridable): see `application.properties` (OAS_*, LOGIN_LOCK_*, PASSWORD_*, PASSWORD_RESET_*, APP_PUBLIC_BASE_URL, MAIL_*).
