# PROJECT STATE & HANDOVER — UserManagement (`weblogic-security-mvp`)

> این فایل «صورت وضعیت کامل» پروژه است و برای انتقال به پروژه جدید نوشته شده.
> آن را در ریشه یا پوشه `docs/` پروژه جدید کپی کنید و پرامپت بخش ۰ را به AI بدهید.
> تاریخ تهیه: 2026-11-19 | مسیر پروژه مبدأ: `C:\Projects\Weblogic\wl-mehr\UserManagement`
> اطلاعات این سند از خواندن مستقیم کد استخراج شده. هیچ رمز واقعی در آن نیامده.

---

## ۰. پرامپت شروع برای AI در پروژه جدید

```
این فایل (PROJECT_STATE_HANDOVER.md) وضعیت دقیق پروژه قبلی «UserManagement» است.
پروژه جدید بر مبنای آن ساخته می‌شود. قبل از هر کاری:
1. کل این سند را بخوان، به‌ویژه بخش‌های 4 (معماری)، 11 (قراردادهای کد) و 12 (بدهی فنی).
2. بخش 13 را مبنای تصمیم «نگه داریم / تغییر دهیم / حذف کنیم» قرار بده.
3. بخش 15 (تصمیم‌های باز) را از من بپرس و بدون جواب من فرض نکن.
4. کدنویسی مطابق قراردادهای بخش 11 باشد (Java 8، سبک موجود، بدون کتابخانه جدید بدون تأیید).
5. قبل از تغییر، برنامه را بنویس و بعد اجرا کن. در پایان build و تست را اجرا کن.
تغییرات پروژه جدید نسبت به قبلی: <اینجا را پر کنید>
```

---

## ۱. خلاصه پروژه

- **هدف:** مدیریت کاربر، گروه و نقش در **WebLogic 12c** از راه **JMX** (روی `DefaultAuthenticator`). داده‌ها به‌صورت آینه در **Oracle** ذخیره می‌شوند. یک پنل مدیریتی فارسی RTL هم دارد.
- **Artifact:** `wl.um:weblogic-security-mvp:1.0.0`، بسته‌بندی **WAR**.
- **Context root:** `/weblogic-security` (در `weblogic.xml`).
- **محیط هدف:** بانکی (برندینگ بانک مهر ایران، Mehrcom Data). WebLogic نمونه: `t3://192.168.50.135:7001` و Oracle نمونه: `192.168.50.135:1521/ORCLPDB` (محیط توسعه).
- **عنوان UI:** «مدیریت کاربران سامانه هوش تجاری».
- **Git:** ندارد. CI/CD: ندارد. Docker: ندارد.

## ۲. استک و محدودیت‌ها

| مورد | مقدار |
|---|---|
| Java | 1.8 (اجباری، سازگار با WebLogic 12c) |
| Spring Boot | 2.7.18 (parent) |
| ماژول‌ها | web (بدون Tomcat)، validation (بدون `tomcat-embed-el`)، security، thymeleaf، tomcat (provided)، test |
| Servlet | `javax.servlet-api` provided، web.xml نسخه 3.1 |
| Java EE | `javax:javaee-api:7.0` provided |
| WebLogic libs (provided) | `weblogic:12.2.1.3.0`، `wlfullclient:12.2.1.4`، `wls-api:1.0.0`، `com.bea.core:management-jmx:1.0.0`، `management-security-api:1.0.0` |
| JDBC | `DriverManager` خام. **درایور Oracle در pom نیست** و باید روی classpath سرور باشد |
| ORM / Migration | ندارد. SQLها دستی‌اند (نام `V*__` شبیه Flyway است ولی Flyway نیست) |
| `javax.annotation-api` | 1.3.2 (compile) |
| فرانت | Thymeleaf + Bootstrap RTL آفلاین + FontAwesome + فونت Yekan |

