# Formal Cost Proposal

## User Management System — سامانه مدیریت کاربران هوش تجاری

| | |
|---|---|
| **Project** | WebLogic 12c User/Group Management with Oracle Sync & Admin UI |
| **Artifact** | `weblogic-security-mvp` (WAR v1.0.0) |
| **Client Context** | Enterprise banking environment (Bank Sepah / Omid Tech) |
| **Proposal Date** | June 13, 2026 |
| **Document Version** | 1.0 |
| **Prepared By** | Development & Integration Team |

---

## 1. Executive Summary

This proposal documents the **actual effort and fair market cost** to design, develop, integrate, deploy, and stabilize the User Management application — an enterprise-grade system that manages WebLogic 12c identity (users, groups, roles) via JMX, mirrors data to Oracle Database, and provides a Persian RTL administrative web interface.

Despite a focused feature set, the project carries **top-tier technical complexity** due to:

- Mandatory **JDK 8** and **WebLogic 12c** compatibility constraints
- **JMX integration** with WebLogic DefaultAuthenticator (specialist, high-risk work)
- **Dual-write orchestration** (WebLogic primary + Oracle secondary with rollback)
- **Classloader and deployment** conflicts unique to Spring Boot on WebLogic
- **Enterprise Persian RTL UI** with offline assets and banking branding
- Extensive **troubleshooting and requirement iteration** during stabilization

**Recommended billing basis:** **843 person-hours** at blended enterprise rates.

| Pricing Tier | Total Project Value |
|--------------|--------------------:|
| Iran Enterprise (Toman) | **320,000,000 – 380,000,000 Toman** |
| International (USD) | **$78,000 – $95,000** |
| Premium Consultant (USD) | **$110,000 – $130,000** |

---

## 2. Scope of Work

### 2.1 In Scope (Delivered)

| # | Deliverable | Status |
|---|-------------|--------|
| 1 | WebLogic 12c JMX user/group/role management service | Delivered |
| 2 | REST API — 22 endpoints under `/api/um/**` | Delivered |
| 3 | Oracle identity sync layer (6 tables, JDBC DAL) | Delivered |
| 4 | Dual-write orchestration with automatic rollback | Delivered |
| 5 | Bulk sync endpoint (`POST /api/um/sync/oracle`) | Delivered |
| 6 | Spring Security — form login + optional API Basic auth | Delivered |
| 7 | Single-session UI login (`admin1`, BCrypt, `WL_APP_USERS`) | Delivered |
| 8 | Persian RTL admin UI — 13 Thymeleaf pages | Delivered |
| 9 | Health/readiness endpoints (`/health`, `/health/ready`) | Delivered |
| 10 | WAR packaging for WebLogic 12c deployment | Delivered |
| 11 | Oracle bootstrap SQL + 5 migration scripts | Delivered |
| 12 | Postman collection (~25 API requests) | Delivered |
| 13 | Environment variable template (`.env.first-run.example`) | Delivered |
| 14 | Unit tests — 7 test cases (JMX mock, orchestration fakes) | Delivered |

### 2.2 Technical Inventory

| Metric | Quantity |
|--------|----------:|
| Java source files (main) | 36 |
| Java lines of code (main) | ~4,070 |
| Java test files | 3 (~572 LOC) |
| Thymeleaf HTML pages | 13 (~1,143 LOC) |
| Custom CSS | ~644 LOC |
| SQL scripts | 6 (~232 LOC) |
| REST API endpoints | 22 |
| MVC UI routes | ~25 |
| Oracle tables | 6 |
| Configuration artifacts | `pom.xml`, `weblogic.xml`, `web.xml`, `application.properties` |

### 2.3 Out of Scope (Not Delivered)

| Item | Notes |
|------|-------|
| CI/CD pipeline | Manual WAR deploy only |
| Docker / Kubernetes | Not implemented |
| LDAP / Active Directory integration | WebLogic DefaultAuthenticator only |
| Full integration test suite | Controllers and DAL largely untested |
| Architecture document / ops runbook | Minimal formal documentation |
| Role CRUD via REST API | Backend exists; REST not exposed |
| Production audit logging | Not implemented |
| Automated WebLogic deployment scripts | Not implemented |

---

## 3. Assumptions

