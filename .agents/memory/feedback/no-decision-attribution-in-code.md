---
name: no-decision-attribution-in-code
description: Code, comments, and doc comments never say who made a decision; that belongs in ADRs, issues, and PR descriptions
metadata:
  type: feedback
  since: 2026-12-02
---

Do not attribute decisions to the people who made them anywhere in the code. That covers source,
comments, `@Suppress` reasons, KDoc/Javadoc, and proto docs. Write "deprecated in favor of
`(internal_type)`", not "deprecated by the repository owner in favor of …". Say what was decided and
why it matters to the code, never who decided it.

**Why:** The repository owner asked for this on PR #976. The phrase "by the repository owner" in a
`@Suppress("DEPRECATION")` reason was redundant. The record of who decided what belongs in
ADR documents, issues, and PR descriptions, where it stays in context and can change without
touching code.

**How to apply:** When writing a `// Reason: …` comment, a deprecation note, or any doc comment,
state the reason and the replacement only. This holds even when a skill or a reviewer asks to "name
the sanctioning instruction". Put the attribution in the PR description or the issue instead.
