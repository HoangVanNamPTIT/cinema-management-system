# INC01 r1 — XSP-IP01 foundation evidence

- Owner approval in this session names INC01 handoff r1 and XSP01-T02, T01, T03. Baseline `8d58b51279627310a59c72c05a802cbed315e723`, branch `feature/inc01-foundation`. Owner acceptance pending.
- Execution date 2026-11-27 ICT. Windows 11 x64; CMS PowerShell initialized from F:. Resource checkpoint 23:04 ICT: C: 2.61 GiB free, F: 127.57 GiB free, 4.47 GiB RAM available. Sequential verification. No application, migration or release PASS.

## XSP01-T02 dependency compatibility

SIC01 WBS prerequisite; SIC02 owner-confirmed exact baseline and relevant snapshots; SIC03 approved candidate stack and scoped graphs; SIC04 existing host preflight/readiness evidence; SIC05 toolchain and resources available; SIC06 existing isolated JDBC/Flyway evidence, N/A to new web probes; SIC07 reactive/servlet separation, auth not exercised; SIC08 effective graphs and isolated web startup; SIC09 exact probe and evidence boundary in handoff; SIC10 effective.

| Criterion | Command and expected | Actual / evidence | Result |
| --- | --- | --- | --- |
| IRA-SV14 / IRA-DEP18 toolchain and managed dependencies | Reuse verified pinned Java, Maven Wrapper, Boot 4.1.3/Cloud 2025.1.5 effective POM, frontend and real-MySQL checks | [Environment setup](environment-setup-r1.md), [environment readiness](environment-readiness-r1.md). Exact application graphs and release gates remain separate. | PASS for scoped foundation |
| Reactive Gateway and servlet dependency compatibility | Run `mvn.cmd -B -ntp -f <probe>/pom.xml compile spring-boot:run dependency:tree` in each disposable probe. Expect active reactive and servlet contexts respectively, HTTP 404 for an unmapped probe path, no servlet or persistence dependency in the Gateway, and no WebFlux in MVC. | Both startup/HTTP markers and graph assertions passed at 23:04 ICT. `.tmp/inc01/{gateway,mvc}/run.log` and `dependencies.txt`. Maven command times 26.525 s and 10.600 s. | PASS |

Scoped T02 compatibility verified. TD04 and unrelated inherited gates retain their existing disposition.

## XSP01-T01 repository and Maven foundation

SIC01 prerequisite; SIC02 relevant approved snapshots verified against the owner baseline; SIC03 scoped Maven contract sufficient; SIC04 T02 applicable evidence verified; SIC05 none outstanding for this scope; SIC06 no DB/API/TX behavior; SIC07 reactive Gateway and servlet dependency split verified; SIC08 reactor and dependency boundary checks; SIC09 scoped Maven files; SIC10 effective.

Added the Maven parent, Wrapper 3.3.4 scripts and checked Maven 3.9.16 distribution, and five child POMs. Project-local Maven coordinates use group `cms` and version `0.1.0`. No Java package name is imposed.

- PASS — `backend/mvnw.cmd -B -ntp verify dependency:tree -DoutputFile=target/inc01-dependencies.txt`, from backend at 23:05 ICT. Expected parent and five successful module builds, WebFlux/Netty without Servlet or persistence in Gateway, MVC/Tomcat without WebFlux or Gateway in four services. All six reactor entries and all five tree checks passed. See `.tmp/inc01/reactor.log`, `reactor-boundaries.txt`, and module-local `target/inc01-dependencies.txt`. Successful Maven time 2.613 s.
- First verification flagged `tomcat-embed-el` with an overly broad pattern. The transitive EL library is not the Tomcat servlet runtime. The corrected assertion rejects servlet classes, Tomcat core/websocket, and persistence dependencies. Reactor artifacts have no application entry points in this scope.

## XSP01-T03 development configuration

SIC01 prerequisite; SIC02 approved source and exact baseline verified; SIC03 service identity, port and external configuration rules recovered; SIC04 T01 scope verified; SIC05 host ports and resources available for isolated startup; SIC06 N/A to service names/ports; SIC07 no routes, auth configuration or credentials enabled; SIC08 Spring startup, HTTP and resource checks; SIC09 scoped config and docs; SIC10 effective.

Added five module-local application configurations, commented external-variable examples and README instructions.

| Criterion | Expected / method | Actual / artifact | Result |
| --- | --- | --- | --- |
| Configured names and ports | Disposable Spring entry points load the actual module YAML with `--spring.config.location`, bind only to loopback and return HTTP 404 for an unmapped path | Gateway 8080, User 8081, Cinema 8082, Booking 8083 and Payment 8084 all matched the actual bound ports and Spring names. `.tmp/inc01/config-<module>.log`. | PASS |
| External port override | Set process `SERVER_PORT=0` for the disposable User probe. Expect YAML default overridden and an ephemeral port bound. | Port 57879, configured value 0. `.tmp/inc01/config-env-override.log`. | PASS |
| Reactor resource processing | `backend/mvnw.cmd -B -ntp verify`. Compare module YAML and processed classpath resource SHA-256. | Six reactor entries succeeded and all five resource hashes matched. `.tmp/inc01/reactor-config.log`, 2.213 s. | PASS |

Final resource checkpoint at 23:07 ICT: F: 127.56 GiB free, C: 3.15 GiB free, 5.23 GiB RAM available. MySQL80 remained Running. Prior environment evidence was reused. The reactor contains no application entry points or CMS tests, so configuration startup evidence is from disposable probes.

## Group disposition

Authorized group executed and verified. Owner review and acceptance pending. No out-of-scope service code, production startup, container changes, application migrations, approved document changes, or phase 8 activity. All inherited blockers remain as applicable. Full INC01 is incomplete. No further slice is authorized. Local review diff is the feature branch against the approved base. Push/PR checkpoint has not been reached.

Human effort and total automated time Unknown. Measured command timings are recorded above. Elapsed window approximately 23:02–23:08 ICT.

## Foundation verification evidence reused

Commit `65cf5a041df3b9abbd913a830afd1bd0480edf9b` received a PASS in static review, with no code changes requested. This records the review result. Formal owner acceptance, where required, remains separate. The native logs below are local, ignored work products. The linked foundation record contains commands, environment, timestamps and per-slice evidence.

| Slice | Native output and result | Local artifact |
| --- | --- | --- |
| XSP01-T02 | PASS. Both Maven probes reported `BUILD SUCCESS`. Their `CMS_WEB_PROBE_OK` markers identified the reactive and servlet web server contexts. | `.tmp/inc01/gateway/run.log:961` and `.tmp/inc01/mvc/run.log:463`, with corresponding `dependencies.txt` files. |
| XSP01-T01 | PASS. Maven reactor reported six `SUCCESS` entries and `BUILD SUCCESS`. The dependency check recorded `CMS_REACTOR_BOUNDARIES_OK`. | `.tmp/inc01/reactor.log:162`, `.tmp/inc01/reactor-boundaries.txt` and each module's `target/inc01-dependencies.txt`. |
| XSP01-T03 | PASS. Five `CMS_CONFIG_OK` markers confirmed ports 8080–8084 and matching application names. The User probe bound ephemeral port 57879 with `SERVER_PORT=0`. The resource-processing reactor reported `BUILD SUCCESS`. | `.tmp/inc01/config-<module>.log`, `.tmp/inc01/config-env-override.log:461` and `.tmp/inc01/reactor-config.log:146`. Disposable probes exercised startup. |

No verification commands were rerun for this review.
