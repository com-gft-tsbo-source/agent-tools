---
id: 10
title: Self-hosting Workspace
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [6, 7]
---

## Question

The framework is developed with its own Tools. Where does the Workspace live that holds the framework's own Tasks, specs and ADRs (the repo itself with a Workspace marker, a subfolder such as `architecture/`, or a separate directory)? How do hand-written documents (`architecture/adr/`, specs, roadmap) move into the task and spec/ADR Tools once they exist? And which document formats must we use *now* so that this move is a mechanical import rather than a rewrite?

## Resolution

> Amended by [The framework's Transformation Brief](068-the-framework-s-transformation-brief.md): the framework's Brief (item 2) is a working input for P3's generic prompts, drafted by an Agent and approved by the human; its goals, constraints, body and refs are fixed there.

> Amended by [The framework's Transformation Plan](069-the-framework-s-transformation-plan.md): the framework's Plan (item 2) is a rolling-wave outline with the Groups `p2`, `p2b`, `p3` … `p7`, one per phase file from P2 on, each linking its phase file, which stays the authority for deliverables and "done when"; drafted by an Agent and approved by the human.

**Reframing from the human**: the framework does **Transformations**, of three kinds — `migration` (something → something), `creation` (nothing → something; building this framework is one), `documentation` (something → documentation). Renamed throughout: Migration Plan → **Transformation Plan** (type key `transformation-plan`, template `meta/transformation-plan`), Migration Brief → **Transformation Brief** (type key `brief`, new field `kind`). Glossary: Transformation, Migration, Creation, Documentation Transformation.

1. **Location**: the framework repository root **is** its Workspace (kind `creation`): `.agent-tools/` at the root, Documents in `docs/<type>/`, Tasks in `tasks/`, Run records in `runs/`; Target Source = `tools/`, `prompts/`. `architecture/` stays the human-curated narrative (VISION, README, Build Roadmap) and holds no Documents.
2. **Plan for self-hosting**: the framework Workspace gets a **real Transformation Plan** whose Groups are the phases P2–P6, derived from the phase files; the Build Roadmap remains the human narrative of this repo. A **Transformation Brief** for the framework is derived from VISION.md (Java 21, Whitelist, GNU motto, Clean Architecture). Templates name their inputs **by role** (`inputs.plan`, `inputs.analyses`, `inputs.decisions`), not by Document Type; role inputs may be optional per kind.
3. **Templates per kind**: template frontmatter gets `kinds: [...]`; `at-task create` rejects a template whose `kinds` excludes the Brief's kind.
   - `migration`: all templates.
   - `creation`: no analysts; `author/target-adr` works from the Brief, `component-spec` from plan + ADRs.
   - `documentation`: analysts, `author/*`, `reviewer/review-document`; no coders, no `review-code`. The result is a set of approved Documents.
4. **Format of hand-written Documents now**: mandatory frontmatter **without `id` and `revision`** — `handle`, `type`, `title`, `status`, `created`, `author`, `refs` (by Handle). Import assigns Document ID and revision 1. ADR 0001 updated accordingly.
5. **Import and timing**: generic `at-doc import <file|dir>` (P2) validates against the type schema, assigns the Document ID, keeps the Handle if free. End of P1: remaining phase deliverables become Tasks in `at-task`; P2 is the first phase tracked there. During P2: `architecture/adr/*` and hand-written specs are imported into `docs/`; afterwards ADRs and specs are created only through the Tools.
6. **This map**: closed as read-only planning history once the destination is reached; not imported. ADRs are written for **deriving the CLI from OpenAPI at runtime** and **stop the line**.
7. **git in the framework Workspace**: committed `docs/`, `tasks/`, `.agent-tools/config.yaml`; gitignored `.agent-tools/index/`, `.agent-tools/logs/`, `runs/` (each Task's History references its Runs).
8. **Test Projects**: `minijinja-cli` as a Migration (Rust → Python 3.13) and, in a second Workspace, as a Documentation Transformation whose approved Documents then feed a **separate Creation** Workspace — proving that the documentation alone suffices to rebuild the product. The framework itself exercises `creation` through dogfooding.
