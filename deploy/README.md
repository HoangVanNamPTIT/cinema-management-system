# Backend Compose foundation

Build the five executable JARs from the repository's `backend` directory with `./mvnw -B -ntp -DskipTests package` or `mvnw.cmd` on Windows. From the repository root, provide the variables listed in `.env.example` through the process environment or a private Compose environment file. Use separate database passwords for the runtime, migration and initialization accounts. The JWT key paths point to existing PEM files readable by the container user. Keep the private key mounted only in User.

Run `docker compose -p cms-demo config --quiet` and `docker compose -p cms-demo up -d --build`. MySQL waits for initialization before the business services start. Each service runs its own Flyway migrations with its migration account and uses its runtime account for application queries. `docker compose -p cms-demo ps` and service logs show startup. The backend endpoints and MySQL have no published host ports. Frontend/NGINX ingress belongs to XSP-IP11-T02.

MySQL uses the project-scoped `mysql-data` named volume. Provisioning runs on first initialization of an empty volume. Changing an environment password later requires corresponding credential rotation on that database. Use `docker compose -p cms-demo down` to stop while retaining data. Use a distinct project name for fresh verification. Host MySQL and its data are outside this topology.