**محدودیت‌های WebLogic**
- `spring-boot-maven-plugin` با `<skip>true</skip>` است (fat-jar نمی‌خواهیم).
- `maven-war-plugin` فایل‌های `WEB-INF/lib/tomcat-embed-*.jar` را حذف می‌کند.
- `tomcat-embed-el` حذف شده، چون web-fragment آن Servlet 4 است؛ EL از WebLogic می‌آید.
- `weblogic.xml` گزینه `prefer-application-packages` را برای `org.springframework.*`، `org.apache.*`، `com.fasterxml.jackson.*`، `javax.validation.*`، `org.hibernate.validator.*`، `org.jboss.logging.*` و `com.fasterxml.classmate.*` تنظیم می‌کند.
- JNDI محلی anonymous است و برای MBeanهای امنیتی ممنوع؛ پس اتصال remote با اعتبار admin اولویت دارد.

## ۳. ساختار فایل‌ها و مسئولیت‌ها

```
UserManagement/
├─ pom.xml, mvnw(.cmd), .mvn/
├─ .env, .env.first-run.example      (متغیرهای محیطی؛ .env در .gitignore نیست)
├─ UserManagement.postman_collection.json   (~25 درخواست)
├─ docs/Enterprise-Cost-Proposal-UserManagement.md   (پیشنهاد هزینه، فنی نیست)
└─ src/
   ├─ main/webapp/WEB-INF/{web.xml, weblogic.xml}
   ├─ main/resources/
   │  ├─ application.properties
   │  ├─ db/bootstrap/V0__first_run_full_schema.sql
   │  ├─ db/migration/V1..V5__*.sql
   │  ├─ static/{css,js,images,webfonts,yekan}   (آفلاین)
   │  └─ templates/{Index.html, ui/...}
   ├─ main/java/mos/wl/usermanagement/
   └─ test/java/mos/wl/usermanagement/
```

**کلاس‌های Java** (`mos.wl.usermanagement`)

| کلاس | مسئولیت |
|---|---|
| `UserManagementApplication` | `@SpringBootApplication` + `SpringBootServletInitializer` (هم WAR و هم `main`) |
| `ServletInitializer` | initializer تکراری |
| `config/SecurityConfig` | `WebSecurityConfigurerAdapter`: form login، Basic اختیاری، session واحد، BCrypt، `SessionRegistry` |
| `config/ApiSecurityProperties` | `um.api.security.{enabled,username,password}` |
| `config/WeblogicAdminProperties` | `weblogic.admin.{url,username,password}` با `@NotBlank` (خالی بودن راه‌اندازی را متوقف می‌کند) |
| `security/WeblogicLoginAuthenticationProvider` | فقط `admin1`؛ BCrypt از `WL_APP_USERS`؛ نقش `ROLE_APP_ADMIN` |
| `service/UmService` | اینترفیس 19 متد (کاربر، گروه، نقش، عضویت، sync، سلامت) |
| `service/SyncOracleResult` | شمارنده‌های sync |
| `service/impl/WeblogicUmService` | بین `weblogicBackendUmService`: JMX روی WebLogic |
| `service/impl/WeblogicOracleOrchestrationService` | بین `weblogicUmService` با `@Primary`: dual-write + rollback + sync |
| `service/impl/LocalUmService` | کاملاً comment شده (کد مرده) |
| `sync/config/SyncDbProperties` | `sync.db.{enabled,url,username,password}` |
| `sync/dal/OracleIdentityDal` | اینترفیس DAL |
| `sync/dal/impl/OracleIdentityDalService` | JDBC خام؛ `@ConditionalOnProperty(sync.db.enabled=true)` |
| `sync/model/*` | `WlUserRecord`، `WlUserListRecord`، `WlGroupRecord`، `WlRoleRecord`، `WlAppUserRecord` |
| `dto/*` | `UserRequest`، `ChangePasswordRequest`، `PasswordResetRequest`، `GroupRequest`، `MembershipRequest`، `ApiResponse`، `HealthStatusResponse` |
| `exception/GlobalExceptionHandler` | نگاشت خطاها به `ApiResponse` |
| `exception/ResourceNotFoundException` | → 404 |
| `web/controller/WeblogicUmController` | REST `/api/um/**` |
| `web/controller/HealthController` | `/health*` |
| `web/controller/AuthController` | `/login` |
| `web/controller/UiPageController` | `/` و `/ui` (dashboard) |
| `web/controller/UiApiController` | `/ui/api/summary`، `/ui/api/health` |
| `web/controller/UiUsersController` | CRUD کاربر در UI |
| `web/controller/UiGroupsController` | CRUD گروه در UI |
| `web/controller/UiRolesController` | غیرفعال؛ همه مسیرها به `/ui` ریدایرکت می‌شوند |

