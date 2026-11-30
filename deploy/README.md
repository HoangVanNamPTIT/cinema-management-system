# Local Compose demo

Build the five executable JARs from the repository's `backend` directory with `./mvnw -B -ntp -DskipTests package` or `mvnw.cmd` on Windows. From the repository root, provide the variables listed in `.env.example` through the process environment or a private Compose environment file. Use separate database passwords for the runtime, migration and initialization accounts. The JWT key paths point to existing PEM files readable by the container user. Keep the private key mounted only in User.

Run `docker compose -p cms-demo config --quiet` and `docker compose -p cms-demo up -d --build`, then open [http://127.0.0.1:8088](http://127.0.0.1:8088). The frontend image builds React with the pinned Node/npm toolchain and serves the output with NGINX. Use the configured ADMIN account for Administration. The customer portal supports registration and sign-in on the same origin.

MySQL waits for initialization before the business services start. Each service runs its own Flyway migrations with its migration account and uses its runtime account for application queries. `docker compose -p cms-demo ps` and service logs show startup. NGINX is the only service with a published host port. Its API proxy forwards to Gateway. Backend services and MySQL remain private.

The owner-approved default for showtime UPDATE applies to Cinema's development profile. Demo Compose uses the base Cinema configuration and keeps UPDATE disabled. The verified Booking inventory grant satisfies the database privilege prerequisite. Demo activation requires separate owner approval.

MySQL uses the project-scoped `mysql-data` named volume. Provisioning runs on first initialization of an empty volume. Changing an environment password later requires corresponding credential rotation on that database. Use `docker compose -p cms-demo down` to stop while retaining data. Use a distinct project name for fresh verification. Host MySQL and its data are outside this topology.
