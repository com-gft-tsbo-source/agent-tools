---
id: T-01M841PYFVEQ939C1F1S5ZVH9H
handle: T-0045
type: task
title: Adapt setup with the tracker doc, wayfinder and prototype
status: done
revision: 6
created: 2026-11-23T11:12:28.171323800Z
updated: 2026-11-26T16:31:25.293394500Z
author: agent:meta
refs:
  - id: T-01M841PMFE9RQQ4ZJK85CRF10F
    rel: depends-on
    handle: T-0040
  - id: T-01M841PRV76E198FT81T5VRXS1
    rel: depends-on
    handle: T-0042
  - id: T-01M841PTQCCY3251RWYPS4HM8M
    rel: depends-on
    handle: T-0043
  - id: T-01M841PWFMZPHKVGV1CSDJAKH0
    rel: depends-on
    handle: T-0044
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: tracker
    glob: architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: claiming
    glob: architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md
  - name: research-note
    glob: architecture/roadmap/tickets/101-detailing-the-research-note.md
  - name: domain-modeling-detail
    glob: architecture/roadmap/tickets/104-detailing-the-domain-modeling-adaptation.md
  - name: grilling-detail
    glob: architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: grilling
    glob: plugins/core/skills/grilling/SKILL.md
  - name: research
    glob: plugins/core/skills/research/SKILL.md
  - name: domain-modeling
    glob: plugins/core/skills/domain-modeling/SKILL.md
