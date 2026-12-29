---
id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
handle: T-0135
type: task
title: Close P6
status: done
revision: 14
created: 2026-12-14T13:08:25.096845600Z
updated: 2026-12-29T13:26:53.874748108Z
author: agent:meta
refs:
  - id: T-01M9TAP34NJ4JX5133DFTQDKJK
    rel: depends-on
    handle: T-0134
  - id: T-01MB0PRNH9XC51Z6J8TEE44VK4
    rel: depends-on
    handle: T-0137
  - id: REVIEW-01MB0MYX45N8JBWV0FWTWPWMQB
    rel: input
    handle: REVIEW-0132
    via:
      - id
    pins:
      preflight:
        revision: 3
  - id: PLAN-01M9FPEEWF22D9T6ZF82RJBMQT
    rel: input
    handle: PLAN-0003
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: input
    handle: ADR-0011
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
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
  - id: TICKET-01M8EGSPYGZR8ATRJQ4XA389N4
    rel: input
    handle: TICKET-0069
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAKQYMBFARZTQG5Y63M3FSK5
    rel: input
    handle: TICKET-0160
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB14Q1GM3BCR7ZR0HXG5G2
    rel: input
    handle: TICKET-0164
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQENYVVZQXGJD2ZF7753V75
    rel: input
    handle: TICKET-0167
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQN9PJB95ETHDVTSJDET4QQ
    rel: input
    handle: TICKET-0168
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: input
    handle: TICKET-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: input
    handle: TICKET-0170
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: input
    handle: TICKET-0171
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
    rel: input
    handle: TICKET-0172
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZBNH2FN6M2K2343HW1RR2S
    rel: input
    handle: TICKET-0173
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: input
    handle: TICKET-0174
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: detailed-by
    handle: TICKET-0171
    pins:
      preflight:
        revision: 3
group: p6
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-6-review.md
  - name: example
    glob: architecture/roadmap/reviews/phase-5b-review.md
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
  - name: report
    id: REVIEW-0132
  - name: plan
    id: PLAN-0003
  - name: adr
    id: ADR-0011
  - name: phase-8
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: phase-8b
    glob: architecture/roadmap/phase-8b-impact-tools.md
  - name: phase-9
    glob: architecture/roadmap/phase-9-prompts-and-running-agents.md
  - name: vision
    glob: architecture/VISION.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0160,0164,0165,0167,0168,0169,0170,0171,0172,0173,0174}-*.md
outputs:
  - path: architecture/roadmap/phase-6-the-new-tools.md
  - path: architecture/roadmap/reviews/phase-6-review.md
  - path: architecture/roadmap/phase-7-orchestration-tools.md
  - path: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - path: architecture/roadmap/phase-9-prompts-and-running-agents.md
  - path: architecture/README.md
  - path: architecture/VISION.md
  - path: CONTEXT.md
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Three steps only the human can do. (1) Finding 2: run ''mvn verify''
      once on Windows on the current main (47b9177) and answer with the commit, the
      exit code, the failures, the test counts of common and doc (649 and 225 on Linux)
      and any test file ''git status --ignored'' shows that the repository lacks.
      (2) Finding 7: ''! dist/bin/at-doc supersede ADR-0011 --revision 4''. (3) Finding
      9: ''! dist/bin/at-doc supersede PLAN-0003 --revision 4''. Then resolve this
      Blocker with the Windows result as the answer.'
    raised-by: agent:meta
    raised: 2026-12-29T10:42:21.390950717Z
    answer: 'Windows at 47b9177: red, 10 failures, see T-0137'
    resolved-by: human:brunko
    resolved: 2026-12-29T11:47:29.047210571Z
preflight-validation:
  revision: 11
  policy: v2
