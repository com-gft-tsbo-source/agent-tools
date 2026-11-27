# Domain Docs

How the engineering skills should consume this repo's domain documentation when exploring the codebase.

## Before exploring, read these

- **`CONTEXT.md`** at the repo root.
- **`docs/adr/`**: read ADRs that touch the area you're about to work in. They are Documents of the Workspace's doc store; `at-doc list --type adr` lists them.

If any of these files don't exist, **proceed silently**. Don't flag their absence; don't suggest creating them upfront. The `/agent-tools-core:domain-modeling` skill creates them lazily when terms or decisions actually get resolved; it writes ADRs only through `at-doc`, never by hand.

## File structure

This repo is single-context:

```
/
├── .agent-tools/
├── CONTEXT.md
├── docs/adr/
│   ├── ADR-0001-two-identities-per-document-internal-doc.md
│   ├── ADR-0002-tool-clis-are-derived-at-runtime-from-th.md
│   └── …
└── tools/
```

## Use the glossary's vocabulary

When your output names a domain concept (in an issue title, a refactor proposal, a hypothesis, a test name), use the term as defined in `CONTEXT.md`. Don't drift to synonyms the glossary explicitly avoids.

If the concept you need isn't in the glossary yet, that's a signal: either you're inventing language the project doesn't use (reconsider) or there's a real gap (note it for `/agent-tools-core:domain-modeling`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather than silently overriding:

> _Contradicts ADR-0007 (one Handle namespace), but worth reopening because…_
