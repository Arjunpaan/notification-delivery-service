#!/usr/bin/env bash
# Shows the three cases: success, retry then success, and permanent failure.
set -euo pipefail
URL=http://localhost:8080/api/notifications

for who in user flaky fail; do
  id=$(curl -fsS -X POST "$URL" -H 'Content-Type: application/json' \
    -d "{\"channel\":\"EMAIL\",\"recipient\":\"$who@example.com\",\"message\":\"hello\"}" \
    | sed -E 's/.*"id":"([^"]+)".*/\1/')
  echo "$who -> $id"
  ids="${ids:-} $id"
done

echo "Waiting for retries to finish..."
sleep 15
for id in $ids; do curl -fsS "$URL/$id"; echo; done
