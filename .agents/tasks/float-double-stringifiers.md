---
slug: float-double-stringifiers
branch: claude/github-issue-974-15a841
owner: claude
status: in-review
started: 2026-12-01
---

## Goal
`StringifierRegistry` serves `Float` and `Double` out of the box, so
`Stringifiers.fromString("0.5", Float::class.javaObjectType)` works and core-jvm
`@Where` filters on `float`/`double` fields no longer need an app-registered stringifier.

## Context
- Issue: https://github.com/SpineEventEngine/base-libraries/issues/974
- Follow the `IntegerStringifier`/`LongStringifier` pattern: a `StringifierWithConverter`
  singleton backed by Guava's `Floats.stringConverter()`/`Doubles.stringConverter()`.
- The registry keys a stringifier by its `Stringifier<T>` type argument, so the new classes
  register under the boxed `Float`/`Double` classes.

## Plan
- [x] Add `FloatStringifier` and `DoubleStringifier` in `base/src/main/java/io/spine/string/`.
- [x] Add `Stringifiers.forFloat()` and `Stringifiers.forDouble()` in `Stringify.kt`.
- [x] Register both in the `StringifierRegistry` constructor.
- [x] Tests: per-stringifier specs, singleton reserialization, `StringifiersSpec` cases.
- [x] Bump the version (`2.0.0-SNAPSHOT.467`); `./gradlew build dokkaGenerate` passes.

## Log
- 2026-12-01 — drafted and executing.
- 2026-12-01 — implemented; build and Dokka green; awaiting review and commit.