**قالب‌ها** (`templates/ui/`): `login`، `dashboard`، `fragments/common`، `users/{list,new,edit}`، `groups/{list,new,edit}`، `roles/{list,new,edit}` (roles بلااستفاده است).

## ۴. معماری و جریان داده

```
Browser/Postman
   │
Controllers (UI / REST)
   │  @Qualifier("weblogicUmService")
WeblogicOracleOrchestrationService  (@Primary)
   ├─► WeblogicUmService ──JMX/t3──► WebLogic DomainRuntime → DefaultAuthenticator   (منبع حقیقت)
   └─► OracleIdentityDal ──JDBC──► Oracle WL_* tables                                (آینه)
```

**قاعده dual-write:** اول WebLogic نوشته می‌شود و بعد Oracle. اگر Oracle خطا بدهد، عمل معکوس روی WebLogic اجرا می‌شود (`rollback(...)`) و `IllegalStateException` (HTTP 409) برمی‌گردد.

| عملیات | جبران در خطای DB |
|---|---|
| createUser / createGroup / createRole | حذف از WebLogic |
| deleteGroup / deleteRole | ایجاد دوباره با description عمومی |
| addUserToGroup / removeUserFromGroup | عمل معکوس |
| **deleteUser** | **قابل جبران نیست** (رمز اصلی معلوم نیست)؛ فقط خطا می‌دهد |
| resetPasswordAsAdmin / changeUserPassword | rollback ندارد؛ بعد از تغییر، upsert کاربر در DB |

اگر `sync.db.enabled=false` باشد، sync بی‌اثر است.

**sync کامل** (`POST /api/um/sync/oracle`): ابتدا گروه‌ها، بعد کاربران، نقش‌ها و سپس عضویت‌ها را upsert می‌کند و `SyncOracleResult` برمی‌گرداند. `WeblogicUmService.syncOracleFromWeblogic` عمداً `UnsupportedOperationException` می‌دهد.

**جزئیات `WeblogicUmService`**
- اتصال: `JMXServiceURL("t3", host, port, "/jndi/weblogic.management.mbeanservers.domainruntime")` با `JMXConnector.CREDENTIALS` و `PROTOCOL_PROVIDER_PACKAGES=weblogic.management.remote`. در صورت شکست، JNDI محلی (`java:comp/env/jmx/domainRuntime`، `java:comp/jmx/domainRuntime`) امتحان می‌شود. اتصال کهنه با `getDefaultDomain()` چک و دوباره ساخته می‌شود.
- پیدا کردن authenticator: `DomainRuntimeService → DomainConfiguration → SecurityConfiguration → DefaultRealm → AuthenticationProviders`، فیلتر روی `DefaultAuthenticator`، نتیجه cache می‌شود.
- عملیات MBean: `createUser`، `removeUser`، `userExists`، `getUserDescription`، `resetUserPassword`، `changeUserPassword`، `createGroup`، `removeGroup`، `groupExists`، `getGroupDescription`، `addMemberToGroup`، `removeMemberFromGroup`، `listUsers`، `listGroups`، `listMemberGroups`، `listGroupMembers`.
- لیست‌ها: `fetchListWithFallback` چند امضای مختلف (با `int`، `Integer`، `0`، بدون count) را امتحان می‌کند. نتیجه می‌تواند cursor (با `advance`/`close`)، `String[]` یا `Collection` باشد.
- **«نقش» در WebLogic همان «گروه» است:** `listRoles=listGroups`، `createRole=createGroup`، `deleteRole=deleteGroup`.
- `isBackendAvailable()` با اتصال و `getDefaultDomain()` بررسی می‌شود.
- خطاها: NotFound (از className یا پیام «can not be found») → `ResourceNotFoundException`. بقیه → `RuntimeException`.

