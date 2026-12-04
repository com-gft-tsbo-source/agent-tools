---
id: TICKET-01M906GFE3NZGBP5YR2H7QBKSP
handle: TICKET-0138
type: ticket
title: 'Tools first: renumbering the phases after P3'
status: resolved
revision: 3
created: 2026-12-04T09:35:03.125526400Z
updated: 2026-12-04T09:35:30.017931800Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: amends
    handle: TICKET-0061
  - id: TICKET-01M8EGSPY12T1RV7Y4Z3GGV95S
    rel: amends
    handle: TICKET-0010
kind: grilling
gist: 'Tools first: P3 stays closed, the old P3b becomes P4 (Tool fixes and ticket
  Prompts), P5 (Stages and Dialogues) and P6 (prompt-runner, workspace, facts); the
  Tool parts of the old P5 and P7 come forward as P7 and P8; prompts and real Agent
  Runs from P9; the old P4, P5, P7 rest and P6 follow as P10 to P13; old numbers are
  read through the table here; help texts cite no tickets.'
resolved: 2026-12-04T09:35:30.005157400Z
---
# Tools first: renumbering the phases after P3

## Question

P3b, split off by TICKET-0120 and re-scoped by TICKET-0061, holds the prompt-runner, the workspace and facts Tools, about twenty Prompt Templates, Stages and Dialogues, and the deferred review findings: more than P3 and P2b together. Raised by the human while detailing P3b (T-0079): build all CLI Tools with their features first and the prompts after, renumbering the phases after the closed P3. How are the phases cut and numbered, how are the old numbers read, and what becomes of the open tickets P3b was to decide?

## Resolution

Grilled with the human on 2026-12-04 while detailing P3b (T-0079, its History holds the rounds). Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (the P3b it split off), [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) items 3 and 8 (placement) and [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md) (when the framework is first built with its generic prompts). The decisions on the open tickets P3b was to decide are recorded in those tickets themselves.

1. **Tools first**: all CLI Tools are built with their features before the Prompt Templates and real Agent Runs, Tool features of later phases included where they do not depend on experience with real Runs. Tool changes that real Runs show to be needed are allowed later; they become Tasks of the phase that finds them, or tickets.
2. **P3 stays closed** as it is. The phases after it are renumbered:

   | New | Name | Content | From |
   |---|---|---|---|
   | P4 | Tool fixes and ticket Prompts | supersede of the Transformation Plan; the deferred review findings of P2b and P3; TICKET-0094, 0102, 0119, 0133, 0134, 0137; `at-template render --ticket` with the ticket field `template` | old P3b |
   | P5 | Stages and Dialogues | the Quality check and the Dialogues in `at-task` | old P3b |
   | P6 | The new Tools | `prompt-runner` (adapters, Run records, `release`, a Run per Stage, `run --ticket`, `next` over both stores), `workspace`, `facts` as `at-source-inventory`; tested with stub adapters | old P3b |
   | P7 | Orchestration Tools | the loop on `next`, stop conditions and stop event, retry vs Blocker mechanics, the shape of the Stop Summary, Parallel Mode | old P5, Tool part |
   | P8 | Analysis-at-scale Tools | further Extractors and `at-facts`, `at-reflexion`, the Document Types for models and mappings, merging Findings, repeating Loops and sub-component scoping | old P7, Tool part |
   | P9 | Prompts and running Agents | all Task, Roadmap, ticket, dialogue and quality-check templates and partials, the skills of TICKET-0103, body skeletons, analyst Finding Kinds, the first end-to-end check against the Test Project | old P3b |
   | P10 | Coding and review | as the old P4 | old P4 |
   | P11 | Orchestration and planning | `orchestrator/loop-iteration` and the judgement-call Prompts, the Orchestrator running for real | old P5, rest |
   | P12 | Analysis at scale | the analyst and author templates for models and mappings, review at scale, the second Test Project | old P7, rest |
   | P13 | HTTP API and MCP | as the old P6, the last phase | old P6 |

   Only P4 is detailed now; its last Task is "Detail P5" (TICKET-0116 item 1).
3. **Reading old numbers**: resolved tickets keep their text. "P3b" in a ticket written before this one means P4 to P6 and P9 by the table above, "P4" the new P10, "P5" the new P7 and P11, "P6" the new P13, "P7" the new P8 and P12. Each renamed phase file says "Formerly …" in its first lines. The two old paths that resolved tickets link to, `phase-3-analysis-and-authoring.md` and `phase-7-analysis-at-scale.md`, stay as one-line redirects.
4. **Self-hosting**: the framework is built with its own generic prompts from P9 on, no longer from P3b.
5. **The Transformation Plan** PLAN-0001 changes its Group list (`p4` … `p13`), so it is superseded: the first Task of P4.
6. **Citations**: help texts (the contracts) cite no tickets; they describe behaviour, not its history. Javadoc may cite decision tickets, never Detail tickets (P3 review finding 23).
7. **Placement of the rest**: [A Finding Executable](TICKET-0055-a-finding-executable.md) stays open, "not yet", and is decided in P8 with the merging of Findings; [Sources after create](TICKET-0102-sources-after-create.md) stays open and is decided by the human before the P4 Task that builds it, which awaits it; the P2b review's finding 12 (`research/` and `docs/research-note/`) moves to P9; [Contexts in the doc store](TICKET-0105-contexts-in-the-doc-store.md) moves with the old P7 to P12; [Specialised Executables for Agents](TICKET-0056-specialised-executables-for-agents.md) moves with the old P4 to P10.

## History

- 2026-12-04T09:35:03.064410200Z r1 agent:meta ticket create content — created
- 2026-12-04T09:35:29.199797000Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:35:30.005157400Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
