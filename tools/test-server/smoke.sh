#!/usr/bin/env bash
# Console-only smoke checks for the manual Paper test server.
# Usage: bash tools/test-server/smoke.sh <playername>
set -euo pipefail

PLAYER="${1:-}"
if [[ -z "${PLAYER}" ]]; then
  echo "Usage: $0 <playername>" >&2
  exit 1
fi

DIR="$(cd "$(dirname "$0")" && pwd)"
COMPOSE=(docker compose -f "${DIR}/docker-compose.yml")

rcon() {
  "${COMPOSE[@]}" exec -T minecraft rcon-cli "$@"
}

echo "== waiting for RCON =="
for i in $(seq 1 60); do
  if rcon "list" >/dev/null 2>&1; then
    break
  fi
  sleep 5
  if [[ "$i" -eq 60 ]]; then
    echo "RCON did not become ready; check: docker compose logs minecraft" >&2
    exit 1
  fi
done
echo "RCON ready"

echo "== plugin folders/files =="
"${COMPOSE[@]}" exec -T minecraft sh -lc 'ls -la /data/plugins/SSoggyPvP-Manager || true'

echo "== reload config =="
rcon "pvpadmin reload"

echo "== grant debt 2m to ${PLAYER} =="
rcon "pvpadmin player ${PLAYER} setdebt 2m"
rcon "pvpadmin player ${PLAYER} info"

echo "== expected manual follow-ups =="
cat <<EOF
1. Reconnect as ${PLAYER}; /pvp status should show forced PvP and ~2m debt.
2. /pvp off should be blocked with the forced-playtime message.
3. Quit and rejoin: debt must remain (join reminder shown).
4. Stop/start the container: debt must remain, then clear with:
   docker compose -f tools/test-server/docker-compose.yml exec -T minecraft rcon-cli "pvpadmin player ${PLAYER} setdebt 0"
5. Complete rows 6, 7, 15, 18 from tools/test-server/README.md.
EOF