## ۵. مرجع REST و UI

### 5.1 REST — `/api/um` (`WeblogicUmController`، 21 مسیر)
> مستند هزینه «22» نوشته؛ شمارش واقعی کد 21 است.

| Method | Path | Body / Params | توضیح |
|---|---|---|---|
| POST | `/sync/oracle` | — | sync کامل → `SyncOracleResult` |
| POST | `/users` | `UserRequest{username≤128, password 8–128, description≤512}` | ساخت کاربر |
| PUT | `/users/admin/reset-password` | `PasswordResetRequest{username,newPassword}` | ریست رمز |
| PUT | `/users/change-password` | `ChangePasswordRequest{username,oldPassword,newPassword}` | تغییر رمز |
| DELETE | `/users/{username}` | — | حذف |
| GET | `/users` | — | لیست نام‌ها (شامل کاربران پیش‌فرض) |
| GET | `/users/{username}/exists` | — | boolean |
| GET | `/users/{username}/description` | — | رشته |
| GET | `/users/{username}/groups` | — | گروه‌های کاربر |
| POST | `/users/{username}/groups/{groupName}` | — | افزودن به گروه |
| DELETE | `/users/{username}/groups/{groupName}` | — | حذف از گروه |
| POST | `/groups` | `GroupRequest{groupName,description}` | ساخت گروه |
| DELETE | `/groups/{groupName}` | — | حذف |
| GET | `/groups` | — | لیست |
| GET | `/groups/{groupName}/exists` | — | boolean |
| POST | `/groups/members` | query `groupName`,`username` | افزودن عضو |
| POST | `/groups/members/body` | `MembershipRequest` | افزودن عضو |
| DELETE | `/groups/members` | query | حذف عضو |
| DELETE | `/groups/members/body` | `MembershipRequest` | حذف عضو |
| GET | `/groups/{groupName}/members` | — | اعضا |
| GET | `/roles` | — | = لیست گروه‌ها |

پاسخ موفق متن ساده است (مثلاً `"User created successfully."`). فقط خطاها `ApiResponse{success=false,message}` هستند.

| استثنا | HTTP |
|---|---|
| `MethodArgumentNotValidException`، `ConstraintViolationException`، `IllegalArgumentException` | 400 |
| `ResourceNotFoundException` | 404 |
| `IllegalStateException` (شکست sync/rollback) | 409 |
| بقیه | 500 با پیام «Operation failed: …» |

### 5.2 سلامت (عمومی)
- `GET /health` برابر `/health/ready` است.
- `GET /health/live` همیشه UP است.
- `GET /health/ready`: اگر WebLogic در دسترس باشد 200، وگرنه 503 با `DEGRADED`.

