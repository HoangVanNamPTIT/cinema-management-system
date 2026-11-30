#!/bin/bash
set -e
path="${1:-/actuator/health/readiness}"
exec 3<>/dev/tcp/127.0.0.1/8090
printf 'GET %s HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n' "$path" >&3
read -r status <&3
[[ "$status" == 'HTTP/1.1 200 '* ]] || exit 1
cat <&3
