---
id: T-01MB46VARQEM8XFZYMB6MPNR62
handle: T-0167
type: task
title: P7 review
status: done
revision: 11
created: 2026-12-30T19:29:20.154918027Z
updated: 2026-12-31T11:37:43.968259344Z
author: agent:meta
refs:
  - id: T-01MB46V78C8D2A1Y169R9S0GEV
    rel: depends-on
    handle: T-0166
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: input
    handle: TICKET-0197
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: input
    handle: TICKET-0073
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: input
    handle: MAP-0001
    via:
      - glob
    pins:
      preflight:
        revision: 9
  - id: TICKET-01M9TCHSJTNNFV7PTFMX3RV9XQ
    rel: input
    handle: TICKET-0157
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TDSE2GY4W4H4HTEA4PHNHF
    rel: input
    handle: TICKET-0158
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
    rel: input
    handle: TICKET-0161
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKSQWN80NKN03170Z6MB2ZY
    rel: input
    handle: TICKET-0162
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB0FH7VM6EB3MPNC6B63A30R
    rel: input
    handle: TICKET-0175
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
    rel: input
    handle: TICKET-0176
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB0P7KQW8H9EVDHG0W5J0DY7
    rel: input
    handle: TICKET-0181
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
    rel: input
    handle: TICKET-0196
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4JN34WEZ1MZPCJ1XY8201E
    rel: input
    handle: TICKET-0199
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: input
    handle: TICKET-0200
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4Q8CJYA7PW2XGM24ZRNGT5
    rel: input
    handle: TICKET-0201
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4Q90129QXBNSSTZ92D6XH2
    rel: input
    handle: TICKET-0202
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4RF3QKGZ4JM7QV97GKS0AN
    rel: input
    handle: TICKET-0203
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4RF509MBRXRCK4VNFC9KF4
    rel: input
    handle: TICKET-0204
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4T1KX0F6MRE1MNZTQ4BRAC
    rel: input
    handle: TICKET-0205
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
    rel: input
    handle: TICKET-0206
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
group: p7
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-6b-review.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: decided
    glob: roadmap/ticket/TICKET-{0157,0158,0161,0162,0175,0176,0181,0196}-*.md
  - name: built
    glob: roadmap/ticket/TICKET-{0199,0200,0201,0202,0203,0204,0205,0206}-*.md
  - name: vision
    glob: architecture/VISION.md
  - name: tools
    glob: tools/CLAUDE.md
outputs:
  - path: architecture/roadmap/reviews/phase-7-review.md
task-type: group-review
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Have you read the Clarifications C1 to C5 of T-0156 (the first Task
      completed without you: tasks/T-0156-the-human-s-report-after-an-agent-s-appr.md)
      and its Review Report (docs/review-report/REVIEW-0154-review-of-t-0156.md),
      and what did you notice: were the decisions and the review good enough, or should
      something change? P7 may only close once you have (item 13 of "Done when" in
      its phase file), and your look is recorded nowhere. If you have not read them
      yet, please do so now; "read, nothing noticed" is a full answer. If you like,
      answer finding 2 of architecture/roadmap/reviews/phase-7-review.md here too:
      will you run "mvn verify" once on Windows on p7/group (it has to be pushed first)
      before P7 is closed, as proposed, or do you accept closing without it?'
    raised-by: agent:reviewer
    raised: 2026-12-31T03:04:03.334675587Z
    answer: 'Read, nothing noticed. On finding 2: I will run mvn verify on Windows
      before P7 is closed.'
    resolved-by: human:brunko
    resolved: 2026-12-31T11:26:18.918807622Z
preflight-validation:
  revision: 4
  policy: v2