### 5.3 UI (نیاز به `ROLE_APP_ADMIN`)
- `GET /` و `/ui` — dashboard (تعداد کاربران و گروه‌های قابل نمایش + وضعیت backend)
- `GET /ui/api/summary`، `GET /ui/api/health`
- کاربران `/ui/users`: `GET ?q=` لیست (از **Oracle** با شمارش گروه‌ها)، `GET/POST /new`، `GET /{u}/edit`، `POST /{u}/profile`، `/{u}/reset-password`، `/{u}/groups/add`، `/{u}/groups/remove`، `/{u}/delete`. فیلدهای پروفایل: displayName, email, mobile, description, department, branch, jobTitle, status, locked.
- گروه‌ها `/ui/groups`: `GET ?q=` لیست، `GET/POST /new`، `GET /{g}/edit`، `POST /{g}/profile`، `/{g}/members/add`، `/{g}/members/remove`، `/{g}/delete`.
- نقش‌ها `/ui/roles/**`: غیرفعال، ریدایرکت به `/ui`.
- `GET/POST /login` و `POST /logout`.
- پیام‌ها با Flash attribute (`errorMessage` و …) و متن فارسی.

## ۶. مدل داده Oracle

اسکریپت اولیه: `db/bootstrap/V0__first_run_full_schema.sql` (روی schema خالی). migrationها: V1 schema، V2 ستون `APP_PASSWORD_HASH`، V3 ستون `BRANCH`، V4 ستون `SHOW_IN_UI`، V5 جدول `WL_APP_USERS` + MERGE کاربر `admin1`.

| جدول | کلید | ستون‌های مهم |
|---|---|---|
| `WL_USERS` | `USERNAME` | USER_DISPLAY_NAME, EMAIL, MOBILE, DESCRIPTION, DEPARTMENT, BRANCH, JOB_TITLE, APP_PASSWORD_HASH, STATUS (ACTIVE/INACTIVE/LOCKED), IS_LOCKED, SHOW_IN_UI, SOURCE_SYSTEM='WEBLOGIC', CREATED_AT, UPDATED_AT |
| `WL_GROUPS` | `GROUPNAME` | DESCRIPTION, STATUS (ACTIVE/INACTIVE), SHOW_IN_UI |
| `WL_ROLES` | `ROLENAME` | DESCRIPTION, STATUS |
| `WL_USER_GROUPS` | (USERNAME, GROUPNAME) | FK با `ON DELETE CASCADE` |
| `WL_ROLE_GROUPS` | (ROLENAME, GROUPNAME) | FK با `ON DELETE CASCADE` |
| `WL_APP_USERS` | `USERNAME` | PASSWORD_HASH (BCrypt)، IS_ACTIVE، IS_LOCKED، LAST_LOGIN_AT |

- **Upsert:** ابتدا UPDATE و اگر ردیفی تغییر نکرد INSERT (بدون MERGE).
- **Schema auto-fix** در `OracleIdentityDalService`: با `USER_TAB_COLUMNS` / `USER_TABLES` وجود `BRANCH`، `SHOW_IN_UI` و `WL_APP_USERS` را بررسی و در صورت نبودن با `ALTER`/`CREATE` می‌سازد. نتیجه در فیلدهای `volatile Boolean` کش می‌شود.
- هر عملیات DAL یک `Connection` جدید با `DriverManager` باز می‌کند (**بدون pool**).
- کاربر اولیه `admin1` است و hash در اسکریپت SQL آمده. رمز متن ساده در کد نیست؛ از صاحب پروژه بپرسید.
- `WL_USERS.APP_PASSWORD_HASH` بلااستفاده است. ورود واقعی از `WL_APP_USERS` انجام می‌شود.
- متدهای DAL: upsert/delete/exists/list برای user/group/role، `listVisibleUsers`/`listVisibleGroups` (`SHOW_IN_UI=1`)، `listUsersWithGroupCounts`، `findUser`، `findGroup`، `add/removeUserFromGroup`، `add/removeRoleFromGroup`، `findAppLoginUser`.
- **پنهان‌سازی:** کاربران `weblogic`/`system` و گروه‌های `Administrators`, `Operators`, `Monitors`, `Deployers`, `AppTesters`, `CrossDomainConnectors` موقع sync با `SHOW_IN_UI=0` ذخیره می‌شوند.

## ۷. امنیت

