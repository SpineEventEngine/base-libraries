---
slug: type-name-identity
branch: claude/relaxed-liskov-64ad9c
owner: claude
status: in-review
started: 2026-12-14
---

## Goal
A Protobuf type is identified by its fully qualified name alone, as in Protobuf itself.
`base` packs `Any` with the type URL prefix `p` (`p/my.qualified.Type`), ignores the prefix
everywhere it reads one, and refuses to load a second, different type under a name it already
knows. The `(type_url_prefix)` file option and the `TypeUrl` class are deprecated, with
`TypeName` as the replacement.

## Context
- Origin: core-jvm stores only type names in the event store `type` column, so two bounded
  contexts with same-named event types could not be told apart. The root cause is in `base`:
  `KnownTypes` keeps one type per name and silently drops the other.
- Google's `any.proto`: the prefix "is arbitrary", implementations strip everything up to the
  last `/`, and the URL must contain at least one `/`. protobuf-java, Go `anypb` and
  protobuf-es all resolve a type by the name after the last `/`.
- Silent drop today: `TypeSet.unite()` (`HashMap.putAll`) and `TypeSet.Builder.add*()` keep the
  last of two same-named types.
- `FileDescriptors.load()` keeps the first file per path (`distinctBy`). This stays: descriptor sets
  bundle copies of imported files (core-jvm's carries `spine/options.proto`), so the same path with
  different contents is normal version skew. protobuf-java cannot link two files with one path.
  Known limit: two *different* files at one path (e.g. two package-less `events.proto`) are not
  detected; the second file's types stay unknown, so unpacking them fails with
  `UnknownTypeException` rather than giving a wrong class.
- Identical re-adds are normal and must stay allowed: tool-base `MoreKnownTypes.extendWith()`
  loads a module's descriptor set, which includes its dependencies (Spine options, Google types)
  that are already known.
- Prefix choice: `p`, giving `p/my.Type`. An empty prefix (`/my.Type`) was rejected: protobuf-java's
  `TextFormat` parser cannot read the expanded form `[/my.Type] { … }` back ("Expected identifier.
  Found '/'"), and the text-format spec needs at least one character before the `/`. `-` fails the
  same way in Java, although the spec allows it. A letters-only prefix passes everywhere: the
  spec, Java `TextFormat` (expanded form round trip), `JsonFormat`, `Any.is()`/`unpack()`.
- `TypeUrl.equals()` compares the prefix, so an `Any` packed by protobuf-es
  (`type.googleapis.com/…`) or read from stored data (`type.spine.io/…`) gives a `TypeUrl` that
  differs from `TypeUrl.of(SameType.class)`. `TypeConverter` (line ~164) compares whole URL strings.
- Migration cost is not a constraint before the official release.

## Plan
- [x] **Reject duplicate type names.**
  - `TypeSet.union()` and `TypeSet.Builder.add*()` throw `IllegalStateException` when a name
    is already present with a type declared in a *different `.proto` file*. The message names
    the type, both `.proto` file paths, and both Java classes.
  - The same name from the same file path counts as the same type and is kept (later wins, as
    today), so identical re-adds and rebuilt descriptor sets still work.
  - Specs: two files declaring the same name fail with both paths in the message; a message
    and an enum with one name fail; same path passes; re-adding a whole set passes.
    (`KnownTypes.Holder.extendWith()` is guarded against test callers; the `TypeSet` specs
    cover its logic.)
- [x] **Pack with the `p` prefix.**
  - `TypeUrl.of(...)`/`Type.url()` produce `p/<full.name>` for every type, Google types included;
    `AnyPacker.pack()` writes that URL.
  - Readers ignore the prefix: `TypeUrl.equals()`/`hashCode()` compare the type name only;
    `TypeConverter` compares type names, not URL strings.
  - Stored `type.spine.io/…` and client `type.googleapis.com/…` values keep unpacking.
- [x] **Deprecate `(type_url_prefix)`.**
  - Mark the extension `[deprecated = true]` in `options.proto` and rewrite its doc: the option
    is ignored, and why.
  - Remove the option from `base`'s own `.proto` files (6 in `main`, 40 in `test`).
  - Checked: protoc 4.36.2 compiles a consumer file that still sets the option, with no
    error or warning. Spine Compiler not checked.
- [x] **Deprecate `TypeUrl` in favour of `TypeName`.**
  - Add the missing `TypeName` API: `TypeName.ofEnclosed(AnyOrBuilder)`, and parsing of a type
    URL string with any prefix (or none) into a `TypeName`.
  - Add `TypeName` twins for `KnownTypes` methods that take or return `TypeUrl`
    (`contains`, `classNameOf`, `allFromPackage`, `allUrls` → names).
  - Mark `TypeUrl`, `TypeUrl.Prefix`, `Type.url()`, `TypeName.toUrl()`,
    `MessageClass.typeUrl()`, `KnownMessage.typeUrl()`, and the `TypeUrl` constructor of
    `UnexpectedTypeException` `@Deprecated`, each pointing to its replacement.
  - Move `base`'s own main code (`Field`, `AnyPacker`, `TypeConverter`, `KnownTypes`,
    `MessageType`, `EnumType`, `ServiceType`) off `TypeUrl`.
  - Update `TypeUrlSpec` and other specs that assert `type.spine.io`/`type.googleapis.com`.
- [x] **Docs.** Update KDoc/Javadoc of `AnyPacker`, `TypeName`, `KnownTypes`; explain in
  `AnyPacker` that the prefix carries no meaning and is ignored on read.
- [x] **Version and checks.** Bump `version.gradle.kts`; run `./gradlew build dokkaGenerate`
  (with `JAVA_HOME` set to JDK 17); run the `pre-pr` reviewers.
- [x] **Downstream notes (not in this PR).** Record for follow-up:
  - core-jvm: move off `TypeUrl` (464 references in 153 files); decide what its
    `string type_url` proto fields hold; fix `CatchUp.Request.event_type` (doc says type URLs,
    `CatchUpStarter` sends names); the event store `type` column needs no change.
  - tool-base: `MoreKnownTypesTest` uses `TypeUrl.Prefix.SPINE`.
  - validation, compiler, core-jvm-compiler: a few `TypeUrl` references each.
  - All repos: drop `option (type_url_prefix) = …` from their protos.
  - Behaviour changes others may notice: `KnownTypes.printAllTypes()`/`toString()` list type
    names, not URLs; `MessageClass` serializes a `TypeName` instead of a `TypeUrl` (same
    `serialVersionUID`, fine before the release); `KnownMessage` gains a default `typeName()`.
  - Recorded in the session notes `base-type-name-identity.md` for the core-jvm session.

## Log
- 2026-12-14 — drafted after discussion; awaiting approval.
- 2026-12-14 — prefix changed from empty to `p` (text-format round trip).
- 2026-12-14 — approved, executing.
- 2026-12-14 — blocked: descriptor sets bundle copies of imported files (core-jvm 882 carries `spine/options.proto`), so "same path, different content → throw" would fail on any version skew. Awaiting a decision on the file-level check.
- 2026-12-14 — file-level check dropped; the file path stays as the tie-breaker of the type-name check. Resumed.
- 2026-12-14 — implemented; `:base:test` green (1174 tests); full build and reviewers running.
- 2026-12-14 — reviewers (spine-code-review, review-docs, kotlin-engineer) approved with changes; fixes applied.
- 2026-12-14 — `./gradlew build dokkaGenerate` green (1173 tests); version 2.0.0-SNAPSHOT.475. Not committed.
