# Local Compose demo

Build the five executable JARs from the repository's `backend` directory with `./mvnw -B -ntp -DskipTests package` or `mvnw.cmd` on Windows. From the repository root, provide the variables listed in `.env.example` through the process environment or a private Compose environment file. Use separate database passwords for the runtime, migration and initialization accounts. The JWT key paths point to existing PEM files readable by the container user. Keep the private key mounted only in User.

Run `docker compose -p cms-demo config --quiet` and `docker compose -p cms-demo up -d --build`, then open [http://127.0.0.1:8088](http://127.0.0.1:8088). The frontend image builds React with the pinned Node/npm toolchain and serves the output with NGINX. Use the configured ADMIN account for Administration. The customer portal supports registration and sign-in on the same origin.

MySQL waits for initialization before the business services start. Each service runs its own Flyway migrations with its migration account and uses its runtime account for application queries. `docker compose -p cms-demo ps` and service logs show startup. NGINX is the only service with a published host port. Its API proxy forwards to Gateway. Backend services and MySQL remain private.

The owner-approved default for showtime UPDATE applies to Cinema's development profile. Demo Compose uses the base Cinema configuration and keeps UPDATE disabled. The verified Booking inventory grant satisfies the database privilege prerequisite. Demo activation requires separate owner approval.

MySQL uses the project-scoped `mysql-data` named volume. Provisioning runs on first initialization of an empty volume. Changing an environment password later requires corresponding credential rotation on that database. Use `docker compose -p cms-demo down` to stop while retaining data. Use a distinct project name for fresh verification. Host MySQL and its data are outside this topology.

## Run the local demo on Windows

From the repository root, with Docker Desktop running and the pinned tools on PATH:

```powershell
. F:/cms-dev/cms-shell.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File deploy/prepare-demo.ps1
Push-Location backend
.\mvnw.cmd -B -ntp clean package '-Dmaven.test.skip=true'
Pop-Location
docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --build --wait
powershell -NoProfile -ExecutionPolicy Bypass -File deploy/seed-demo.ps1
```

Browse [http://127.0.0.1:8088](http://127.0.0.1:8088). Use `admin@cms-demo.example`, `customer-one@cms-demo.example` or `customer-two@cms-demo.example` and the corresponding locally generated password in `.tmp/demo/demo.env`. Keep that file and its keys private. The seed maintains a seven-date Vietnam schedule for ten films in two demo rooms. It reuses existing records and preserves cancellations. See [Demo guide](../docs/DEMO_GUIDE.md) for browser and technical demonstrations.

```powershell
# Shutdown, retaining data
docker compose --env-file .tmp/demo/demo.env -p cms-demo down
# Start again after shutdown
docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --wait
# Restart an already running demo
docker compose --env-file .tmp/demo/demo.env -p cms-demo restart
# Inspect logs
docker compose --env-file .tmp/demo/demo.env -p cms-demo logs --tail 100
# Check private service health and breaker metrics
docker compose --env-file .tmp/demo/demo.env -p cms-demo exec -T booking-service bash /app/java-health.sh /actuator/health/liveness
docker compose --env-file .tmp/demo/demo.env -p cms-demo exec -T booking-service bash /app/java-health.sh /actuator/metrics/resilience4j.circuitbreaker.state
```

Java readiness checks run on container loopback and include the owned database where applicable. Liveness excludes downstream dependencies. Container logs rotate at 10 MiB with up to three files, and Java services emit structured console logs. Management endpoints are unavailable through the browser origin.
