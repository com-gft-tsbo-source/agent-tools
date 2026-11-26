---
id: T-01M841PWFMZPHKVGV1CSDJAKH0
handle: T-0044
type: task
title: Adapt the grilling skill
status: done
revision: 5
created: 2026-11-23T11:12:26.116287100Z
updated: 2026-11-26T14:53:05.847214200Z
author: agent:meta
refs:
  - id: T-01M841PJCEJ3XCDXRZE9V0H7DG
    rel: depends-on
    handle: T-0039
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/grilling/SKILL.md
  - path: plugins/core/skills/grilling/ADAPTATIONS.md
  - path: patches/grilling.patch
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/grilling/` in its P2b part, as [Detailing the grilling adaptation](architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md) decides (input `detail`), on top of [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 4 and [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) (inputs `decision`, `skills`). The skill is today an unchanged copy of upstream; `upstream/matt-pocock-skills/` holds the original, `plugins/core/skills/domain-modeling/` is an adapted skill to model the wording, the section 'Workspace' and `ADAPTATIONS.md` on.

Scope:

- **Starting a session** (106 items 1, 8): a new section saying what the caller passes (the subject's Handle, the purpose, the Run if any, the inputs that frame the session), that grilling reads the subject (`show`) and the frame before round 1 and takes what they decide as settled, asks once for anything essential that is missing, and works without a Handle on a free-standing idea. With a Handle but without a Workspace or the Tool owning the subject (from the `PATH` or the Workspace's `dist/bin`), it says so and stops.
- **Recording** (106 items 3 to 7): for a ticket or a Map, `at-roadmap log <Handle> --message ...` once per answered round (`Round N: Q1 <title> — <answer>; ...`, deferred questions and `Parked: ...` marked; one line, since `log` joins lines) and a closing entry when the human confirms; `--run` only when the caller names one; before round 1 the History is read and the recorded decisions taken as settled. Tasks, Groups and Sets are grilled without recording, said at the start. Grilling never claims, resolves or releases; an unclaimed ticket is still logged; exit 5 (frozen ticket, reached Map) is reported and ends the recording. The session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:griller` ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 13, input `contract`).
- **Outside the subject** (106 item 9): a remark beyond the subject or its frame is named; the human takes it in, parks it (logged, repeated in the closing entry and the final summary, for the caller) or drops it; one contradicting an approved decision is named with that decision and parked. Grilling creates no ticket or Task.
- **`description`** (106 item 2): Agents invoke the skill whenever they need the human's decisions on a subject; it names the subject and `at-roadmap`.
- No other wording changes; the clauses 'Workspace-only wording', '`CONTEXT.md` as the glossary' and 'calls fully qualified' have nothing to change in upstream grilling, which `ADAPTATIONS.md` says (106 item 10). `agents/openai.yaml` stays unchanged. Codebase-agnostic: nothing specific to this repository goes into the skill.
- **`CLAUDE.md`** (106 item 11): the step 'Detail T-NNNN' invokes `agent-tools-core:grilling` with the Task as subject and purpose 'detail', in place of settling each point through AskUserQuestion; the rest of the step stays.

Record each change and its reason in `ADAPTATIONS.md`, then regenerate the patch with `scripts/skills/refresh.sh` and check with `scripts/skills/check.sh` (CLAUDE.md, 'Adapted upstream skills', and the Bash gotcha on `TMPDIR`). Never edit `upstream/` or `patches/` by hand.

Verification (106 item 12): `check.sh` passes; a dry run in a scratch Workspace outside the repository creates a Map and a `grilling` ticket, claims it, logs two rounds with one parked point and a closing entry along the skill's steps, and checks the History and the renewed `lease-until` in `at-roadmap ticket show`; delete the scratch Workspace afterwards and name the result in the finish summary.

## History

- 2026-11-23T11:12:26.097858900Z agent:meta — created
- 2026-11-26T14:46:07.817154600Z r2 agent:meta — updated description, inputs, outputs
- 2026-11-26T14:47:43.419934600Z r3 agent:author [open → in-progress] — started
- 2026-11-26T14:49:11.010733200Z agent:author — SKILL.md adapted (description; sections Starting a session, Recording, Outside the subject appended after upstream's unchanged text), ADAPTATIONS.md written, CLAUDE.md Detail step invokes agent-tools-core:grilling; patch refreshed
- 2026-11-26T14:50:57.317746500Z agent:author — Dry run in a scratch Workspace: Map and grilling ticket claimed by RUN-0001; two rounds and a closing entry logged as agent:griller with --run, one line each, deferred and Parked marked; lease-until renewed from 18:49:34 to 18:50:37; a Map took an entry; log on the resolved ticket exit 5; outside a Workspace exit 2; scratch deleted
- 2026-11-26T14:51:00.521417300Z r4 agent:author [in-progress → in-review] — finished: grilling adapted (description; Starting a session, Recording via at-roadmap log, Outside the subject appended after upstream's unchanged text), ADAPTATIONS.md, patch refreshed and check.sh consistent, dry run passed; reviewers should also look at the CLAUDE.md Detail step 2 now invoking agent-tools-core:grilling, and the `Set` case read through at-task list since at-task show names only Tasks; waiting for review
- 2026-11-26T14:53:05.846093300Z r5 human:tsbo [in-review → done] — approved in REVIEW-0056
