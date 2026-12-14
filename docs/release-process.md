---
layout: default
title: CI and Release Process
description: CI matrix, reproducible builds and release artifact checksum process
---

## Continuous Integration

`.github/workflows/ci.yml` runs `mvn -B verify` on every push to `main` and every pull request (any target branch), on:

- Java 17 (Temurin)
- Java 21 (Temurin)

Both jobs must pass before merging. `mvn verify` compiles, runs all JUnit 5/Mockito/MockBukkit tests and packages the shaded plugin JAR.

## Release Workflow

`.github/workflows/build-plugin-release.yml` runs on version tags (`v*`) and manual `workflow_dispatch`.

1. Build and verify with Java 17: `mvn -B verify`
2. `.github/scripts/prepare-release.sh` validates that the pom version is not a SNAPSHOT and matches `v<version>`
3. The script writes `target/<jar>.sha256` next to the plugin JAR
4. Both the JAR and `.sha256` file are uploaded as workflow artifacts and attached to the GitHub release

The project version is `2.3.0` (tag `v2.3.0`). Release workflow publishing itself is intentionally limited to GitHub Releases; Modrinth/Hangar copy is kept as non-published drafts in `release-drafts/`.

## Reproducible Builds

`pom.xml` sets a fixed `project.build.outputTimestamp` and UTF-8 encodings. Building twice from the same commit/JDK produces the same JAR checksum.

Local dry-run (what was run during development; no GitHub tag/release was published):

```bash
mvn -B clean verify
GITHUB_EVENT_NAME=workflow_dispatch RELEASE_TAG=v2.3.0 bash .github/scripts/prepare-release.sh
(cd target && sha256sum -c SSoggyPvP-Manager-2.3.0.jar.sha256)
# rebuild and compare sha256sum of target/SSoggyPvP-Manager-2.3.0.jar
# tag mismatch is rejected:
GITHUB_EVENT_NAME=push GITHUB_REF_NAME=v9.9.9 bash .github/scripts/prepare-release.sh
```

The workflow YAML is validated with `actionlint .github/workflows/*.yml`. Actual GitHub Actions execution requires pushing a tag/manual dispatch by a maintainer.