---
Review P7 as [TICKET-0070](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, amended by [TICKET-0073](roadmap/ticket/TICKET-0073-closing-p2.md) (input `method`), into `architecture/roadmap/reviews/phase-7-review.md`, in the form of the P6b review (input `example`): each item of 'Done when' in the phase file with a verdict and evidence, the build, the drift between the documents and the code, the open tickets with a proposed phase, the Tasks of the Group, and the findings, each with a proposed outcome for the human. Cover every Task of the Group and every ticket resolved while building (inputs `decided` and `built`), and list the decisions Agents took without the human (input `built`) where the human sees them. Take up the points the Review Reports of the Group's Tasks left open, each checked again. Name the findings whose outcome the closing Task needs from the human apart from those an Agent settles.

Two items need the human. The check of the launchers on Windows is recorded in this Task's History: use it. What they saw in the first Task completed without them (T-0156) is recorded nowhere: write the review completely first with that item open, and ask for it last, with a Blocker, if the phase cannot be judged without it. Never answer for the human.

Tests: `mvn verify` once, in a fresh clone; end-to-end runs in scratch Workspaces with the `stub` adapter, never the loop on this repository's own Workspace.

## Clarifications

### C1 — 2026-12-31T02:47:20.750153295Z preflight [agent, detailing]

**Question**: The description asks the human for the Windows check and for what they saw in T-0156 at the start; how, when no human takes part? [Task]

**Answer**: Not at the start. The Windows check is recorded in this Task's History (2026-12-30, after PR #282) and is used as it is. What the human saw in T-0156 is recorded nowhere; the review is written completely first with that item visibly open, and only then decided whether it needs a Blocker. No answer is invented for the human.

**Why**: The Interaction Mode is automatic, and a Blocker ends the Run at once; with the review written first the human answers one question with everything in front of them. Asking at the start would stop the whole review for one of fifteen items.

### C2 — 2026-12-31T02:47:26.031071422Z preflight [agent, detailing]

**Question**: Which tickets belong to 'every ticket resolved while building', and does the Task name them? [Task]

**Answer**: TICKET-0199 to TICKET-0206, all decided by Agents, plus the seven open tickets decided in the Detailing (0157, 0158, 0161, 0162, 0175, 0176, 0181) and 0196. They are added as inputs, as is tools/CLAUDE.md and VISION for the drift check.

**Why**: The Task was described before 0199 to 0206 existed; a review has to read what it covers.

### C3 — 2026-12-31T03:02:19.935641444Z execute [agent, detailing]

**Question**: What is the outcome of finding 3 of the P7 review, "Eight tickets were decided without the human"? [Task]

**Answer**: Accept. Proposed and taken: accept.

**Why**: each stays within what the mode `automatic` lets an Agent decide. The one most likely to surprise is 0203: `loop --group` stops at a ticket an Agent could work.

### C4 — 2026-12-31T03:02:24.965406740Z execute [agent, detailing]

**Question**: What is the outcome of finding 4 of the P7 review, "The Stop Summary can show the wrong step after `loop --group`"? [Task]

**Answer**: Fix in P7, in a new Task. Proposed and taken: fix in P7: name the step's own Task or ticket in the command, and give each Run aborted for another reason its step.

**Why**: the text promises that the command shows the step.

### C5 — 2026-12-31T03:02:30.080223767Z execute [agent, detailing]

**Question**: What is the outcome of finding 5 of the P7 review, "Three failures leave the loop badly"? [Task]

**Answer**: Fix in P7, in the same Task. Proposed and taken: fix in P7.

**Why**: rare, but a headless loop runs unattended, and each fix is a few lines.

### C6 — 2026-12-31T03:02:34.767231456Z execute [agent, detailing]

**Question**: What is the outcome of finding 6 of the P7 review, "An approval the loop gives looks like the human's"? [Task]

**Answer**: Fix in P7, in the same Task. Proposed and taken: fix in P7: the loop leaves a line in the History, as `at-task log` writes it, that it gave the approval.

**Why**: P6b's goal is that the human sees afterwards which decisions were theirs; the author stays as T-0162 C5 settled it.

### C7 — 2026-12-31T03:02:40.001031558Z execute [agent, detailing]

**Question**: What is the outcome of finding 7 of the P7 review, "Four rules have no test"? [Task]

**Answer**: Fix in P7, in the same Task. Proposed and taken: fix in P7.

**Why**: cheap beside findings 4 to 6, in the same classes.

### C8 — 2026-12-31T03:02:44.757344419Z execute [agent, detailing]

**Question**: What is the outcome of finding 8 of the P7 review, "Small points of style in the code"? [Task]

**Answer**: Fix in P7, in the same Task. Proposed and taken: fix in P7.

**Why**: the first can break item 1 unnoticed.

### C9 — 2026-12-31T03:02:49.616157845Z execute [agent, detailing]

**Question**: What is the outcome of finding 9 of the P7 review, "README lacks the limits of the loop and the Stop Summary"? [Task]

**Answer**: Fix in P7, in T-0168. Proposed and taken: fix in P7, in T-0168.

**Why**: README's table is where the configuration of a Tool is looked up.

### C10 — 2026-12-31T03:02:54.441425825Z execute [agent, detailing]

**Question**: What is the outcome of finding 10 of the P7 review, "VISION gives the Orchestrator what the Tool does"? [Task]

**Answer**: Fix in P7, in T-0168. Proposed and taken: fix in P7, in T-0168: the Tool loops and writes the Stop Summary, the Orchestrator makes the judgement calls from P11 on.

**Why**: decided already (0197 items 1 and 7), only the file is behind.

### C11 — 2026-12-31T03:02:59.789176855Z execute [agent, detailing]

**Question**: What is the outcome of finding 11 of the P7 review, ""likewise" in `CONTEXT.md` points at the wrong rule"? [Task]

**Answer**: Fix in P7, in T-0168. Proposed and taken: fix in P7, in T-0168.

**Why**: read as it stands, it says the opposite of the rule.

### C12 — 2026-12-31T03:03:04.714474659Z execute [agent, detailing]

**Question**: What is the outcome of finding 12 of the P7 review, "The phase file does not name the tickets resolved while building"? [Task]

**Answer**: Fix in P7, in T-0168. Proposed and taken: fix in P7, in T-0168.

**Why**: three of them amend tickets it names; the P6b review had the same finding.

### C13 — 2026-12-31T03:03:09.889470218Z execute [agent, detailing]

**Question**: What is the outcome of finding 13 of the P7 review, "`review-task` says it is no Run, also in a review Run"? [Task]

**Answer**: Defer to P9. Proposed and taken: defer to P9: T-0168 names `review-task` beside TICKET-0166 in P9's phase file and adds it to the ticket's question.

**Why**: the sentence leads to no wrong step, no real Agent runs before P9, and that ticket decides the wording for all three Prompts.

### C14 — 2026-12-31T03:03:14.677407428Z execute [agent, detailing]

**Question**: What is the outcome of finding 14 of the P7 review, "Every report of an Agent leaves a lasting `stale-pin` warning"? [Task]

**Answer**: Defer to P9. Proposed and taken: defer to P9 with TICKET-0207, opened here; T-0168 names it in P9's phase file.

**Why**: it fails nothing, and the answer touches the rules of Pins, which are not P7's.

### C15 — 2026-12-31T03:03:19.651620790Z execute [agent, detailing]

**Question**: What is the outcome of finding 15 of the P7 review, "Two edge cases of the inputs recorded at `start`"? [Task]

**Answer**: Accept. Proposed and taken: accept.

**Why**: both fail safely, no legacy Task is left in this Workspace, and `at-migrate` goes once no Workspace needs it.

### C16 — 2026-12-31T03:03:24.725213197Z execute [agent, detailing]

**Question**: What is the outcome of finding 16 of the P7 review, "Two records are hard to read or to run again"? [Task]

**Answer**: Accept. Proposed and taken: accept.

**Why**: the Loop's definition has the command, the Stop Summary is the readable form, and the output of events belongs to every streaming Tool.

### C17 — 2026-12-31T03:03:29.874102328Z execute [agent, detailing]

**Question**: What is the outcome of finding 17 of the P7 review, "Three slips in how the Tasks were worked"? [Task]

**Answer**: Accept. Proposed and taken: accept.

**Why**: every decision was recorded before the Execute Run it concerns, and no result depends on the order.

### C18 — 2026-12-31T03:03:34.933758875Z execute [agent, detailing]

**Question**: What is the outcome of finding 18 of the P7 review, "The build takes longer than `tools/CLAUDE.md` says"? [Task]

**Answer**: Accept. Proposed and taken: accept.

**Why**: the table names its date and its 2300 tests; the 261 new ones include 98 in `assembly`, which start processes. Measure again when the build is next tuned.

## History

- 2026-12-30T19:29:20.106629665Z r1 agent:meta create content — created
- 2026-12-30T22:45:54.877686752Z agent:coder log lifecycle — Done when 14: the human checked the launchers of T-0157 on Windows on 2026-12-30, on main after PR #282, and reported that every step worked as expected: launcher.cmd through Git Bash with non-ASCII text, a wildcard, --body @file and the exit code; the sh launcher with an unwritable TMPDIR; launcher.cmd without Git Bash; and, as CLAUDE.md warns, --body @file through bash from PowerShell fails
- 2026-12-31T02:46:42.706364595Z r2 agent:reviewer [draft → in-progress] start lifecycle — started
- 2026-12-31T02:47:20.750153295Z agent:reviewer log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T02:47:26.031071422Z agent:reviewer log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T02:47:38.475172339Z r3 agent:reviewer refine content {description, inputs} — refined
- 2026-12-31T02:47:47.797177619Z r4 agent:reviewer [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The description asked an absent human at the start and named none of the tickets resolved while building; settled in C1 and C2, inputs and description refined.; waiting for approval
- 2026-12-31T02:48:01.926923606Z r5 agent:reviewer [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T02:48:32.390132652Z r6 agent:reviewer [open → in-progress] start lifecycle — started
- 2026-12-31T03:00:21.655379193Z human:brunko log lifecycle — Checked every item of Done when, ran mvn verify in a fresh clone (2561 tests, green) and the loop in scratch Workspaces, read the Review Reports and all tickets; next the review file
- 2026-12-31T03:02:19.935641444Z agent:reviewer log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T03:02:24.965406740Z agent:reviewer log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T03:02:30.080223767Z agent:reviewer log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T03:02:34.767231456Z agent:reviewer log lifecycle — decision C6 [agent, detailing]
- 2026-12-31T03:02:40.001031558Z agent:reviewer log lifecycle — decision C7 [agent, detailing]
- 2026-12-31T03:02:44.757344419Z agent:reviewer log lifecycle — decision C8 [agent, detailing]
- 2026-12-31T03:02:49.616157845Z agent:reviewer log lifecycle — decision C9 [agent, detailing]
- 2026-12-31T03:02:54.441425825Z agent:reviewer log lifecycle — decision C10 [agent, detailing]
- 2026-12-31T03:02:59.789176855Z agent:reviewer log lifecycle — decision C11 [agent, detailing]
- 2026-12-31T03:03:04.714474659Z agent:reviewer log lifecycle — decision C12 [agent, detailing]
- 2026-12-31T03:03:09.889470218Z agent:reviewer log lifecycle — decision C13 [agent, detailing]
- 2026-12-31T03:03:14.677407428Z agent:reviewer log lifecycle — decision C14 [agent, detailing]
- 2026-12-31T03:03:19.651620790Z agent:reviewer log lifecycle — decision C15 [agent, detailing]
- 2026-12-31T03:03:24.725213197Z agent:reviewer log lifecycle — decision C16 [agent, detailing]
- 2026-12-31T03:03:29.874102328Z agent:reviewer log lifecycle — decision C17 [agent, detailing]
- 2026-12-31T03:03:34.933758875Z agent:reviewer log lifecycle — decision C18 [agent, detailing]
- 2026-12-31T03:03:58.483745181Z agent:reviewer log lifecycle — The review file is complete: 12 items met, 9 and 15 partly, 13 open. Findings 3 to 18 are settled (C3 to C18), 1 and 2 wait for the human; TICKET-0207 opened, undecided. Left for the next Run: enter the human's answer in item 13 and finding 1 (and in finding 2 if they answer it), then finish. T-0168 needs a fix Task for findings 4 to 8 first and more outputs, as the review says
- 2026-12-31T03:04:03.337525036Z r7 agent:reviewer [in-progress → open] blocker add lifecycle — blocker raised: Have you read the Clarifications C1 to C5 of T-0156 (the first Task completed without you: tasks/T-0156-the-human-s-report-after-an-agent-s-appr.md) and its Review Report (docs/review-report/REVIEW-0154-review-of-t-0156.md), and what did you notice: were the decisions and the review good enough, or should something change? P7 may only close once you have (item 13 of "Done when" in its phase file), and your look is recorded nowhere. If you have not read them yet, please do so now; "read, nothing noticed" is a full answer. If you like, answer finding 2 of architecture/roadmap/reviews/phase-7-review.md here too: will you run "mvn verify" once on Windows on p7/group (it has to be pushed first) before P7 is closed, as proposed, or do you accept closing without it?
- 2026-12-31T11:26:18.920410482Z r8 human:brunko blocker resolve lifecycle — blocker B1 resolved: Read, nothing noticed. On finding 2: I will run mvn verify on Windows before P7 is closed.
- 2026-12-31T11:26:48.827847431Z r9 agent:reviewer [open → in-progress] start lifecycle — started
- 2026-12-31T11:27:32.021921255Z agent:reviewer log lifecycle — Entered the human's answer to B1: item 13 of Done when is met (13 met, 9 and 15 partly), finding 1 is settled, finding 2 is agreed and pending: mvn verify on Windows has not run yet, T-0168 needs its result. The log line of 2026-12-31T03:00:21Z was written under human:brunko, but describes the reviewing Agent's work of that Run, which evidently had no author set; it is no statement of the human's
- 2026-12-31T11:27:39.665048925Z r10 agent:reviewer [in-progress → in-review] finish lifecycle — finished: P7 review complete: 13 items met, 9 and 15 partly; findings 4 to 8 need a fix Task before T-0168, and the human's mvn verify on Windows (finding 2) is agreed but pending and has to be there before P7 closes; look also at TICKET-0207, opened undecided; waiting for review
- 2026-12-31T11:37:43.965434093Z r11 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0166
