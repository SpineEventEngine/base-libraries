# Team memory index

One line per memory. Scan at the start of every session.
See [README.md](README.md) for the format and routing rules.

## Feedback (validated patterns & corrections)

- [copilot-review-request](feedback/copilot-review-request.md) — GraphQL `requestReviews` with `botIds: ["BOT_kgDOCnlnWA"]`; REST endpoint silently no-ops on re-requests.
- [test-class-name-filter](feedback/test-class-name-filter.md) — Gradle `test` runs only `*Test`/`*Spec` classes; others are skipped silently.
- [no-decision-attribution-in-code](feedback/no-decision-attribution-in-code.md) — Never say who decided something in code or doc comments; that goes in ADRs, issues, PR descriptions.

## Project (durable context & rationale)

- [ts-codegen-via-buf](project/ts-codegen-via-buf.md) — TS codegen will likely use Buf (protobuf-es); keep proto option docs implementation-neutral.

## Reference (external systems)

- [cache-warm-window](reference/cache-warm-window.md) — How prompt cache entries are shared between sibling-repo sessions and how to maximise overlap.
- [anthropic-api-caching](reference/anthropic-api-caching.md) — Pattern and pricing for adding prompt caching to any direct Anthropic API call.
