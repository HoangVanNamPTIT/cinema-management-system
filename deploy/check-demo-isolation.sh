set -euo pipefail
for service in user cinema booking payment; do
  password_var="CMS_${service^^}_DB_PASSWORD"
  export MYSQL_PWD="${!password_var}"
  mysql --protocol=tcp -h 127.0.0.1 -u "cms_${service}_app" -Nse "SELECT COUNT(*) FROM ${service}_db.flyway_schema_history" >/dev/null
  for foreign in user cinema booking payment; do
    [[ "$foreign" != "$service" ]] || continue
    if output=$(mysql --protocol=tcp -h 127.0.0.1 -u "cms_${service}_app" -Nse "SELECT COUNT(*) FROM ${foreign}_db.flyway_schema_history" 2>&1); then
      echo "Unexpected cross-schema access for $service to $foreign"
      exit 1
    fi
    [[ "$output" =~ ERROR\ (1044|1142) ]]
  done
  echo "PASS $service runtime can read its own schema and is denied reads from the three foreign schemas"
done