outputs:
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: plugins/core/skills/setup-matt-pocock-skills/SKILL.md
  - path: plugins/core/skills/setup-matt-pocock-skills/domain.md
  - path: plugins/core/skills/setup-matt-pocock-skills/ADAPTATIONS.md
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: plugins/core/skills/prototype/SKILL.md
  - path: plugins/core/skills/prototype/ADAPTATIONS.md
  - path: patches/setup-matt-pocock-skills.patch
  - path: patches/wayfinder.patch
  - path: patches/prototype.patch
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Make the wayfinder skill run on `at-roadmap`: adapt `setup-matt-pocock-skills` with the tracker doc, `wayfinder`, and step 6 of `prototype` in `plugins/core/skills/`, exactly as [Detailing the setup, wayfinder and prototype adaptation](architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md) (input `detail`) decides, on top of [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`), [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) (input `skills`), [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 4, 5 and 7 (input `decision`) and [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) (input `contract`). The commands and their flags are those of [Detailing the roadmap claiming commands](architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md) (input `claiming`) and `dist/bin/at-roadmap <command> --help`. Codebase-agnostic.

- **`setup-matt-pocock-skills`** (107 items 8–10): write `issue-tracker-agent-tools.md` with a short header and "Wayfinding operations" only, mapping each operation onto `at-roadmap` as item 10 lists (Map, Child ticket, Blocking, Frontier with the stops 14/10/11, Claim and `release`, Resolve with `ticket resolve`, Decisions so far generated, Out of scope with `rule-out`, `ticket withdraw`, `log`, `graph`, refer by name, exit 4 means read again, `--body @file.json`, `at-roadmap` from the `PATH` or the Workspace's `dist/bin`). In `SKILL.md` drop Section A (the tracker is always agent-tools), Section B (triage), every git command and the `.scratch/` and `triage` detection; `CONTEXT.md` and `CONTEXT-MAP.md` are the glossary (no rename to `GLOSSARY.md`); create an empty `.agent-tools/` where it is missing; keep the `## Agent skills` block with Issue tracker and Domain docs; setup writes `docs/agents/issue-tracker.md` from the tracker doc. Adapt the seed `domain.md` to `CONTEXT.md`/`CONTEXT-MAP.md` and to ADRs as `at-doc` Documents written through `agent-tools-core:domain-modeling` (input `domain-modeling`, [Detailing the domain-modeling adaptation](architecture/roadmap/tickets/104-detailing-the-domain-modeling-adaptation.md)). Delete `issue-tracker-github.md`, `issue-tracker-gitlab.md`, `issue-tracker-local.md` and `triage-labels.md`. Keep `disable-model-invocation: true`.
- **`wayfinder`** (107 items 1–6, 9, 11, 12): reword minimally: only the claim by assignee, labels as the type, blocking in the tracker's UI (the human's view is `graph`), the local-markdown fallback (replaced by: without a tracker doc or Workspace, tell the user to run `/agent-tools-core:setup-matt-pocock-skills` and stop), the git branches of research, the skill calls (fully qualified, `agent-tools-core:<name>`) and the grilling handover. Claim with `claim --revision` or `next --claim`, no Run; `release --outcome aborted` when a session ends unresolved. Chart steps 1 and 2 grill without a Handle; step 3 creates the Map and logs one entry with the Destination decisions and parked points; no fog, no Map. For a HITL ticket and for the Map in Work mode, invoke `agent-tools-core:grilling` with the subject's Handle, the purpose and the frame, as its "Starting a session" says (input `grilling`, [Detailing the grilling adaptation](architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md)); propose a place for each parked point (open ticket, fog, Out of scope line, open ticket for a contradiction) and let the human confirm. Research subagents claim their ticket, write the Research Note through `agent-tools-core:research` (input `research`, [Detailing the Research Note](architecture/roadmap/tickets/101-detailing-the-research-note.md)), resolve with `ticket resolve`, the Note linked in the Resolution's text, no ref on the ticket, no branch; the closing message lists the Notes awaiting approval. Wayfinder logs prototype and errand steps; author: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:wayfinder`.
- **`prototype`** (107 item 7): step 6 only: no commit, no branch; the prototype stays in the Workspace (rule 1) or in a scratch directory outside it, as the human chooses; verdict and question into the ticket's Resolution with a link relative to the Workspace root, or into the final message without a ticket; "fold into the real code" dropped; deleting it is the human's. The rest stays for P3.
- **`architecture/README.md`** (107 item 13, P2 review finding 18): the `plugins/core/` and `plugins/framework/` lines as worded there.

`openai.yaml` stays unchanged. Each skill's `ADAPTATIONS.md` records what changes and why; regenerate the patches with `scripts/skills/refresh.sh` and check with `scripts/skills/check.sh` (see CLAUDE.md for `TMPDIR` and committing under `plugins/core/`).

**Verification** (107 item 14): `check.sh` passes; then a dry run of the tracker doc in a scratch Workspace outside the repository: a Map with three tickets (research, grilling, errand), wired; `frontier`; one ticket claimed, logged and resolved; one ruled out, one withdrawn; the stop codes and `show` with Decisions so far and Out of scope checked; then delete the scratch Workspace and name the result in the finish summary. The wayfinder session with the human is T-0046, not this Task.

## History

- 2026-11-23T11:12:28.152055700Z agent:meta — created
- 2026-11-26T14:46:20.099997900Z r2 agent:meta — updated description, inputs
- 2026-11-26T15:18:38.611610300Z r3 agent:meta — updated description, inputs, outputs
- 2026-11-26T15:21:14.882539300Z r4 agent:author [open → in-progress] — started
- 2026-11-26T15:25:03.101297100Z agent:author — Adapted setup (tracker doc, SKILL.md, domain.md, four files deleted), wayfinder (minimal edits plus an appended Workspace section), prototype step 6, the three ADAPTATIONS.md and README's plugins lines; refresh.sh and check.sh pass
- 2026-11-26T15:26:00.592577400Z agent:author — Dry run in a scratch Workspace: Map, three tickets wired, frontier, claim, log renewing lease-until, ticket resolve, rule-out, ticket withdraw, stops 14/10/11, show with generated Decisions so far and Out of scope, graph, reach refused for an Agent (exit 5); Workspace deleted
- 2026-11-26T15:26:04.866476700Z r5 agent:author [in-progress → in-review] — finished: Adapted setup (agent-tools tracker doc, CONTEXT.md, minimal Workspace), wayfinder (minimal edits plus an appended Workspace section) and prototype step 6 with ADAPTATIONS.md, regenerated patches (check.sh passes) and README's plugins lines; the dry run of every tracker-doc operation passed; reviewers should also look at the four deleted setup files (GitHub, GitLab and local trackers, triage labels).; waiting for review
- 2026-11-26T16:31:25.293394500Z r6 human:tsbo [in-review → done] — approved in REVIEW-0057
