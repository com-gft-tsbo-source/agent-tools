---
name: domain-modeling
description: Build and sharpen a project's domain model in an agent-tools Workspace. Use when discussing codebase terminology, writing or editing a CONTEXT.md, or recording or editing an ADR through at-doc.
---

# Domain Modeling

Actively build and sharpen the project's domain model as you design. This is the *active* discipline: challenging terms, inventing edge-case scenarios, and writing the glossary and decisions down the moment they crystallise. (Merely *reading* `CONTEXT.md` for vocabulary is not this skill: that's a one-line habit any skill can do. This skill is for when you're changing the model, not just consuming it.)

## Workspace

This skill works in an agent-tools Workspace (a directory with `.agent-tools/`). ADRs are Documents of the Workspace's doc store, written only through `at-doc`, called from the `PATH` or the Workspace's `dist/bin`. Keep the `AGENT_TOOLS_COMMON_AUTHOR` the session has set; if none is set, set `AGENT_TOOLS_COMMON_AUTHOR=agent:modeler` for every `at-doc` call. If there is no Workspace or no `at-doc`, say so and stop; write no glossary and no ADR by hand instead.

## File structure

Most Workspaces have a single context:

```
/
├── .agent-tools/
├── CONTEXT.md
├── docs/
│   └── adr/                          ← written by at-doc only
│       ├── ADR-0001-event-sourced-orders.md
│       └── ADR-0002-postgres-for-write-model.md
└── src/
```

If a `CONTEXT-MAP.md` exists at the root, the Workspace has multiple contexts. The map points to where each one's glossary lives; the ADRs of every context stay in the one store, and a context-specific ADR names its context in its title or its Context paragraph:

```
/
├── CONTEXT-MAP.md
├── docs/
│   └── adr/                          ← all decisions, system-wide and per context
├── src/
│   ├── ordering/
│   │   └── CONTEXT.md
│   └── billing/
│       └── CONTEXT.md
```

Create glossary files lazily: only when you have something to write. If no `CONTEXT.md` exists, create one when the first term is resolved. `at-doc` creates `docs/adr/` itself.

## During the session

### Challenge against the glossary

When the user uses a term that conflicts with the existing language in `CONTEXT.md`, call it out immediately. "Your glossary defines 'cancellation' as X, but you seem to mean Y. Which is it?"

### Sharpen fuzzy language

When the user uses vague or overloaded terms, propose a precise canonical term. "You're saying 'account': do you mean the Customer or the User? Those are different things."

### Discuss concrete scenarios

When domain relationships are being discussed, stress-test them with specific scenarios. Invent scenarios that probe edge cases and force the user to be precise about the boundaries between concepts.

### Cross-reference with code

When the user states how something works, check whether the code agrees. If you find a contradiction, surface it: "Your code cancels entire Orders, but you just said partial cancellation is possible. Which is right?"

### Cross-reference with ADRs

When the discussion contradicts an approved ADR (`at-doc find`, `at-doc show <Handle>`), surface it the same way. An approved ADR is never edited: if the user changes the decision, ask them to run `supersede <Handle> --revision <n>`, a human command, then fill in the new draft it creates as below.

### Update CONTEXT.md inline

When a term is resolved, update `CONTEXT.md` right there. Don't batch these up: capture them as they happen. Use the format in [GLOSSARY-FORMAT.md](./GLOSSARY-FORMAT.md).

`CONTEXT.md` should be totally devoid of implementation details. Do not treat `CONTEXT.md` as a spec, a scratch pad, or a repository for implementation decisions. It is a glossary and nothing else.

### Offer ADRs sparingly

Only offer to create an ADR when all three are true:

1. **Hard to reverse**: the cost of changing your mind later is meaningful
2. **Surprising without context**: a future reader will wonder "why did they do it this way?"
3. **The result of a real trade-off**: there were genuine alternatives and you picked one for specific reasons

If any of the three is missing, skip the ADR. Write it through `at-doc` as [ADR-FORMAT.md](./ADR-FORMAT.md) describes.