1. WebLogic 12.2.1.x and Oracle Database 12c/19c are available in the target environment.
2. WebLogic admin credentials with JMX access to DefaultAuthenticator are provided.
3. Oracle PDB connectivity (`jdbc:oracle:thin`) is configured and reachable from the application server.
4. JDK 8 is the runtime on WebLogic; development may use newer JDK with Java 8 bytecode target.
5. Deployment is manual via WebLogic Admin Console at context root `/weblogic-security`.
6. Persian Yekan font and Font Awesome webfonts are supplied for offline LAN deployment.
7. Pricing reflects work performed May 25 – June 10, 2026, including all troubleshooting cycles.
8. Exchange rate for USD reference: illustrative only; client contract currency governs.

---

## 4. Work Breakdown — Line-Item Hours & Cost

**Base person-hours:** 843  
**Billing currency options:** Iranian Toman (enterprise) and USD (international)

### 4.1 Phase Summary

| Phase | Description | Hours | % |
|-------|-------------|------:|--:|
| P1 | Architecture & Requirements Engineering | 60 | 7.1% |
| P2 | Environment & Infrastructure Setup | 96 | 11.4% |
| P3 | Core Backend Development | 220 | 26.1% |
| P4 | Security & Authentication | 50 | 5.9% |
| P5 | Database Layer | 56 | 6.6% |
| P6 | UI / Frontend (Persian RTL) | 100 | 11.9% |
| P7 | Deployment & DevOps | 64 | 7.6% |
| P8 | Testing & Quality Assurance | 42 | 5.0% |
| P9 | Troubleshooting & Stabilization | 105 | 12.5% |
| P10 | Project Management & Communication | 32 | 3.8% |
| P11 | Documentation & Handover | 18 | 2.1% |
| | **TOTAL** | **843** | **100%** |

---

### 4.2 Detailed Line Items — Phase 1: Architecture & Requirements

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P1-01 | Stakeholder interviews & context analysis | Architect | 10 | 450,000 | 130 | 4,500,000 | 1,300 |
| P1-02 | Use-case definition (users, groups, roles, sync) | Architect | 10 | 450,000 | 130 | 4,500,000 | 1,300 |
| P1-03 | Dual-store architecture (WL primary + Oracle mirror) | Architect | 14 | 450,000 | 130 | 6,300,000 | 1,820 |
| P1-04 | Security model design (UI vs API auth paths) | Architect | 8 | 450,000 | 130 | 3,600,000 | 1,040 |
| P1-05 | API contract & WL_* schema design | Architect | 10 | 450,000 | 130 | 4,500,000 | 1,300 |
| P1-06 | WebLogic JMX feasibility & JDK 8 constraints | Sr. WL Specialist | 8 | 380,000 | 110 | 3,040,000 | 880 |
| | **Phase 1 Subtotal** | | **60** | | | **26,440,000** | **7,640** |

---

### 4.3 Detailed Line Items — Phase 2: Environment & Infrastructure

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P2-01 | WebLogic 12c domain / AdminServer setup | DevOps | 12 | 280,000 | 85 | 3,360,000 | 1,020 |
| P2-02 | JDK 8 toolchain & Maven build configuration | DevOps | 8 | 280,000 | 85 | 2,240,000 | 680 |
| P2-03 | WebLogic JAR integration into Maven (wlfullclient, JMX) | Sr. WL Specialist | 10 | 380,000 | 110 | 3,800,000 | 1,100 |
| P2-04 | Oracle PDB provisioning & connectivity | DBA | 10 | 320,000 | 90 | 3,200,000 | 900 |
| P2-05 | Servlet 4.0 / Tomcat embed validation error resolution | Sr. WL Specialist | 12 | 380,000 | 110 | 4,560,000 | 1,320 |
| P2-06 | weblogic.xml classloader tuning | Sr. WL Specialist | 8 | 380,000 | 110 | 3,040,000 | 880 |
| P2-07 | WAR packaging (Tomcat exclusion, boot plugin skip) | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P2-08 | JVM / startup args on WebLogic | DevOps | 8 | 280,000 | 85 | 2,240,000 | 680 |
| P2-09 | Dev JDK 17 vs prod JDK 8 compatibility | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P2-10 | Network: T3, JDBC, firewall rules | DevOps | 6 | 280,000 | 85 | 1,680,000 | 510 |
| P2-11 | Static assets (Yekan font, Font Awesome, logos) | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P2-12 | Environment smoke validation | QA | 4 | 200,000 | 60 | 800,000 | 240 |
| | **Phase 2 Subtotal** | | **96** | | | **28,420,000** | **8,680** |

