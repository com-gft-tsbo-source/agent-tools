---
id: T-01M75EDDC986HWTK6YR9P9DBHG
handle: T-0008
type: task
title: Write the framework's Transformation Brief
status: done
revision: 11
created: 2026-11-11T13:57:59.837409200Z
updated: 2026-11-19T17:57:14.277641000Z
author: agent:meta
refs:
  - id: T-01M75EDBCCSNPX4FMGYVZZPX23
    rel: depends-on
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
  - id: T-01M7MWR0BWYXGEFSW6KXAKXCJA
    rel: depends-on
  - id: T-01M7MWR1AEJ2NP9PHBE6BM18TS
    rel: depends-on
  - id: T-01M7MWR2BA5AAF4ZFV9R4MQZ5K
    rel: depends-on
  - id: T-01M7MWR38D51HJ8HJSTTEJ3Q77
    rel: depends-on
  - id: T-01M7MWR48G04BABJF8XPP8TQKY
    rel: depends-on
  - id: T-01M7SK4NQKRMNQ088M4F9TGZW7
    rel: depends-on
group: p2
role: author
review: human
rework: 0
attempts: 0
blockers: []
template: work-on-task
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/068-the-framework-s-transformation-brief.md
  - name: self-hosting
    glob: architecture/roadmap/tickets/010-self-hosting-workspace.md
  - name: prompt-inventory
    glob: architecture/roadmap/tickets/009-prompt-inventory.md
  - name: plugins
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: vision
    glob: architecture/VISION.md
  - name: readme
    glob: architecture/README.md
  - name: whitelist
    glob: WHITELIST.md
  - name: schema
    glob: dist/types/brief.schema.json
  - name: adr1
    id: ADR-0001
  - name: adr2
    id: ADR-0002
  - name: adr3
    id: ADR-0003
  - name: adr4
    id: ADR-0004
  - name: adr5
    id: ADR-0005
  - name: adr6
    id: ADR-0006
outputs:
  - type: brief
---
Write the framework's Transformation Brief: a `brief` Document of kind `creation` with a given target architecture, derived from the `vision` input. The decisions are in the `decision` input ([The framework's Transformation Brief](architecture/roadmap/tickets/068-the-framework-s-transformation-brief.md)), which refines item 2 of the `self-hosting` input. The Brief is a working input: from P3 on, the generic prompts read everything project-specific from it, so an Agent that has never read VISION.md must be able to work from it alone. This Task changes no code and no file outside `docs/brief/`.

## Scope

1. **Create** the Brief with `at-doc create --type brief --title "agent-tools framework" --body @<file>`, the JSON request holding `fields` and `refs`. Read the `schema` input first; `kind` and `target-architecture` are required.
2. **Frontmatter**, exactly as `decision` item 3 lists it:
   - `kind: creation`, `target-architecture: given`.
   - `goals`: the seven product-level goals of item 3, worded as there. No phase deliverables: the phases are the Groups of the Transformation Plan (T-0009).
   - `constraints`: the eight hard rules of item 3. Check each against the `vision`, `whitelist` and ADR inputs; ask with `blocker add` if one contradicts them.
   - `target-stack`: `Java OpenJDK 21`, `Maven`, `JUnit 5`. Not the Whitelist's libraries.
   - No `language`, no `vars`.
3. **Refs**: `derives-from` T-0008 (the output requires it), and `depends-on` ADR-0001 to ADR-0006, named `adr1` to `adr6`.
4. **Body**, in exactly these four sections, written for an Agent that reads only the Brief:
   - `## Purpose`: what the framework is and who uses it, in one or two paragraphs.
   - `## Target architecture`: the Tools and their jobs (from `vision` and `readme`), the layers inside each Tool, the two plugins of the `agent-tools` marketplace (`plugins` input, item 2), the Workspace layout. Link `architecture/README.md` inline instead of copying its tree.
   - `## Principles`: VISION's other design principles as context (readable output, whole lists, named after the task, Frontends, facts are not Documents, Agent Commands, outputs as a contract, state changes only through transitions, generic prompts, plain files, strict but extensible Documents, cheap to interrupt, large inputs in small Tasks, approved means frozen), each in a sentence or two. Cite ADRs reference-style by the ref names, e.g. `[ADR-0001][adr1]` for two identities and `[ADR-0003][adr3]` for stop the line.
   - `## Out of scope`: third-party applications, git in the product, anything specific to a Test Project.
   Cite ADRs only through the named refs; link VISION.md, README.md and WHITELIST.md as plain inline links. Add no Evidence Anchors. Do not add a `brief.body.md` skeleton.
5. **Record** the body edit with `at-doc revise <BRIEF> --revision <n>`.

## Checks

There are no tests, since no code changes. Run `mvn verify` once, only to build `dist/`. Then:

- `at-doc lint <BRIEF>` reports no errors; fix and `revise` until it does.
- `at-doc show <BRIEF> --format md` reads well: the lists, the four sections, the resolved refs.
- `at-doc submit <BRIEF> --revision <n>` moves it to review; then `at-task finish`.

Do not approve the Brief. After the finish the human reviews the Task with a Review Report and then approves the Brief with `at-doc approve`, which meets P2's "done when" 8. Name both steps in the finish summary.

## History

- 2026-11-11T13:57:59.814648Z agent:meta — created
- 2026-11-12T09:19:57.950385500Z agent:meta — updated depends-on
- 2026-11-12T09:20:23.418289900Z agent:meta — updated depends-on
- 2026-11-12T11:27:12.229130500Z agent:meta — updated template
- 2026-11-12T11:28:15.346943600Z agent:meta — updated inputs, outputs
- 2026-11-17T13:57:14.381948700Z agent:meta — updated depends-on
- 2026-11-19T09:45:25.964870600Z agent:meta — updated depends-on
- 2026-11-19T17:45:32.254307100Z agent:meta — updated outputs, inputs, description
- 2026-11-19T17:50:27.831745900Z agent:author [open → in-progress] — started
- 2026-11-19T17:51:39.826872100Z agent:author — BRIEF-0001 created (kind creation, target architecture given, goals/constraints/target-stack per ticket 068, refs derives-from T-0008 and depends-on ADR-0001..0006 as adr1..adr6), body with Purpose, Target architecture, Principles, Out of scope; revised, lint clean, submitted to review.
- 2026-11-19T17:51:42.402168500Z agent:author [in-progress → in-review] — finished: BRIEF-0001 (agent-tools framework) is written, lint-clean and in review; next the human reviews T-0008 with a Review Report and then approves the Brief with at-doc approve BRIEF-0001 --revision 3 (P2 done-when 8); beyond the output, check that the Principles section covers VISION and that Target architecture lists at-roadmap with the P2b roadmap Tool.; waiting for review
- 2026-11-19T17:57:14.277641000Z human:tsbo [in-review → done] — approved in REVIEW-0028
