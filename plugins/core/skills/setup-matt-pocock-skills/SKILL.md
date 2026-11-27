---
name: setup-matt-pocock-skills
description: "Configure this repo for the engineering skills: set up its agent-tools Workspace, its issue tracker (the Workspace's roadmap store) and domain doc layout. Run once before first use of the other engineering skills."
disable-model-invocation: true
---

# Setup Matt Pocock's Skills

Scaffold the per-repo configuration that the engineering skills assume:

- **Workspace**: the agent-tools Workspace the skills work in (a directory with `.agent-tools/`)
- **Issue tracker**: where maps and tickets live (always the Workspace's roadmap store, written through `at-roadmap`)
- **Domain docs**: where `CONTEXT.md` and ADRs live, and the consumer rules for reading them

This is a prompt-driven skill, not a deterministic script. Explore, present what you found, confirm with the user, then write.

## Process

### 1. Explore

Look at the current repo to understand its starting state. Read whatever exists; don't assume:

- `.agent-tools/` at the repo root: is this already an agent-tools Workspace?
- `AGENTS.md` and `CLAUDE.md` at the repo root: does either exist? Is there already an `## Agent skills` section in either?
- `CONTEXT.md` and `CONTEXT-MAP.md` at the repo root.
- `docs/adr/` and any `src/*/docs/adr/` directories
- `docs/agents/`: does this skill's prior output already exist?
- Monorepo signals: a `pnpm-workspace.yaml`, a `workspaces` field in `package.json`, or a populated `packages/*` with its own `src/`. These are present only in a genuinely large multi-package repo; their absence means single-context, which is almost every repo.

### 2. Present findings and ask

Summarise what's present and what's missing. Then take the sections in order. One section, one answer, then the next: never ask about two sections in one message.

Lead each section with the recommended answer so the user can accept it in a word. Give a one-line explainer only when the choice genuinely branches; skip the section entirely when exploration already settled it (Section A when `.agent-tools/` exists, Section C when there's no monorepo).

**Section A: Workspace.** If `.agent-tools/` is missing, propose creating it at the repo root: an empty `.agent-tools/` directory is the whole minimal Workspace; its `config.yaml` is optional. Without it the skills stop.

**Section B: Issue tracker.** Nothing to choose: maps and tickets live in the Workspace's roadmap store, written through `at-roadmap` from the `PATH` or the Workspace's `dist/bin`. Record it in `docs/agents/issue-tracker.md`. If `at-roadmap` is on neither, tell the user; the skills that need it will stop until it is.

**Section C: Domain docs.** Default to **single-context** (one `CONTEXT.md` + `docs/adr/` at the repo root). This fits almost every repo; write it without asking.

Offer **multi-context** (a root `CONTEXT-MAP.md` pointing to per-context `CONTEXT.md` files) only when exploration found monorepo signals. Then confirm which layout they want.

### 3. Confirm and edit

Show the user a draft of:

- The `## Agent skills` block to add to whichever of `CLAUDE.md` / `AGENTS.md` is being edited (see step 4 for selection rules)
- The contents of `docs/agents/issue-tracker.md` and `docs/agents/domain.md`

Let them edit before writing. Write nothing before the user has seen and accepted the draft.

### 4. Write

Create `.agent-tools/` if Section A ran.

**Pick the file to edit:**

- If `CLAUDE.md` exists, edit it.
- Else if `AGENTS.md` exists, edit it.
- If neither exists, ask the user which one to create; don't pick for them.

Never create `AGENTS.md` when `CLAUDE.md` already exists (or vice versa); always edit the one that's already there.

If an `## Agent skills` block already exists in the chosen file, update its contents in-place rather than appending a duplicate. Don't overwrite user edits to the surrounding sections.

The block:

```markdown
## Agent skills

### Issue tracker

[one-line summary of where issues are tracked]. See `docs/agents/issue-tracker.md`.

### Domain docs

[one-line summary of layout: "single-context" or "multi-context"]. See `docs/agents/domain.md`.
```

Then write the docs files using the seed templates in this skill folder as a starting point:

- [issue-tracker-agent-tools.md](./issue-tracker-agent-tools.md): the agent-tools roadmap store as issue tracker
- [domain.md](./domain.md): domain doc consumer rules + layout

### 5. Done

Tell the user the setup is complete and which skills of `agent-tools-core` (`/agent-tools-core:<name>`) will now read from these files; name no other skill. Mention they can edit `docs/agents/*.md` directly later; re-running this skill is only necessary if they want to restart from scratch.