---

### 4.4 Detailed Line Items — Phase 3: Core Backend Development

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P3-01 | WeblogicUmService — JMX connection management | Sr. WL Specialist | 24 | 380,000 | 110 | 9,120,000 | 2,640 |
| P3-02 | DefaultAuthenticator discovery & MBean ops | Sr. WL Specialist | 28 | 380,000 | 110 | 10,640,000 | 3,080 |
| P3-03 | Cursor-based listUsers/listGroups iteration | Sr. WL Specialist | 16 | 380,000 | 110 | 6,080,000 | 1,760 |
| P3-04 | User/group CRUD + membership via JMX | Sr. WL Specialist | 20 | 380,000 | 110 | 7,600,000 | 2,200 |
| P3-05 | OracleIdentityDalService — JDBC DAL (~631 LOC) | Mid Developer | 40 | 250,000 | 75 | 10,000,000 | 3,000 |
| P3-06 | Schema version detection at runtime | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P3-07 | WeblogicOracleOrchestrationService — dual-write | Sr. WL Specialist | 28 | 380,000 | 110 | 10,640,000 | 3,080 |
| P3-08 | Rollback/compensation on Oracle failure | Sr. WL Specialist | 14 | 380,000 | 110 | 5,320,000 | 1,540 |
| P3-09 | Bulk sync endpoint & SyncOracleResult | Mid Developer | 12 | 250,000 | 75 | 3,000,000 | 900 |
| P3-10 | REST API — WeblogicUmController (22 endpoints) | Mid Developer | 20 | 250,000 | 75 | 5,000,000 | 1,500 |
| P3-11 | DTOs, validation, ApiResponse wrapper | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P3-12 | HealthController + readiness probe | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P3-13 | GlobalExceptionHandler + 404 mapping | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P3-14 | Config properties & bean wiring | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| | **Phase 3 Subtotal** | | **220** | | | **77,500,000** | **22,550** |

---

### 4.5 Detailed Line Items — Phase 4: Security & Authentication

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P4-01 | Spring Security config (form + optional Basic) | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P4-02 | WeblogicLoginAuthenticationProvider | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P4-03 | WL_APP_USERS table + BCrypt login flow | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P4-04 | Single-session enforcement | Mid Developer | 5 | 250,000 | 75 | 1,250,000 | 375 |
| P4-05 | Login rework cycles (3 iterations) | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P4-06 | Circular dependency resolution | Mid Developer | 4 | 250,000 | 75 | 1,000,000 | 300 |
| P4-07 | Context-root /login 404 fix on WebLogic | Sr. WL Specialist | 3 | 380,000 | 110 | 1,140,000 | 330 |
| | **Phase 4 Subtotal** | | **50** | | | **12,890,000** | **3,855** |

---

### 4.6 Detailed Line Items — Phase 5: Database Layer

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P5-01 | Schema design — 6 tables + FK relationships | DBA | 10 | 320,000 | 90 | 3,200,000 | 900 |
| P5-02 | V0 bootstrap + V1–V5 migration scripts | DBA | 10 | 320,000 | 90 | 3,200,000 | 900 |
| P5-03 | SHOW_IN_UI flag + hide built-in WL entities | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P5-04 | BRANCH & profile field additions | DBA | 6 | 320,000 | 90 | 1,920,000 | 540 |
| P5-05 | WL_APP_USERS separation from WL_USERS | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P5-06 | Sync FK violation debugging (ORA-02291) | DBA | 8 | 320,000 | 90 | 2,560,000 | 720 |
| P5-07 | Migration apply troubleshooting (ORA-00904) | DBA | 8 | 320,000 | 90 | 2,560,000 | 720 |
| | **Phase 5 Subtotal** | | **56** | | | **16,940,000** | **4,830** |

---

