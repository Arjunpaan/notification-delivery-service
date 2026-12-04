#!/usr/bin/env bash
# Stops Kafka, sends N requests, starts Kafka again and counts how many get delivered.
# Usage: ./scripts/outage-test.sh [N]
set -euo pipefail
cd "$(dirname "$0")/.."
N=${1:-100}
URL=http://localhost:8080/api/notifications

count() {
  docker compose exec -T postgres psql -U app -d notifications -tAc \
    "SELECT count(*) FROM notifications WHERE recipient LIKE '$RUN-%' AND status = '$1'"
}

RUN="outage$(date +%s)"
docker compose stop kafka
trap 'docker compose start kafka >/dev/null' EXIT

accepted=0
for i in $(seq 1 "$N"); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/json' \
    -d "{\"channel\":\"SMS\",\"recipient\":\"$RUN-$i\",\"message\":\"hello\"}")
  if [ "$code" = "202" ]; then accepted=$((accepted + 1)); fi
done
echo "Accepted while Kafka was down: $accepted / $N"
echo "Still pending: $(count PENDING)"

docker compose start kafka
trap - EXIT
for _ in $(seq 1 60); do
  sent=$(count SENT)
  if [ "$sent" -eq "$accepted" ]; then break; fi
  sleep 3
done
echo "Delivered after Kafka came back: $sent / $accepted"
[ "$accepted" -eq "$N" ] && [ "$sent" -eq "$N" ] && echo PASS || { echo FAIL; exit 1; }
