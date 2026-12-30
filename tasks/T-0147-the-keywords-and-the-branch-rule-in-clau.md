---
id: T-01MB139PTJ4P9TTNT7AEDF1DJM
handle: T-0147
type: task
title: The keywords and the branch rule in CLAUDE.md
status: done
revision: 8
created: 2026-12-29T14:29:33.654535758Z
updated: 2026-12-30T10:13:16.696437003Z
author: agent:meta
refs:
  - id: T-01MB139JY7AA8FTA6EFP8XN7SZ
    rel: depends-on
    handle: T-0146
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
  - id: TICKET-01M8EGSPY90PR6M1WQ8YJG82YP
    rel: input
    handle: TICKET-0032
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
group: p6b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: prompts
    glob: roadmap/ticket/TICKET-0032-*.md
  - name: claude
    glob: '{CLAUDE.md,architecture/CLAUDE.md}'
  - name: reviews
    glob: roadmap/ticket/TICKET-0190-*.md
outputs:
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Write into `CLAUDE.md` how the human chooses the mode by keyword and how a Group is run. No code changes. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- The five keywords of `modes` item 4: "Work on T-NNNN", "Complete T-NNNN", "Work on group `<key>`", "Complete group `<key>`" and "Detail T-NNNN", which keeps its meaning. The Agent runs `at-task workmode … --reason "<keyword>"` only when the mode that applies differs from the keyword's.
- How a Group keyword is run (`modes` item 10): the main session loops over `at-task next --group <key>`; a Task without the human runs in a subagent with a fresh context, its review in another; `action: approve` is done at once as a formality; a Task with the human runs in the main session; it stops at the first Blocker or Task that needs the human.
- The branch rule (`modes` item 12): a Group keyword uses one branch, one commit per Task and one PR at the end, which the human merges; a single Task keeps its own PR.
- The next Group: what to do with a `group` that `at-prompt-runner next` shows, creating it and its `group-detail` Task from the Plan.
- The rest of `CLAUDE.md` that says who approves, reviews or details agrees with it (input `prompts` for what "Work on T-NNNN" means), as do `architecture/CLAUDE.md` and `docs/agents/`.
- 'Detail P7' (T-0136) gets the `task-type` `group-detail`, and this Group's review and closing get `group-review` and `group-close`. No mode is set on anything.

Settled in the Preflight, to be written in as well (the reasons are in the Clarifications):

- Only the human's own message counts as a keyword. A Task that `next` hands out or that a subagent gets is worked by its rendered Prompt, which never changes the mode; the text on exit 0 of `at-prompt-runner next` is changed accordingly. A "Complete" or Group keyword is also the request for the subagents it needs, a fresh reviewer for a single Task included. A `roadmap` Task stays `co-work` whatever the keyword.
- "Complete T-NNNN": the Agent commits, pushes and opens the PR once the reviewing Agent has approved. "Work on T-NNNN": after the human's review, when they ask.
- Under a "Complete" or Group keyword the rules of `CLAUDE.md` on branch, commit and PR come before those of the Group's description. The shared branch of a Group is `<key>/group`; the main session makes the commits, the subagents stay on the branch and do not commit.
- A Task with the human: the main session starts it, stops where it needs the human and continues the loop once they have acted, as after a Blocker; in a new session the same keyword resumes the Group on its branch. No PR before `at-task next --group` exits 11, unless the human asks; a stopped Task's changes stay uncommitted.
- A Group keyword for a Group not yet created: created on the shared branch if it is the one `at-prompt-runner next` shows, else nothing is created and the Agent says why.
- A new `group-detail` Task gets a description modelled on T-0136: derive the Tasks from the phase file, complete the Group's working rules, settle the open tickets the phase file gives to the Group, end with a `group-review` and a `group-close` Task.

Which reviews are an Agent's step is in [Detailing which reviews an Agent does](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md) (input `reviews`).

Check: every command named exists with these flags (`--help`), every relative link resolves, `at-task lint` is clean.

## Clarifications

### C1 — 2026-12-30T09:56:01.465141890Z preflight [agent, grilling]

**Question**: When are the commit and the PR of a "Complete T-NNNN" made? [Task]

**Answer**: Without asking, once the reviewing Agent has approved: the Agent commits, pushes and opens the PR, and the human merges it. With "Work on T-NNNN" it stays after the human's review, when they ask.

**Why**: The keyword counts as the request; a review by the human, which the working rules wait for, never comes in automatic.

