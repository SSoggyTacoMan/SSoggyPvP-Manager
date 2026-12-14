#!/usr/bin/env bash
# Regenerates the config reference block in README.md and docs/configuration.md
# directly from src/main/resources/config.yml.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "${ROOT}"

mvn -q test-compile
java -cp target/test-classes org.SSoggy.SSoggyPvP.docs.ConfigDocsGenerator "${ROOT}"
echo "Config docs regenerated from src/main/resources/config.yml."