- **UI:** form login در `/login`، موفقیت → `/ui`. خطا → `/login?error=true`. اگر session فعال دیگری باشد → `/login?sessionActive=true`.
- **فقط `admin1`** می‌تواند وارد شود (ثابت `APP_LOGIN_USERNAME`). بررسی: وجود، `IS_ACTIVE`، `!IS_LOCKED` و `BCrypt.matches`.
- **Session:** `maximumSessions(1)` + `maxSessionsPreventsLogin(true)` (ورود دوم رد می‌شود). `HttpSessionEventPublisher` ثبت شده است.
- **Logout:** `POST /logout` → `/login?logout=true`، حذف `JSESSIONID`.
- **API:** پیش‌فرض باز (هشدار در لاگ). با `UM_API_SECURITY_ENABLED=true` نقش `UM_ADMIN` و `httpBasic` با کاربر درون‌حافظه‌ای BCrypt. اگر نام کاربری یا رمز خالی باشد، راه‌اندازی با `IllegalStateException` شکست می‌خورد.
- **CSRF خاموش است** (`csrf().disable()`).
- عمومی: `/css/**`, `/js/**`, `/images/**`, `/webfonts/**`, `/yekan/**`, `/health*`, `/login`.

## ۸. پیکربندی

`application.properties`: `spring.application.name=UserManagement`

| متغیر محیطی / property | پیش‌فرض | توضیح |
|---|---|---|
| `WEBLOGIC_ADMIN_URL` → `weblogic.admin.url` | خالی (الزامی) | `t3://host:port` |
| `WEBLOGIC_ADMIN_USERNAME` / `PASSWORD` | خالی (الزامی) | کاربر admin وب‌لاجیک |
| `SYNC_DB_ENABLED` → `sync.db.enabled` | `true` | |
| `SYNC_DB_URL` | خالی | `jdbc:oracle:thin:@//host:1521/SERVICE` |
| `SYNC_DB_USERNAME` / `PASSWORD` | خالی | |
| `UM_API_SECURITY_ENABLED` | `false` | |
| `UM_API_SECURITY_USERNAME` / `PASSWORD` | خالی | |

- روی WebLogic این‌ها را باید به‌صورت env یا `-D` به JVM داد. فایل `.env` خودکار توسط Spring خوانده **نمی‌شود** و فقط الگو است.
- بخش `weblogic.jmx.*` در properties comment شده است.
- اگر `sync.db.enabled=true` و url خالی باشد، اولین عملیات DB با `IllegalStateException` شکست می‌خورد.

## ۹. Build، Deploy و اجرا

```powershell
.\mvnw.cmd clean package     # خروجی: target\weblogic-security-mvp.war
.\mvnw.cmd test
```
- نیاز به JDK 8 و دسترسی Maven به jarهای WebLogic (گروه `com.oracle.weblogic` و `com.bea.core`). این‌ها در Maven Central نیستند و باید در repo محلی یا شرکتی نصب شده باشند.
- Deploy: WAR را در WebLogic 12c بارگذاری کنید → `http://<host>:7001/weblogic-security/`.
- قبل از اولین اجرا: SQL بوت‌استرپ در Oracle، سپس تنظیم env/JVM args (بخش ۸).
- اجرای محلی با `main()` به کتابخانه‌های provided نیاز دارد و در IDE تنظیم سفارشی می‌خواهد.
- `.mvn/wrapper` موجود است و `maven-wrapper.jar` در `.gitignore` است.

## ۱۰. تست و کیفیت

| کلاس | تعداد | محتوا |
|---|---|---|
| `WeblogicUmServiceTest` | 2 | reset/change password → فراخوانی عملیات JMX (mock) |
| `WeblogicOracleOrchestrationServiceTest` | 4 | rollback روی خطای DB؛ هشدار deleteUser؛ stress sync؛ sync کامل (Fake DAL) |
| `UserManagementApplicationTests` | 1 | `contextLoads` |