### C2 — 2026-12-30T09:56:04.107752292Z preflight [agent, grilling]

**Question**: Which rules on branch, commit and PR hold under a "Complete" or Group keyword, those of CLAUDE.md or those of the Group's description? [Task]

**Answer**: Those of CLAUDE.md come first. For a Group keyword the main session creates the shared branch <key>/group, makes one commit per Task after its review and opens the PR; it tells each subagent to stay on that branch and not to commit. The Group descriptions stay unchanged.

**Why**: The Group descriptions ask for a branch per Task and a stop after finish, which contradicts the one shared branch.

### C3 — 2026-12-30T09:56:06.816969580Z preflight [agent, grilling]

**Question**: What does a Group keyword do with a Task that needs the human, and with a Blocker? [Task]

**Answer**: The main session starts the Task itself, stops wherever it needs the human's answer, approval or review, and continues the loop in the same session once it is given; likewise after a Blocker is resolved. In a new session the same keyword resumes the Group on its branch.

**Why**: The description says both that such a Task runs in the main session and that the loop stops at it.

### C4 — 2026-12-30T09:56:09.557439654Z preflight [agent, grilling]

**Question**: Is there a PR when a Group keyword stops before the Group is done? [Task]

**Answer**: No. Finished Tasks are committed, the changes of the stopped Task stay uncommitted in the working tree, and the Agent reports the branch and what it needs. The PR comes when at-task next --group exits 11, or earlier when the human asks.

**Why**: The decision is one PR at the end.

### C5 — 2026-12-30T09:56:12.234528815Z preflight [agent, grilling]

**Question**: What does a Group keyword do for a Group that does not exist yet? [Task]

**Answer**: If it is the Group at-prompt-runner next shows, the Agent creates it with its group-detail Task on the shared branch and goes on under the keyword; else it creates nothing and says why. Creating a Group without a keyword keeps its own branch and PR.

**Why**: A Group keyword uses one branch and one PR.

### C6 — 2026-12-30T09:56:14.883119232Z preflight [agent, grilling]

**Question**: What does the group-detail Task of a new Group contain? [Task]

**Answer**: Besides the Plan and the phase file as inputs, a description modelled on T-0136: derive the Tasks from the phase file, complete the working rules of the Group, settle the open tickets the phase file gives to the Group, and end with a group-review and a group-close Task. T-0147 also gets TICKET-0190 as an input.

**Why**: Without a description the Prompt of the Task would not be complete.

## History

- 2026-12-29T14:29:33.607924089Z r1 agent:meta create content — created
- 2026-12-30T09:51:57.436161727Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-30T09:56:01.465141890Z agent:meta log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T09:56:04.107752292Z agent:meta log lifecycle — decision C2 [agent, grilling]
- 2026-12-30T09:56:06.816969580Z agent:meta log lifecycle — decision C3 [agent, grilling]
- 2026-12-30T09:56:09.557439654Z agent:meta log lifecycle — decision C4 [agent, grilling]
- 2026-12-30T09:56:12.234528815Z agent:meta log lifecycle — decision C5 [agent, grilling]
- 2026-12-30T09:56:14.883119232Z agent:meta log lifecycle — decision C6 [agent, grilling]
- 2026-12-30T09:56:21.284781555Z r3 agent:meta refine content {description, inputs} — refined
- 2026-12-30T09:56:25.486004825Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Six points settled with the human (PR, branch and stops under the keywords, creating a Group, its group-detail Task); description extended, input reviews added.; waiting for approval
- 2026-12-30T09:57:53.135109571Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T09:58:30.769656362Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-30T09:58:45.751338416Z agent:meta log lifecycle — CLAUDE.md: keywords, running a Group, creating a Group, branch rule; task-type set on T-0136, T-0148 and T-0149
- 2026-12-30T10:00:52.497897593Z agent:meta log lifecycle — Checked: commands and flags against --help and in a scratch Workspace, relative links, at-task lint; architecture/CLAUDE.md and docs/agents need no change. A check that ran in this repository by mistake created PLAN-0005, G-0011, T-0155 and four files; removed again, stores reindexed
- 2026-12-30T10:00:56.750463365Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: CLAUDE.md has the five keywords, how a Group is run, how the next Group is created and the branch rule; T-0136, T-0148 and T-0149 have their task-type; review beyond CLAUDE.md: those three Task files, and that architecture/CLAUDE.md and docs/agents were left unchanged.; waiting for review
- 2026-12-30T10:13:16.696078390Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0148