---
Close P6 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`). REVIEW-0132 (input `report`), the human's Review Report on the P6 review Task, decided all 14 findings of `architecture/roadmap/reviews/phase-6-review.md` (input `review`) as proposed: 2 to 9 and 11 are fixed in P6, 1 and 10 are deferred to P7, 12 to P9, 13 and 14 are accepted. No code, contract or schema changes.

1. Carry out the findings fixed here; the Drift table of the review file has the details, the tickets resolved while P6 was built (input `decisions`) the rules:
   - Finding 3: the phase file (input `phase`) gets the order of `next` from [The order and the stops of at-prompt-runner next](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md), the conditions of `at-workspace init` from TICKET-0170 and TICKET-0171 (also in Done when 9), and names the eight tickets it does not name yet: 0160, 0164, 0165, 0167 to 0171.
   - Finding 4: README's Tools table (input `readme`): the `prompt-runner` row names its commands, exits, adapters, configuration and `run-timeout`; the rows `task`, `template`, `doc` and `roadmap` get what P6 added. Check each against the contracts and `--help`.
   - Finding 5: `CONTEXT.md`'s Run (input `context`) reads "One recorded execution of an Agent, or of a Command Task's command, by the prompt-runner Tool."
   - Finding 6: `tools/CLAUDE.md` (input `claude`) names the policy `v2` as what `finish` writes.
   - Finding 8: the P9 phase file (input `phase-9`) no longer lists the `brief` skeleton as still to be written (it ships since T-0130, P9 may refine it) and says that `at-workspace init` switches its Detail Task to `meta/detail-group`.
   - Finding 11: P7's phase file (input `next-phase`) names TICKET-0157, 0158, 0161 and 0162, P8's (input `phase-8`) 0159, P9's 0163 and 0166.
2. Carry out the deferred findings: 1 through TICKET-0157 in P7's phase file. 10: open a `grilling` ticket on MAP-0001, "Run records for the commands of Sets and Loops", open and undecided, asking whether a Set production and a Loop filter get a Run record, or whether the History is enough and TICKET-0012, VISION and `types/run.schema.json` (`generator`, `output-hash`, `changed-files`, the example of `warnings`) are changed to say so; P7's phase file names it as one to decide in Detail P7, and the ticket, VISION's sentence and the schema stay as they are until then. 12: a line under "To add detail" of the P9 phase file.
3. Rewrite each Decision line of the review file in the form of the P5b review (input `example`): the outcome and where it was settled. Update every other text and `CLAUDE.md`'s State line and VISION's phase table (input `vision`) that say where P6 stands: done and reviewed.
4. When everything that needs no human is done, raise one Blocker (`at-task blocker add`) asking the human for all of:
   - Finding 2: `mvn verify` once on Windows on the current main, reporting the commit, the exit code, the failures, the test counts of `common` and `doc` (649 and 225 on Linux) and any test file `git status --ignored` shows that the repository lacks. A failure becomes a fix Task this Task depends on, and the Status line waits for it.
   - Finding 7: `! dist/bin/at-doc supersede ADR-0011 --revision <n>` (input `adr`).
   - Finding 9: `! dist/bin/at-doc supersede PLAN-0003 --revision <n>` (input `plan`), as [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) says.
5. After the Blocker is resolved, edit the two drafts, record each with `at-doc revise`, check with `at-doc lint` and `at-doc submit` it; the human approves them with `at-doc approve` after the review of this Task:
   - The successor of ADR-0011 changes only the paragraph on handing out across the stores: the order of TICKET-0169 item 2, agent-driven before human-driven tickets within a step, a link to TICKET-0169 beside TICKET-0117, and no "Until it exists". It gets a `derives-from` ref to T-0135. `tools/CLAUDE.md` then cites the successor; older tickets, reviews and ADR-0010 keep their links.
   - The successor of PLAN-0003 changes only the section Groups and the `derives-from` ref, which becomes T-0135: `p8b: P8b - Impact Tools` between `p8` and `p9`, depending on `p8`, goal and scope from its phase file (input `phase-8b`); `p9` depends on `p8b`, and its goal says "P4 to P8b".
6. The phase file gets its Status line in the form of P5b's, only after the Windows run is reported green: done and reviewed by the human, with the date, the fixed, deferred and accepted findings, the result of the Windows run, and the Tasks and tickets added after the Detailing.

Checks: `at-task lint`, `at-roadmap lint`, `at-doc lint` and `at-template lint --dir prompts` are clean, and every relative link written resolves. The finish summary names the new ticket, the two drafts and the commands that approve them.

## History

- 2026-12-14T13:08:25.050640600Z r1 agent:meta create content — created
- 2026-12-29T10:30:13.647729258Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-29T10:35:59.372515469Z r3 agent:meta refine content {description, outputs, inputs} — refined
- 2026-12-29T10:36:02.832336559Z agent:meta log lifecycle — Preflight Q1: the Windows run of finding 2 is asked for in one Blocker with the two supersedes, after everything else is done; a failure becomes a fix Task and the Status line waits (human)
- 2026-12-29T10:36:07.628010600Z agent:meta log lifecycle — Preflight Q2: the successor of ADR-0011 changes only the paragraph on handing out (order of TICKET-0169, agent-driven first, no 'Until it exists'), derives-from T-0135; tools/CLAUDE.md cites it (human)
- 2026-12-29T10:36:12.351882468Z agent:meta log lifecycle — Preflight Q3: the successor of PLAN-0003 adds p8b between p8 and p9, depending on p8; p9 depends on p8b, its goal says P4 to P8b; derives-from T-0135 (human)
- 2026-12-29T10:36:17.135865265Z agent:meta log lifecycle — Preflight Q4: finding 10 becomes an open grilling ticket 'Run records for the commands of Sets and Loops', decided in Detail P7; schema, VISION sentence and TICKET-0012 stay until then (human)
- 2026-12-29T10:36:21.874221875Z agent:meta log lifecycle — Preflight Q5: inputs REVIEW-0132, PLAN-0003, ADR-0011, VISION, the phase files of P8, P8b and P9 and the tickets resolved in P6 added; outputs README, CONTEXT.md, tools/CLAUDE.md and the phase files of P7, P8 and P9 added (human)
- 2026-12-29T10:36:30.513120482Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled five points with the human: the findings spelled out as decided in REVIEW-0132, one Blocker for the Windows run and the two supersedes, the scope of the successors of ADR-0011 and PLAN-0003, the ticket for finding 10, and the missing inputs and outputs added.; waiting for approval
- 2026-12-29T10:40:32.302120919Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T10:40:53.937321573Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-29T10:42:16.127702497Z agent:meta log lifecycle — Findings 3 to 6, 8 and 11 fixed (phase file, README rows and prompt-runner configuration table, CONTEXT Run, tools/CLAUDE.md, phase files of P7 to P9), 1 and 12 deferred there, 10 as TICKET-0181; Decision lines written except 2, 7 and 9; CLAUDE.md State and VISION say P6 done; links resolve, lints run
- 2026-12-29T10:42:21.393870022Z r7 agent:meta [in-progress → open] blocker add lifecycle — blocker raised: Three steps only the human can do. (1) Finding 2: run 'mvn verify' once on Windows on the current main (47b9177) and answer with the commit, the exit code, the failures, the test counts of common and doc (649 and 225 on Linux) and any test file 'git status --ignored' shows that the repository lacks. (2) Finding 7: '! dist/bin/at-doc supersede ADR-0011 --revision 4'. (3) Finding 9: '! dist/bin/at-doc supersede PLAN-0003 --revision 4'. Then resolve this Blocker with the Windows result as the answer.
- 2026-12-29T10:50:37.030426065Z r8 agent:meta [open → draft] update content {depends-on} — updated
- 2026-12-29T10:50:40.725702715Z agent:meta log lifecycle — Windows run by the human at 47b9177: red, 1 of 225 tests in doc fails (LifecycleCliTest anAnalysisIsCreatedAndSubmittedWithAtDoc), 7 modules skipped after it; cause: the test relies on T-0013 left in FakeTaskModule by another class, reproduced on Linux with -DreuseForks=false; fix Task T-0137, which this Task now depends on; CLAUDE.md State and VISION set back until the run is green
- 2026-12-29T11:25:02.311106760Z agent:meta log lifecycle — Complete Windows run by the human at 47b9177: 10 failures in 2057 tests (doc 1, facts 1, workspace 1, assembly 7), common 649 and doc 225 as on Linux; three causes, all in T-0137: a test relying on another class, a path compared with '/', and bash resolving to WSL's
- 2026-12-29T11:47:29.050395228Z r9 human:brunko blocker resolve lifecycle — blocker B1 resolved: Windows at 47b9177: red, 10 failures, see T-0137
- 2026-12-29T13:22:02.660141181Z r10 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-29T13:22:14.815279389Z agent:meta log lifecycle — Preflight: nothing found; checked the first Run's work on p6/close-p6 (merged with main), T-0137 done with the Windows run green at 5c0a1da as the result step 4 asks for (T-0137's Preflight Q4), the drafts ADR-0012 and PLAN-0004 of the resolved Blocker, TICKET-0182 for the Status line, and the open tickets
- 2026-12-29T13:22:23.867102542Z r11 agent:meta [in-progress → open] finish lifecycle — finished the Preflight: Preflight found nothing open: steps 1 to 4 are done on p6/close-p6, the Windows run is green and both drafts exist, steps 5 and 6 remain
- 2026-12-29T13:23:10.912329136Z r12 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-29T13:24:05.004677314Z agent:meta log lifecycle — ADR-0012 and PLAN-0004 edited, revised and submitted; tools/CLAUDE.md cites ADR 0012; Decision lines of findings 2, 7 and 9, the Status line, CLAUDE.md State and VISION say P6 is done; the four lints clean, links resolve
- 2026-12-29T13:24:12.789064967Z r13 agent:meta [in-progress → in-review] finish lifecycle — finished: P6 closed: findings 2 to 9 and 11 fixed, 1, 10 and 12 deferred, 13 and 14 accepted; new ticket TICKET-0181 (Run records for the commands of Sets and Loops) for Detail P7; Windows green at 5c0a1da (T-0137). To review beyond the outputs: the drafts ADR-0012 and PLAN-0004, both in review; after the review of this Task approve them with 'at-doc approve ADR-0012 --revision 3' and 'at-doc approve PLAN-0004 --revision 3', which supersedes ADR-0011 and PLAN-0003.; waiting for review
- 2026-12-29T13:26:53.873826073Z r14 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0134
