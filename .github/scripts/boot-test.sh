#!/usr/bin/env bash
# Starts a real Paper server with the plugin, runs a few console commands and fails on plugin errors.
# Usage: .github/scripts/boot-test.sh <minecraft-version> <plugin.jar>
set -euo pipefail

version="$1"
plugin="$(realpath "$2")"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
cd "$work"

url="$(curl -fsSL --retry 3 "https://fill.papermc.io/v3/projects/paper/versions/${version}/builds/latest" \
  | jq -er '.downloads."server:default".url')"
curl -fsSL --retry 3 -o server.jar "$url"
mkdir plugins
cp "$plugin" plugins/
echo "eula=true" > eula.txt
printf 'level-type=minecraft\\:flat\ngenerate-structures=false\nonline-mode=false\nserver-port=25599\n' > server.properties

mkfifo console
java -Xmx1500M -jar server.jar --nogui < console > server.log 2>&1 &
server=$!
exec 3> console

wait_for() {
  for _ in $(seq "$2"); do
    grep -q "$1" server.log && return 0
    kill -0 "$server" 2>/dev/null || break
    sleep 1
  done
  echo "::error::Paper ${version}: never saw '$1'"
  tail -n 60 server.log
  exit 1
}

wait_for 'Done (' 300
echo "pvpadmin zone list" >&3
wait_for 'There are no PvP zones yet' 20
echo "pvpadmin reload" >&3
wait_for 'Reloaded config.yml' 20
echo "stop" >&3
exec 3>&-
wait "$server"

test -f plugins/SSoggyPvP-Manager/config.yml
test -f plugins/SSoggyPvP-Manager/playerdata.yml
if grep -E 'at org\.SSoggy|(WARN|ERROR).*SSoggyPvP|Could not load.*SSoggyPvP' server.log; then
  echo "::error::Paper ${version}: the plugin logged a problem"
  exit 1
fi
echo "Paper ${version}: OK"