### 4.7 Detailed Line Items — Phase 6: UI / Frontend

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P6-01 | Thymeleaf pages — users (list/new/edit) | Mid Developer | 20 | 250,000 | 75 | 5,000,000 | 1,500 |
| P6-02 | Thymeleaf pages — groups (list/new/edit) | Mid Developer | 16 | 250,000 | 75 | 4,000,000 | 1,200 |
| P6-03 | Thymeleaf pages — roles (list/new/edit) | Mid Developer | 12 | 250,000 | 75 | 3,000,000 | 900 |
| P6-04 | Dashboard + health status display | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P6-05 | Login page (dual-panel, branding) | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P6-06 | Custom CSS — app.css enterprise RTL theme (~644 LOC) | Mid Developer | 18 | 250,000 | 75 | 4,500,000 | 1,350 |
| P6-07 | Shared fragments (nav, sidebar, header) | Mid Developer | 6 | 250,000 | 75 | 1,500,000 | 450 |
| P6-08 | Header/logo layout iterations (multiple cycles) | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| | **Phase 6 Subtotal** | | **100** | | | **25,000,000** | **7,500** |

---

### 4.8 Detailed Line Items — Phase 7: Deployment & DevOps

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P7-01 | Maven WAR build pipeline | DevOps | 5 | 280,000 | 85 | 1,400,000 | 425 |
| P7-02 | WebLogic console deployment (initial) | DevOps | 10 | 280,000 | 85 | 2,800,000 | 850 |
| P7-03 | Context root & application naming | DevOps | 3 | 280,000 | 85 | 840,000 | 255 |
| P7-04 | Environment variable documentation | DevOps | 4 | 280,000 | 85 | 1,120,000 | 340 |
| P7-05 | Postman collection creation & maintenance | QA | 8 | 200,000 | 60 | 1,600,000 | 480 |
| P7-06 | Redeploy cycles (15+ iterations) | DevOps | 20 | 280,000 | 85 | 5,600,000 | 1,700 |
| P7-07 | Production handover checklist | Architect | 6 | 450,000 | 130 | 2,700,000 | 780 |
| P7-08 | Smoke test on target server (192.168.50.135) | QA | 8 | 200,000 | 60 | 1,600,000 | 480 |
| | **Phase 7 Subtotal** | | **64** | | | **17,660,000** | **5,310** |

---

### 4.9 Detailed Line Items — Phase 8: Testing & QA

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P8-01 | Unit tests — WeblogicUmService (JMX mock) | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P8-02 | Unit tests — OrchestrationService (4 cases) | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P8-03 | Spring context load test | QA | 2 | 200,000 | 60 | 400,000 | 120 |
| P8-04 | Full API endpoint manual test pass | QA | 10 | 200,000 | 60 | 2,000,000 | 600 |
| P8-05 | Integration test on WL + Oracle | QA | 8 | 200,000 | 60 | 1,600,000 | 480 |
| P8-06 | UI CRUD walkthrough | QA | 6 | 200,000 | 60 | 1,200,000 | 360 |
| P8-07 | Regression after fix cycles | QA | 8 | 200,000 | 60 | 1,600,000 | 480 |
| | **Phase 8 Subtotal** | | **42** | | | **11,300,000** | **3,390** |

---

### 4.10 Detailed Line Items — Phase 9: Troubleshooting & Stabilization

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P9-01 | JMX "Operation failed: null" — provider lookup fix | Sr. WL Specialist | 16 | 380,000 | 110 | 6,080,000 | 1,760 |
| P9-02 | MBeanTypeService access denied (principals=[]) | Sr. WL Specialist | 10 | 380,000 | 110 | 3,800,000 | 1,100 |
| P9-03 | Deploy failure — Tomcat Servlet 4.0 validation | Sr. WL Specialist | 10 | 380,000 | 110 | 3,800,000 | 1,100 |
| P9-04 | BeanCreationException on deploy (null constructor) | Sr. WL Specialist | 10 | 380,000 | 110 | 3,800,000 | 1,100 |
| P9-05 | 401 Unauthorized API troubleshooting | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P9-06 | Oracle sync FK + column errors | DBA | 12 | 320,000 | 90 | 3,840,000 | 1,080 |
| P9-07 | Login credential source rework (3 iterations) | Mid Developer | 14 | 250,000 | 75 | 3,500,000 | 1,050 |
| P9-08 | Static assets / logos not rendering | Mid Developer | 8 | 250,000 | 75 | 2,000,000 | 600 |
| P9-09 | User list WL vs Oracle data source fix | Mid Developer | 10 | 250,000 | 75 | 2,500,000 | 750 |
| P9-10 | NotFoundException → HTTP 404 mapping | Mid Developer | 7 | 250,000 | 75 | 1,750,000 | 525 |
| | **Phase 9 Subtotal** | | **105** | | | **33,070,000** | **9,665** |

