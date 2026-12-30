---
id: T-01MB139JY7AA8FTA6EFP8XN7SZ
handle: T-0146
type: task
title: The Prompt of the reviewing Agent
status: done
revision: 11
created: 2026-12-29T14:29:29.675514038Z
updated: 2026-12-30T09:34:40.085081233Z
author: agent:meta
refs:
  - id: T-01MB305A47PMZ1RC08P27K79W2
    rel: depends-on
    handle: T-0153
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: input
    handle: TICKET-0053
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: input
    handle: TICKET-0009
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB1PM05SMBXJKXAE5MCE2H9W
    rel: input
    handle: TICKET-0192
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: input
    handle: TICKET-0186
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
    rel: input
    handle: TICKET-0190
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: detailed-by
    handle: TICKET-0186
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
    rel: detailed-by
    handle: TICKET-0190
    pins:
      preflight:
        revision: 3
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: review
    glob: roadmap/ticket/TICKET-0053-*.md
  - name: prompts
    glob: roadmap/ticket/TICKET-0009-*.md
  - name: clarifications
    glob: roadmap/ticket/TICKET-0192-*.md
  - name: shown
    glob: roadmap/ticket/TICKET-0186-*.md
  - name: reviews
    glob: roadmap/ticket/TICKET-0190-*.md
outputs:
  - path: prompts/review-task.md
  - path: tools/template/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 7
  policy: v2
---
Write the template `review-task` and let `at-template` pick it (`decision` item 14). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do, [Detailing what interaction shows](roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md) (input `shown`) when the human takes part, [Detailing which reviews an Agent does](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md) (input `reviews`) which reviews are an Agent's step.

- **When it is picked**: `at-template render --task` picks `review-task` for an `in-review` Task whose review is an Agent's step, by the one rule `at-task next` uses for `action: review` (`reviews` items 1 to 3): not while a Quality check is pending or running, and not when the human reviews; those render as today. `at-template which` and `lint` know it. It is looked up with the role `reviewer`, the Task's own Prompt in it with the Task's own role. `--stage execute` still renders the Task's own Prompt.
- **What it carries**: the Task's own Prompt, the outputs, and as `review.history` the History lines since the Task last entered Execute, as `dialogue/consult` gets its lines: the finish summary, the progress and the reason of a `review request`. The Prompt calls them the Agent's own claims, to be checked, and says that the Agent Commands in the Task's own Prompt are not the reviewer's. For a Command Task or a Task without a `template` it shows the description, the inputs and the `command` in place of the Task's own Prompt.
- **What the reviewer does**: check the outputs and the diff against the description and the inputs, run the tests, change nothing in the work. The diff is what the Run changed: through the Workspace's version control if it has one, uncommitted changes included, otherwise through the outputs and the files the History names; the Prompt does not name git.
- **The verdict**: `changes-requested` only when the work misses the description, contradicts an input, lacks an output, has a defect or fails its tests; anything smaller goes under Findings in an approving report. When the description itself is wrong, the report also gets `reopen-to: draft`.
- **The report**: written with `at-doc` (author `agent:reviewer`, a `reviews` ref with its Pin on the revision the reviewer read), submitted with `at-doc submit` and `at-task review submit`. When a Review Report of the Task is still in `draft` or `review`, the new one also gets `--ref supersedes=<that report>`, else `at-doc submit` refuses it as a second open one; the same way replaces a report whose Pin went stale after `at-doc submit`. No Tool changes for this.
- **A point only the human may decide**, by the limits of `modes` item 5: no report, but an open, undecided ticket and `at-task blocker add` naming it. The Task stays `in-review`, and `next` hands the review out again once the Blocker is resolved; the Prompt then shows the answer.
- It says that the reviewer has a fresh context and is not the Agent that did the work, since `at-task` cannot check that. It is codebase-agnostic, and `reviewer/review-document` (P9) and `reviewer/review-code` (P10) may replace it.

Builds on Task 2 of the Group and on the inputs `review` and `prompts`. Tests: rendering tests for an `in-review` Task in each mode, with each stored `review` value, after an Agent's approval under `agent+human`, with a pending Quality check, with `--stage execute`, and for a Command Task and a Task without a `template`; and one `CliHarness` test that follows the commands the Prompt names from `in-review` to `done` and to rework, with a second round after the rework. Help texts and README's `template` row follow.

## Clarifications

### C1 — 2026-12-30T09:17:20.142728155Z preflight [agent, grilling]

**Question**: How does an Agent submit a second Review Report while the first one is still in review? [Task]

**Answer**: The Prompt has the reviewer create it with --ref supersedes=<earlier report> when a report of the Task is still in draft or review; no Tool changes. The same way replaces a report whose Pin went stale after at-doc submit.

