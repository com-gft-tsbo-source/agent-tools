# Domain Docs

How the engineering skills should consume this repo's domain documentation when exploring the codebase.

## Before exploring, read these

- **`CONTEXT.md`** at the repo root, or
- **`CONTEXT-MAP.md`** at the repo root if it exists: it points at one `CONTEXT.md` per context. Read each one relevant to the topic.
- **`docs/adr/`**: read ADRs that touch the area you're about to work in. They are Documents of the Workspace's doc store, one store for all contexts; a context-specific ADR names its context in its title or Context paragraph. `at-doc list --type adr` lists them.

If any of these files don't exist, **proceed silently**. Don't flag their absence; don't suggest creating them upfront. The `/agent-tools-core:domain-modeling` skill creates them lazily when terms or decisions actually get resolved; it writes ADRs only through `at-doc`, never by hand.

## File structure

Single-context repo (most repos):

```
/
├── .agent-tools/
├── CONTEXT.md
├── docs/adr/
│   ├── ADR-0001-event-sourced-orders.md
│   └── ADR-0002-postgres-for-write-model.md
└── src/
```

Multi-context repo (presence of `CONTEXT-MAP.md` at the root):

```
/
├── .agent-tools/
├── CONTEXT-MAP.md
├── docs/adr/                          ← all decisions, system-wide and per context
└── src/
    ├── ordering/
    │   └── CONTEXT.md
    └── billing/
        └── CONTEXT.md
```

## Use the glossary's vocabulary

When your output names a domain concept (in an issue title, a refactor proposal, a hypothesis, a test name), use the term as defined in `CONTEXT.md`. Don't drift to synonyms the glossary explicitly avoids.

If the concept you need isn't in the glossary yet, that's a signal: either you're inventing language the project doesn't use (reconsider) or there's a real gap (note it for `/agent-tools-core:domain-modeling`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather than silently overriding:

> _Contradicts ADR-0007 (event-sourced orders), but worth reopening because…_
