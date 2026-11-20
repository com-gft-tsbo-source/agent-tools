---
id: 069
title: The framework's Transformation Plan
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [10, 47, 68]
---

## Question

Detailing T-0009: [Self-hosting Workspace](010-self-hosting-workspace.md) item 2 asks for a real Transformation Plan for the framework whose Groups are the phases P2–P6, derived from the phase files, while the Roadmap stays the human narrative. Since then [The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) made the Plan's Groups a rolling-wave outline (item 13), said the phases become Groups "when the Build Roadmap migrates" (item 5) and left that migration open (item 17); P2b and P7 were added as phases. Open: what the Plan is for, which phases become Groups, whether at-task Groups are created with it, how it relates to the phase files and how deep it goes, frontmatter or body, its refs and sections, whether it records progress, when it is superseded, whether to wait for [Re-scoping P3 and P5 to the Roadmap](061-re-scoping-p3-and-p5-to-the-roadmap.md), and which inputs and checks the Task gets.

## Resolution

Decided by the human while detailing P2 Task T-0009. Refines [Self-hosting Workspace](010-self-hosting-workspace.md) (item 2) and amends [The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) (item 5). No new term, no ADR.

1. **A working input**: the Plan is the rolling-wave outline of 047 item 13. P5's `meta/plan-tasks` and the "Detail Group N" step read it for a Group's goal, its place in the order and where its details are. It is not a second copy of the phase files. Like the Brief ([The framework's Transformation Brief](068-the-framework-s-transformation-brief.md)), an Agent (`role: author`) drafts it, the human reviews the Task and approves the Plan with `at-doc approve`.
2. **Groups**: `p2`, `p2b`, `p3`, `p4`, `p5`, `p6`, `p7`, in this Planned Order, one per phase file from P2 on. P0 and P1 were done before the Task List existed and are no Groups.
3. **No at-task Groups yet**: the Plan names each Group by its key; the Group itself is created in `tasks/` when its phase is detailed, as 047 item 13 says. `p2` (G-0001) already exists.
4. **Outline plus link**: per Group the Plan holds key, title, goal, a one-paragraph scope outline, the Groups it depends on, and a plain link to the phase file. Deliverables and "done when" stay in the phase files, which remain the authority until the Roadmap migration (047 item 17, still open). This amends 047 item 5: the phases are the Plan's Groups now, not only after the migration.
5. **Body only**: the Groups live in the body, not in a frontmatter field; `transformation-plan.schema.json` stays unchanged and the Task changes no code. A `dist/types/transformation-plan.body.md` skeleton is left to P5, when `meta/transformation-plan` writes Plans for other Workspaces; this Plan's sections are its draft.
6. **Refs**: `derives-from` T-0009 (the output requires it) and `depends-on` BRIEF-0001, named `brief` and cited reference-style (`[BRIEF-0001][brief]`), so `lint` checks it. The ADRs come in through the Brief and are not referenced again. The phase files are plain inline links. No Evidence Anchors: the phase files change with every detailing.
7. **Body sections**:
   - `## Purpose`: what this Transformation builds, in one paragraph, citing the Brief.
   - `## Before this Plan`: one line that P0 and P1 were done before the Task List existed.
   - `## Groups`: one `### <key>: <title>` per Group in Planned Order, each with Goal (one sentence), Scope (one paragraph), Depends on (earlier Groups by key) and Details (link to the phase file).
   - `## Rolling wave`: a Group is detailed just before it starts: its open decisions are settled, its at-task Group is created and its Tasks are derived; the phase files stay the authority for deliverables and "done when".
8. **No progress**: the Plan records no state such as "in progress" or "next"; the Task List shows it.
9. **Superseding**: only a change to the Group list supersedes the Plan: a Group added, removed or reordered, a goal changed, a key renamed. Changes to a phase file's scope wording or deliverables do not.
10. **Now, not after 061**: the Plan is written now, so that P2's "done when" 8 can be met; when 061 or a phase detailing changes the Group list, the Plan is superseded.
11. **Title**: "agent-tools framework", like the Brief.
12. **Inputs and checks**: inputs are this ticket, 010, 047, [Prompt inventory](009-prompt-inventory.md), the phase files by glob, BRIEF-0001 by Handle and the type schema. No tests, since no code changes: `mvn verify` once to build `dist/`, then `at-doc lint` without errors, `at-doc show --format md` reads well, `at-doc submit`. The Agent does not approve; the finish summary names the human's Review Report and `at-doc approve`, which meets P2's "done when" 8.
