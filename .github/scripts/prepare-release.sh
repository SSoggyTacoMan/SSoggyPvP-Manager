#!/usr/bin/env bash
# Selects the built plugin JAR, validates the version/tag, and writes a SHA-256 file.
# Used by .github/workflows/build-plugin-release.yml and runnable locally for dry-runs.
set -euo pipefail

VERSION="$(mvn -q -DforceStdout help:evaluate -Dexpression=project.version)"
if [[ -z "${VERSION}" || "${VERSION}" == *SNAPSHOT* ]]; then
  echo "Refusing release: pom version '${VERSION}' is empty or a SNAPSHOT." >&2
  exit 1
fi

EXPECTED_TAG="v${VERSION}"
EVENT_NAME="${GITHUB_EVENT_NAME:-workflow_dispatch}"

if [[ "${EVENT_NAME}" == "push" ]]; then
  TAG_NAME="${GITHUB_REF_NAME:-}"
else
  TAG_NAME="${RELEASE_TAG:-${EXPECTED_TAG}}"
fi

if [[ -z "${TAG_NAME}" ]]; then
  TAG_NAME="${EXPECTED_TAG}"
fi
if [[ "${TAG_NAME}" != "${EXPECTED_TAG}" ]]; then
  echo "Tag '${TAG_NAME}' does not match pom version '${EXPECTED_TAG}'." >&2
  exit 1
fi

JAR_PATH="$(find target -maxdepth 1 -name '*.jar' \
  ! -name '*-sources.jar' ! -name '*-javadoc.jar' ! -name 'original-*' \
  | sort | head -n 1)"
if [[ -z "${JAR_PATH}" ]]; then
  echo "No plugin jar found in target/." >&2
  exit 1
fi

JAR_NAME="$(basename "${JAR_PATH}")"
SHA_NAME="${JAR_NAME}.sha256"
(
  cd target
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "${JAR_NAME}" > "${SHA_NAME}"
  else
    shasum -a 256 "${JAR_NAME}" > "${SHA_NAME}"
  fi
)
SHA_PATH="target/${SHA_NAME}"
HASH="$(awk '{print $1}' "${SHA_PATH}")"

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    echo "version=${VERSION}"
    echo "tag=${TAG_NAME}"
    echo "jar=${JAR_PATH}"
    echo "jar_name=${JAR_NAME}"
    echo "sha256=${SHA_PATH}"
    echo "sha256_hash=${HASH}"
  } >> "${GITHUB_OUTPUT}"
fi

echo "version=${VERSION}"
echo "tag=${TAG_NAME}"
echo "jar=${JAR_PATH}"
echo "jar_name=${JAR_NAME}"
echo "sha256=${SHA_PATH}"
echo "sha256_hash=${HASH}"