**Why**: at-doc submit refuses a second open report, and rework, supersede and approve are human commands; the reports of one supersedes chain count as one.

### C2 — 2026-12-30T09:17:22.925382336Z preflight [agent, grilling]

**Question**: What is the diff the reviewer checks? [Task]

**Answer**: What the Run changed: through the Workspace's version control if it has one, uncommitted changes included, otherwise through the outputs and the files the History names. The Prompt does not name git.

**Why**: The product never uses git and the Prompt is codebase-agnostic.

### C3 — 2026-12-30T09:17:25.942006489Z preflight [agent, grilling]

**Question**: How does the finish summary get into the Prompt? [Task]

**Answer**: at-task hands over the History lines since the Task last entered Execute as review.history; the Prompt calls them the Agent's own claims, to be checked.

**Why**: They hold the finish summary, the progress and the reason of a review request, and dialogue/consult gets its lines the same way.

### C4 — 2026-12-30T09:17:28.716690147Z preflight [agent, grilling]

**Question**: When does the reviewer request changes? [Task]

**Answer**: Only when the work misses the description, contradicts an input, lacks an output, has a defect or fails its tests; anything smaller goes under Findings in an approving report. When the description itself is wrong, the report also gets reopen-to: draft.

**Why**: Trivia would use up the rework limit and raise a Blocker.

### C5 — 2026-12-30T09:17:31.781974917Z preflight [agent, grilling]

**Question**: What does the reviewer do with a point only the human may decide? [Task]

**Answer**: It submits no report, opens an undecided ticket and runs at-task blocker add naming it, within the limits of Interaction Modes item 5; the Task stays in-review and next hands the review out again once the Blocker is resolved.

**Why**: The limits are those of a working Agent without the human.

### C6 — 2026-12-30T09:17:34.602419553Z preflight [agent, grilling]

**Question**: What does review-task show for a Command Task or a Task without a template? [Task]

**Answer**: The description, the inputs and the command in place of the Task's own Prompt, instead of exit 2.

**Why**: at-task next hands out the review of such a Task too.

### C7 — 2026-12-30T09:17:37.402587515Z preflight [agent, grilling]

**Question**: Which role and Stage does the lookup use? [Task]

**Answer**: review-task is looked up with {role} = reviewer, the included Prompt with the Task's own role; --stage execute still renders the Task's own Prompt.

**Why**: A Workspace can then override it for the reviewer, and --stage works as for a Task awaiting the human.

## History

- 2026-12-29T14:29:29.630249675Z r1 agent:meta create content — created
- 2026-12-29T20:07:42.055967628Z r2 agent:meta update content {depends-on, inputs} — updated
- 2026-12-29T21:01:11.427726724Z r3 agent:meta update content {depends-on} — updated
- 2026-12-30T08:13:30.189181648Z r4 agent:meta update content {depends-on} — updated
- 2026-12-30T09:14:58.792069353Z r5 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T09:17:20.142728155Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T09:17:22.925382336Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-30T09:17:25.942006489Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-30T09:17:28.716690147Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-30T09:17:31.781974917Z agent:coder log lifecycle — decision C5 [agent, grilling]
- 2026-12-30T09:17:34.602419553Z agent:coder log lifecycle — decision C6 [agent, grilling]
- 2026-12-30T09:17:37.402587515Z agent:coder log lifecycle — decision C7 [agent, grilling]
- 2026-12-30T09:18:12.977438012Z r6 agent:coder refine content {description, inputs} — refined
- 2026-12-30T09:18:17.533953136Z r7 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Seven open points settled with the human (second review round, diff, finish summary, verdict, Blocker, Tasks without a Prompt, lookup); T-0186 and T-0190 added as inputs; waiting for approval
- 2026-12-30T09:22:59.570519577Z r8 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T09:23:15.982406058Z r9 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T09:27:04.814552274Z agent:coder log lifecycle — review-task written, picked by at-template through the rule of at-task next (TaskListContext.agentReviews); tests in ReviewPromptCliTest; contract, README and tools/CLAUDE.md follow
- 2026-12-30T09:33:45.931394624Z r10 agent:coder [in-progress → in-review] finish lifecycle — finished: at-template render --task gives an Agent the Prompt review-task for a Task whose review is its step, by the same rule as at-task next. Look beyond the outputs at TaskListContext.agentReviews (moved from Transitions), ReadModel.promptData and ReviewPromptCliTest, which follows the Prompt's commands to done and through two reworks. TICKET-0196 is new and undecided: the human's report after an Agent's approval under agent+human; waiting for review
- 2026-12-30T09:34:40.084756324Z r11 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0147