آخرین نتیجه موجود در `target/surefire-reports`: 7 تست، 0 خطا. کنترلرها، DAL، امنیت و UI هیچ تستی ندارند.

## ۱۱. قراردادها و الگوهای کدنویسی (حفظ شود)

- **Java 8 صرف:** بدون `var`، `List.of`، `record`. در کد از `new ArrayList<String>()`، anonymous class برای `RollbackAction` و `Integer.valueOf(...)` استفاده شده است. پکیج: `mos.wl.usermanagement.*`.
- **Constructor injection** (بدون `@Autowired` روی فیلد). DAL شرطی است و با `Optional<OracleIdentityDal>` تزریق می‌شود.
- سرویس را با `@Qualifier("weblogicUmService")` تزریق کنید.
- متدهای `UmService` همه `throws Exception` دارند.
- لاگ: `private static final Logger log = LoggerFactory.getLogger(X.class);` (SLF4J).
- DTOها با Bean Validation (`javax.validation`) و پیام انگلیسی؛ کنترلر با `@Validated` و `@Valid`.
- UI: متن فارسی، پیام موفقیت و خطا با `RedirectAttributes` flash، الگوی Post/Redirect/Get.
- SQL: `PreparedStatement` و `try-with-resources`، جدول‌ها با پیشوند `WL_`.
- کامنت‌ها ترکیب فارسی و انگلیسی‌اند.
- هیچ رمز یا IP واقعی را در سند یا کد جدید ننویسید.

## ۱۲. بدهی فنی و ریسک‌ها

1. فایل خالی 0 بایتی با مسیر اشتباه: `src/main/java/mos/wl/um/UserManagement/src/main/java/mos/wl/usermanagement/sync/dal/impl/OracleIdentityDalService.java` → **حذف شود**.
2. `LocalUmService` کاملاً comment شده است.
3. `ServletInitializer` تکراری است، چون `UserManagementApplication` هم `SpringBootServletInitializer` است.
4. `HELP.md` به Spring Boot 4.0.6 اشاره می‌کند و با 2.7.18 ناسازگار است.
5. `.env` رمز دارد و در `.gitignore` نیست. `.env.first-run.example` هم IP و رمزهای ظاهراً واقعی دارد. قبل از git یا اشتراک‌گذاری پاک‌سازی و رمزها عوض شوند.
6. منطق فیلتر کاربران و گروه‌های پیش‌فرض در `UiPageController`، `UiApiController`، `UiUsersController`، `UiGroupsController` و `WeblogicOracleOrchestrationService` کپی شده است.
7. `UiRolesController` کد مرده دارد (`filterByQuery`، `RoleListItem`، `safeAssignedUsersCount`).
8. `admin1` hardcode است. مدیریت کاربران اپ، تغییر رمز admin و `LAST_LOGIN_AT` پیاده نشده‌اند.
9. CSRF خاموش و API پیش‌فرض باز است.
10. در `UiUsersController.create`، پروفایل بعد از `createUser` جدا upsert می‌شود و در خطای آن rollback نداریم.
11. `resetPasswordAsAdmin` و `changeUserPassword` rollback ندارند. `deleteUser` قابل جبران نیست.
12. DAL بدون pool است. `JMXConnector` singleton با `synchronized` است (گلوگاه همزمانی).
13. `WL_USERS.APP_PASSWORD_HASH` بلااستفاده است.
14. لیست کاربران UI از Oracle می‌آید؛ اگر sync نشده باشد داده کهنه نشان می‌دهد و sync زمان‌بندی‌شده یا تشخیص drift وجود ندارد.
15. با `sync.db.enabled=false` لیست کاربران UI همچنان به Oracle نیاز دارد (ناسازگاری).
16. audit log، pagination، rate limit و تست یکپارچه وجود ندارد.
17. مستند هزینه 22 endpoint نوشته، ولی کد 21 دارد.
18. پوشه‌های `.idea`، `.vscode` و `target` نباید منتقل شوند.

