#!/usr/bin/env bash
# Starts a real server with the plugin or mod, runs a few console commands and fails on errors.
# Usage: .github/scripts/boot-test.sh <paper|fabric|neoforge|forge> <minecraft-version> <jar> [loader-version]
set -euo pipefail

kind="$1"
version="$2"
jar="$(realpath "$3")"
loader="${4:-}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
cd "$work"

get() { curl -fsSL --retry 5 --retry-all-errors "$@"; }

data=world/ssoggypvp
config=config/ssoggypvp
folder=mods
launch=(-jar server.jar)
case "$kind" in
  paper)
    folder=plugins
    config=plugins/SSoggyPvP-Manager
    data="$config"
    get -o server.jar "$(get "https://fill.papermc.io/v3/projects/paper/versions/${version}/builds/latest" \
      | jq -er '.downloads."server:default".url')"
    ;;
  fabric)
    installer="$(get https://meta.fabricmc.net/v2/versions/installer | jq -er '.[0].version')"
    loader="${loader:-$(get https://meta.fabricmc.net/v2/versions/loader | jq -er '.[0].version')}"
    get -o server.jar "https://meta.fabricmc.net/v2/versions/loader/${version}/${loader}/${installer}/server/jar"
    ;;
  neoforge)
    get -o installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/${loader}/neoforge-${loader}-installer.jar"
    java -jar installer.jar --installServer > installer.log
    launch=("@libraries/net/neoforged/neoforge/${loader}/unix_args.txt")
    ;;
  forge)
    get -o installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/${version}-${loader}/forge-${version}-${loader}-installer.jar"
    java -jar installer.jar --installServer > installer.log
    launch=("@libraries/net/minecraftforge/forge/${version}-${loader}/unix_args.txt")
    ;;
  *)
    echo "Unknown server: $kind" >&2
    exit 2
    ;;
esac

mkdir -p "$folder"
cp "$jar" "$folder/"
echo "eula=true" > eula.txt
printf 'level-type=minecraft\\:flat\ngenerate-structures=false\nonline-mode=false\nserver-port=25599\n' > server.properties

mkfifo console
java -Xmx1500M "${launch[@]}" --nogui < console > server.log 2>&1 &
server=$!
exec 3> console

wait_for() {
  for _ in $(seq "$2"); do
    grep -q "$1" server.log && return 0
    kill -0 "$server" 2>/dev/null || break
    sleep 1
  done
  echo "::error::$kind ${version}: never saw '$1'"
  tail -n 60 server.log
  exit 1
}

wait_for 'Done (' 300
echo "pvpadmin zone list" >&3
wait_for 'There are no zones yet' 20
echo "pvpadmin reload" >&3
wait_for 'Reloaded config.yml' 20
echo "stop" >&3
exec 3>&-
wait "$server"

test -f "$config/config.yml"
test -f "$data/playerdata.yml"
if grep -E 'at .*org\.SSoggy|(WARN|ERROR).*(SSoggyPvP|ssoggypvp)|Could not load.*SSoggyPvP' server.log; then
  echo "::error::$kind ${version}: the server logged a problem"
  exit 1
fi
echo "$kind ${version}: OK"