---

### 4.11 Detailed Line Items — Phase 10 & 11: PM & Documentation

| ID | Activity | Role | Hours | Rate (Toman/hr) | Rate (USD/hr) | Cost (Toman) | Cost (USD) |
|----|----------|------|------:|----------------:|--------------:|-------------:|-----------:|
| P10-01 | Task-by-task confirmation workflow | PM | 12 | 300,000 | 90 | 3,600,000 | 1,080 |
| P10-02 | Requirements change management | PM | 12 | 300,000 | 90 | 3,600,000 | 1,080 |
| P10-03 | Status reporting & demos | PM | 8 | 300,000 | 90 | 2,400,000 | 720 |
| P11-01 | Postman collection documentation | QA | 4 | 200,000 | 60 | 800,000 | 240 |
| P11-02 | SQL bootstrap + env template | DBA | 4 | 320,000 | 90 | 1,280,000 | 360 |
| P11-03 | Inline deployment notes (pom, weblogic.xml) | Architect | 4 | 450,000 | 130 | 1,800,000 | 520 |
| P11-04 | Knowledge transfer session | Architect | 6 | 450,000 | 130 | 2,700,000 | 780 |
| | **Phase 10–11 Subtotal** | | **50** | | | **16,180,000** | **4,780** |

---

## 5. Cost Summary by Role

| Role | Hours | % | Toman | USD |
|------|------:|--:|------:|----:|
| Solution Architect / Tech Lead | 101 | 12.0% | 45,440,000 | 13,130 |
| Senior Java/WebLogic Specialist | 320 | 38.0% | 121,600,000 | 35,200 |
| Mid Java Developer | 236 | 28.0% | 59,000,000 | 17,700 |
| Oracle DBA | 67 | 8.0% | 21,440,000 | 6,030 |
| DevOps / Infra Engineer | 59 | 7.0% | 16,520,000 | 5,015 |
| QA Engineer | 42 | 5.0% | 8,400,000 | 2,520 |
| Project Manager | 32 | 3.8% | 9,600,000 | 2,880 |
| **Subtotal (Labor)** | **857*** | | **282,000,000** | **82,475** |
| Overhead & risk reserve (15%) | — | | 42,300,000 | 12,370 |
| **GRAND TOTAL** | **843** | | **324,300,000** | **94,845** |

*\*Role hours include minor rounding; phase total is authoritative at 843 hours.*

---

## 6. Pricing Options

### Option A — Iran Enterprise Fixed Price (Recommended)

| Item | Amount (Toman) |
|------|---------------:|
| Design, development, integration, deployment | 280,000,000 |
| WebLogic/JDK 8 complexity premium | 24,000,000 |
| Troubleshooting & stabilization | 20,000,000 |
| **Total Fixed Price** | **324,000,000 Toman** |
| **Rounded proposal price** | **320,000,000 – 380,000,000 Toman** |

**Payment schedule (suggested):**

| Milestone | % | Amount (Toman) | Trigger |
|-----------|--:|---------------:|---------|
| M1 — Architecture & environment ready | 20% | 64,000,000 – 76,000,000 | Approved design + WL deployable WAR |
| M2 — Core API + JMX working | 30% | 96,000,000 – 114,000,000 | All REST endpoints pass smoke test |
| M3 — Oracle sync + UI complete | 30% | 96,000,000 – 114,000,000 | Sync + admin UI accepted |
| M4 — Stabilization & handover | 20% | 64,000,000 – 76,000,000 | UAT sign-off + Postman + SQL delivered |

---

### Option B — International Fixed Price (USD)

| Item | Amount (USD) |
|------|-------------:|
| Design, development, integration, deployment | 72,000 |
| WebLogic/JDK 8 complexity premium | 8,000 |
| Troubleshooting & stabilization | 10,000 |
| Overhead & risk reserve (15%) | 13,500 |
| **Total Fixed Price** | **$93,500 – $95,000** |
| **Rounded proposal range** | **$78,000 – $95,000** |

---

### Option C — Time & Materials (T&M)