## ۱۳. چه چیزی را منتقل کنیم؟

| بخش | پیشنهاد | دلیل |
|---|---|---|
| `WeblogicUmService` (منطق JMX) | **Keep** | بخش پرهزینه و آزموده‌شده؛ بازنویسی ریسک دارد |
| `UmService` + Orchestration | **Keep** + بهبود | الگوی خوب؛ rollback رمز و حذف کاربر را تکمیل کنید |
| DAL + مدل‌ها + SQL | **Keep / Change** | schema را حفظ کنید؛ به‌جای `DriverManager` از DataSource/pool استفاده کنید |
| `SecurityConfig` + provider | **Change** | `WebSecurityConfigurerAdapter` در Spring Security 6 حذف شده؛ `admin1` را پارامتری کنید |
| DTO و `GlobalExceptionHandler` | **Keep** | اگر Boot 3 شد، `javax.*` → `jakarta.*` |
| کنترلرهای REST | **Keep** | |
| کنترلرهای UI و قالب‌ها | **Keep / Refactor** | کد تکراری فیلتر را یکی کنید |
| `static/` (آفلاین) | **Keep** | |
| `UiRolesController`، `LocalUmService`، `ServletInitializer`، فایل 0 بایتی | **Drop** | کد مرده |
| `pom.xml` | **Keep** | تنظیمات WebLogic را دست‌نخورده بردارید |
| `weblogic.xml` / `web.xml` | **Keep** | context-root را در صورت نیاز عوض کنید |
| `.env` | **Drop** | رمز دارد |
| Postman | **Keep** | بعد از تغییر API به‌روز شود |
| `docs/Enterprise-Cost-Proposal...` | **Drop** | به کد ربطی ندارد |

## ۱۴. چک‌لیست شروع پروژه جدید

1. پوشه را کپی کنید، **بدون** `target/`، `.idea/`، `.vscode/` و `.env`.
2. `git init` بزنید و `.env` را به `.gitignore` اضافه کنید.
3. موارد ۱ تا ۴ بخش ۱۲ را پاک‌سازی کنید.
4. در صورت نیاز `groupId`/`artifactId`/پکیج/context-root را عوض کنید.
5. `.\mvnw.cmd clean test` را بزنید و مطمئن شوید jarهای WebLogic در repo هستند.
6. متغیرهای محیطی و Oracle را تنظیم و SQL بوت‌استرپ را اجرا کنید.
7. روی WebLogic deploy کنید و Postman را اجرا کنید (health → sync → CRUD).
8. کارهای پیشنهادی بعدی: مشترک‌سازی منطق فیلتر، تست‌های `MockMvc` و DAL، connection pool، CSRF، مدیریت کاربران اپ به‌جای `admin1`، pagination، audit.

## ۱۵. تصمیم‌های باز (AI باید بپرسد)

1. پروژه جدید دقیقاً چه چیزی را نسبت به این پروژه تغییر می‌دهد (دامنه، مشتری، ویژگی‌ها)؟
2. نسخه WebLogic، JDK و Spring Boot مقصد چیست؟ (ماندن در Java 8 / Boot 2.7 یا مهاجرت)
3. آیا WebLogic همچنان منبع حقیقت است یا Oracle؟ آیا LDAP/AD لازم است؟
4. مدل ورود به UI: فقط `admin1` یا چند کاربر و نقش؟ آیا SSO لازم است؟
5. آیا بخش Roles در UI باید فعال شود؟
6. آیا migration tool (Flyway/Liquibase) پذیرفته است؟ (الان اسکریپت‌ها دستی‌اند.)
7. آیا CI/CD، Docker یا audit لازم است؟
8. رمز اولیه `admin1` و محل نگهداری secretها چیست؟

---
*پایان سند.*
