---
id: TICKET-01M8EGSPYGB912K4JQV3V1366W
handle: TICKET-0068
type: ticket
title: The framework's Transformation Brief
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY12T1RV7Y4Z3GGV95S
    rel: depends-on
    handle: TICKET-0010
  - id: TICKET-01M8EGSPY12T1RV7Y4Z3GGV95S
    rel: amends
    handle: TICKET-0010
kind: grilling
gist: a working input for P3's generic prompts, drafted by an Agent from VISION and
  approved by the human with `at-doc approve` after the Task's review; product-level
  goals incl. the plugin marketplace, eight hard constraints, target stack without
  the Whitelist's libraries, no `language`, no `vars`; body Purpose, Target architecture,
  Principles, Out of scope; ADRs as named `depends-on` refs, no Evidence Anchors.
resolved: 2026-11-27T12:48:31.617150900Z
---
# The framework's Transformation Brief

## Question

Detailing T-0008: [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md) item 2 asks for a Transformation Brief for the framework, derived from VISION.md (kind `creation`, target architecture given). Open: what the Brief is for and how deep it goes, who writes it although VISION says the human does, what goes into `goals`, `constraints`, `target-stack`, `language` and `vars`, what its body holds while `brief` has no skeleton, how it cites VISION and the ADRs, which inputs and checks the Task gets in place of tests, and how the Brief becomes approved, since neither `finish` nor the Task's review approves an output Document.

## Resolution

Decided by the human while detailing P2 Task T-0008. Refines [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md) (item 2). No new term, no ADR.

1. **A working input**: the Brief is written for the generic prompts that build the framework from P3 on. They read everything project-specific from it ([Prompt inventory](TICKET-0009-prompt-inventory.md)), so an Agent that has never read VISION.md must be able to work from it alone.
2. **Who writes it**: an Agent (`role: author`) drafts it from VISION.md; the human reviews the Task and approves the Brief. That review is what makes it "human-authored" in VISION's sense.
3. **Frontmatter**: `kind: creation`, `target-architecture: given`, no `language` (English), no `vars`.
   - `goals`, at product level; the phases are the Groups of the Transformation Plan (T-0009), not goals:
     1. A small, self-built agentic framework for source-code Transformations of three kinds: `migration`, `creation`, `documentation`.
     2. A human in the loop at every decisive step: the Brief, the target architecture, the Plan, Blockers, Reviews.
     3. Deterministic Tools do everything that can be decided without AI; Agents work through generic Prompt Templates, one per role × step.
     4. Self-hosting: the framework is built with its own Tools and, from P3 on, with its own generic prompts.
     5. Shipped as the `agent-tools` Claude Code marketplace with two plugins: `agent-tools-core` (the Tools meant for outside use, `at-roadmap` among them, and the adapted skills, usable on their own) and `agent-tools-framework` (Prompt Templates, Types, Agents, commands), per [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) item 2.
     6. Analysis at scale for large legacy codebases: a fact base and evidence-backed models (P7).
     7. End-to-end proof on the Test Project: a Migration, and a Documentation Transformation whose Documents feed a separate Creation.
   - `constraints`, only the hard rules every Task must respect:
     1. Java OpenJDK 21, JDK first; external libraries only via `WHITELIST.md`, guarded by the Maven enforcer.
     2. Maven and JUnit 5.
     3. Clean Architecture in every Tool (`domain` / `usecase` / `port` / `adapter.*`).
     4. Each Tool has an OpenAPI contract, and its CLI is derived from it at runtime (ADR-0002).
     5. GNU motto: each Tool does one thing, well and comprehensively; a Tool may expose several Executables (ADR-0005); Tools call each other in-process through their contract (ADR-0006).
     6. One template language: Go `text/template`, implemented in-house (ADR-0004).
     7. The product never uses git for its own operation.
     8. Test Project isolation: framework code, prompts and docs stay codebase-agnostic.
   - `target-stack`: `Java OpenJDK 21`, `Maven`, `JUnit 5`. The Whitelist's libraries stay in `WHITELIST.md`, its single source of truth, so adding a library does not supersede the Brief.
   - The rules for developing this repository (adapted skills edited only in `plugins/core/skills/`, the git workflow) stay in `CLAUDE.md`; they are not properties of the product.
4. **Body**, in four sections set by the Task, since `brief` has no skeleton yet:
   - `## Purpose`: what the framework is and who uses it, in one or two paragraphs.
   - `## Target architecture`: the Tools and their jobs, the layers inside each Tool, the plugin layout, the Workspace layout; it links `architecture/README.md` instead of copying its tree.
   - `## Principles`: VISION's softer design principles as context, not as constraints, citing an ADR where one exists (ADR-0001 two identities, ADR-0003 stop the line).
   - `## Out of scope`: third-party applications, git in the product, anything specific to a Test Project.
   A `dist/types/brief.body.md` skeleton is left to P3, when Briefs for other Workspaces are written; these sections are its draft.
5. **Citing sources**: ADR-0001 to ADR-0006 are `depends-on` refs named `adr1` to `adr6` and cited reference-style (`[ADR-0002][adr2]`), so `lint` checks them. VISION.md, README.md and WHITELIST.md are plain inline links. No Evidence Anchors: VISION.md changes with every map reopen, so anchors would go stale all the time; drift from VISION is caught by a human and handled by a supersede. The Brief `derives-from` T-0008, as its output requires.
6. **vars**: the Brief sets none, since no template or Task reads `vars` today. Open for P3 (templates per kind): the kind check of `at-template` reads the merged `vars.kind`, which comes from the Workspace config, not from the Brief's `kind` field.
7. **Inputs**: `vision` (`architecture/VISION.md`), `readme` (`architecture/README.md`), `whitelist` (`WHITELIST.md`), `phase` (the P2 phase file), the tickets 009, 010, 062 and this one, `schema` (`dist/types/brief.schema.json`), and ADR-0001 to ADR-0006 by Handle.
8. **Checks in place of tests**: the Task changes no code. `mvn verify` only builds `dist/`; the Agent creates the Brief with `at-doc create --type brief`, writes the body, records it with `at-doc revise`, runs `at-doc lint` on it until it has no errors, checks `at-doc show --format md`, then `at-doc submit` and `at-task finish`.
9. **Approval**: `finish` only checks that a `brief` with the `derives-from` ref exists, and the Task's review never approves output Documents. So the human reviews the Task (`at-task review submit` with a Review Report) and then approves the Brief with `at-doc approve`, which meets P2's "done when" 8. Until then `at-template` does not see the Brief.
10. **T-0009**: the Brief becomes an input of the Transformation Plan Task when T-0009 is detailed, not here.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/068-the-framework-s-transformation-brief.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