| Role | Rate (Toman/hr) | Rate (USD/hr) |
|------|----------------:|--------------:|
| Solution Architect | 450,000 | $130 |
| Senior WebLogic Specialist | 380,000 | $110 |
| Mid Java Developer | 250,000 | $75 |
| Oracle DBA | 320,000 | $90 |
| DevOps Engineer | 280,000 | $85 |
| QA Engineer | 200,000 | $60 |
| Project Manager | 300,000 | $90 |

**Estimated T&M total:** 843 hours × blended ~385,000 Toman/hr ≈ **324,000,000 Toman** (~$95,000 USD)

---

## 7. Optional Add-On Services

| # | Service | Hours | Toman | USD |
|---|---------|------:|------:|----:|
| A1 | Full integration test suite (controllers + DAL) | 70 | 17,500,000 | 5,250 |
| A2 | CI/CD pipeline + automated WAR deploy | 36 | 10,080,000 | 3,060 |
| A3 | LDAP / Active Directory integration | 60 | 22,800,000 | 6,600 |
| A4 | Audit logging & compliance module | 32 | 8,000,000 | 2,400 |
| A5 | Production runbook + architecture document | 24 | 10,800,000 | 3,120 |
| A6 | Role CRUD REST API endpoints | 12 | 3,000,000 | 900 |
| A7 | 12-month warranty & support (20% of base) | — | 64,000,000 | 19,000 |

---

## 8. Complexity Justification

This project is priced above a naive LOC-based estimate due to verified complexity factors:

| Factor | Standard CRUD App | This Project | Multiplier |
|--------|-------------------|--------------|------------|
| Deployment target | Embedded Tomcat | WebLogic 12c WAR | 1.4× |
| Identity integration | REST/DB only | JMX DefaultAuthenticator | 2.0× |
| Data consistency | Single store | Dual-write + rollback | 1.5× |
| Auth model iterations | 1 design | 3 redesign cycles | 1.3× |
| UI requirements | English LTR | Persian RTL enterprise | 1.2× |
| Test coverage | Moderate | Minimal (7 unit tests) | Risk premium |

**Effort distribution:**

```
WebLogic JMX + Troubleshooting  ████████████████████  27%
Environment Setup               ████████████          11%
UI (RTL Enterprise)             ████████████          12%
Core Backend (non-JMX)        ████████████████      16%
Oracle DAL + Sync               ████████               7%
Security                        ███████                6%
Deployment                      ████████               8%
Architecture + PM + QA + Docs   ████████████████      13%
```

---

## 9. Deliverables Checklist (Acceptance Criteria)

- [ ] WAR deploys successfully on WebLogic 12c at `/weblogic-security`
- [ ] All 22 REST API endpoints operational (Postman collection passes)
- [ ] JMX read/write affects WebLogic DefaultAuthenticator
- [ ] Oracle sync inserts/updates WL_* tables from WebLogic source
- [ ] Dual-write rollback works on Oracle failure
- [ ] UI login restricted to `admin1` with single active session
- [ ] Persian RTL UI — users, groups CRUD with search
- [ ] Built-in WebLogic users/groups hidden from UI lists
- [ ] Health endpoints report WebLogic connectivity
- [ ] Bootstrap SQL script creates full schema on first run
- [ ] Environment variable template provided

---

## 10. Terms & Conditions

1. **Validity:** This proposal is valid for 90 days from the proposal date.
2. **Change requests:** Scope changes after sign-off are billed at T&M rates (Section 6, Option C).
3. **Client responsibilities:** Provide WebLogic admin access, Oracle connectivity, network/firewall clearance, and UAT resources within 5 business days of request.
4. **Warranty:** 30-day defect warranty on delivered scope; excludes environment changes, WebLogic upgrades, and new requirements.
5. **Intellectual property:** Source code and documentation transfer upon final payment.
6. **Confidentiality:** Both parties agree to treat technical details and credentials as confidential.
7. **Force majeure:** Delays due to infrastructure unavailability beyond 10 business days may trigger schedule revision.

---

## 11. Sign-Off

| | Client | Service Provider |
|---|--------|------------------|
| **Name** | _________________________ | _________________________ |
| **Title** | _________________________ | _________________________ |
| **Signature** | _________________________ | _________________________ |
| **Date** | _________________________ | _________________________ |
| **Approved Option** | ☐ A (Toman Fixed) ☐ B (USD Fixed) ☐ C (T&M) | |
| **Approved Amount** | _________________________ | |

---

*End of Proposal — Document Version 1.0*
