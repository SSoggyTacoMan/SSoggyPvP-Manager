#!/usr/bin/env bash
# Prints the CHANGELOG.md section of one version. Usage: .github/scripts/release-notes.sh <version>
set -euo pipefail

notes="$(awk -v heading="## [$1]" '
  index($0, heading) == 1 { found = 1; next }
  found && /^## \[/ { exit }
  found { print }
' CHANGELOG.md)"
if [[ -z "${notes//[[:space:]]/}" ]]; then
  echo "CHANGELOG.md has no section for $1" >&2
  exit 1
fi
printf '%s\n' "$notes"
