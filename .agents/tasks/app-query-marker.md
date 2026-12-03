---
slug: app-query-marker
branch: claude/app-query-marker-6f6b98
owner: claude
status: in-review
started: 2026-12-03
---

## Goal

Base declares the marker interface for Application Queries and the file-name
convention for their declarations, so that the compiler and core-jvm can build
on them.

## Context

The first of four PRs that port Application Queries from Spine TS
(spine-ts PR #21). The compiler makes the generated `Query` message implement
the marker; core-jvm adds the server and client support. The name `AppQuery`
is taken by the `spine.client.AppQuery` envelope in core-jvm, hence
`AppQueryMessage`.

## Plan

- [x] Bump the version to `2.0.0-SNAPSHOT.472`.
- [x] Add `io.spine.base.AppQueryMessage<R : Message>` extending `KnownMessage`.
- [x] Add `MessageFile.QUERIES` for files whose names end with `queries.proto`.
- [x] Add `FileName.isQueries()` next to `isCommands()`, `isEvents()`, and `isRejections()`.
- [x] Cover both in `AppQueryMessageSpec` and `MessageFileSpec`.
- [x] Run `./gradlew build dokkaGenerate` and the `pre-pr` skill.

## Log

- 2026-12-03 — plan accepted; branch moved to `origin/master` (it had no
  commits of its own), version bumped.
- 2026-12-03 — code and tests done; build green; `pre-pr` reviewers approved;
  their KDoc and `@Suppress` suggestions applied.
- 2026-12-03 — `FileName.isQueries()` added for completeness; the compiler is
  expected to use it.
