---
id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
handle: T-0169
type: task
title: Fix the code findings of the P7 review
status: done
revision: 14
created: 2026-12-31T11:38:20.237771478Z
updated: 2026-12-31T12:48:38.249966048Z
author: agent:meta
refs:
  - id: T-01MB46VARQEM8XFZYMB6MPNR62
    rel: depends-on
    handle: T-0167
  - id: REVIEW-01MB4AFG24D1YRJN9R52JHC2HC
    rel: input
    handle: REVIEW-0154
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4KN9YFZT45JVK452R615DA
    rel: input
    handle: REVIEW-0156
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4PZ7B8EGT7D9D0W2TCSRTQ
    rel: input
    handle: REVIEW-0159
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4R9YBXY4QQYP92BBV78GA5
    rel: input
    handle: REVIEW-0160
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4SRVF9CSYNP6EG221CHWZK
    rel: input
    handle: REVIEW-0161
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4WHJW5THYD3A5DBJK5BAY2
    rel: input
    handle: REVIEW-0163
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: REVIEW-01MB4XNZ3GS120BRFJ7JMD1A5Y
    rel: input
    handle: REVIEW-0164
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB4ZSJARM8R763MJ9RVWEQGN
    rel: input
    handle: REVIEW-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB5Y80NMEX583BHRYZMRNJ91
    rel: input
    handle: REVIEW-0166
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: input
    handle: TICKET-0197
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
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: reports
    glob: docs/review-report/REVIEW-{0154,0156,0159,0160,0161,0163,0164,0165,0166}-*.md
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: decided
    glob: roadmap/ticket/TICKET-{0201,0202,0203,0204,0205,0206}-*.md
  - name: review
    id: REVIEW-01MB61CJ6EHSG625D0Y214PZJM
    min-status: draft
outputs:
  - path: tools/prompt-runner/src/main/java/com/gft/tsbo/agenttools/promptrunner/domain/HumanSteps.java
  - path: tools/prompt-runner/src/main/java/com/gft/tsbo/agenttools/promptrunner/usecase/RunLoop.java
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 2
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Fix findings 4 to 8 of the P7 review (input `review`), test-first, as their Decision lines settle; the Review Reports they cite (input `reports`) have the details. T-0168 closes P7 and waits for this Task.

1. **Finding 4, the Stop Summary**: after a stop with the cause `repeated` or `refused`, the printed command names the step's own Task or ticket, so that it shows the right one after `loop --group` too; at the usage limit in Parallel Mode every Run aborted for another reason gets its own step (C1, C2).
2. **Finding 5, three failures of the loop**: an `Error` on the calling thread ends the active Agents and releases their Tasks; an unexpected exception of `next` in `RunLoop.blockers` keeps the Runs, the totals and the Stop Summary; Ctrl-C before the loop has begun ends without an internal error, for `run` too (C3, C4).
3. **Finding 6, the approval by the loop**: the loop adds a line to the Task's History that it gave the approval; the author stays the caller (C5).
4. **Finding 7, tests for four rules**: the exit code 130 of the process itself after SIGINT; `loop --group` with only claimed tickets left (exit 14); a Quality check of a Task without outputs beside other Runs; the order of `at-task ready` with `--format fields:` (C7).
5. **Finding 8, style**: `TaskHistory.LINKED` and the messages of `Transitions.submitReview` cannot drift apart unnoticed; the overlong lines in `StopReason`, `FakeTaskModule` and the contract of `at-task` are wrapped, and, from REVIEW-0166 finding 3, those in the contract of `at-prompt-runner` (C6).

The Clarifications C1 to C7 settle the details. The contract of `at-prompt-runner` describes the new fields `task` or `ticket` of `stopped` and `usage-limit` of `run-ended`, the ends after an `Error` and an early Ctrl-C and the line in the History; `tools/CLAUDE.md` follows.

Out of scope: findings 9 to 14, which T-0168 carries out, and the accepted ones. If the human's `mvn verify` on Windows (finding 2) has reported failures by then, its failures are recorded in this Task's History and belong to its scope.

Tests: each fix of 1 to 3 has a test that fails before it; the tests of 4; the existing tests of the loop stay green, with and without `--parallel`. New tests that send signals are disabled on Windows, as the existing ones are.

## Clarifications

### C1 — 2026-12-31T11:42:19.567664592Z preflight [agent, detailing]

**Question**: How does the Stop Summary learn which Task or ticket a step repeated or refused too often belongs to? [Task]

**Answer**: The data of stopped has task or ticket, the Handle of the step, for the causes repeated and refused, as run-started and run-ended name theirs; HumanSteps prints at-task show or at-roadmap ticket show for it and the step stands under that Handle. The cause error keeps at-prompt-runner next, which tells whether the error is gone.

**Why**: HumanSteps works from the data of the stop alone, and reading the Handle out of the sentence in detail would break when it is reworded. The field only adds to TICKET-0202 item 3, and no later Task builds on it.

### C2 — 2026-12-31T11:42:22.442850048Z preflight [agent, detailing]

**Question**: How does the Stop Summary tell the Runs the usage limit ended from those aborted for another reason? [Task]

**Answer**: run-ended, and so the runs of stopped, has usage-limit: true for a Run the usage or credit limit ended, and nothing otherwise. HumanSteps gives one step for the limit, however many Runs it ended, and every other aborted Run its own step, whichever of them stopped the loop.

**Why**: The reason of the stop tells only about the first aborted Run. Several Runs at the same limit need one action of the human, and a limit reached by a Run beside the one that stopped the loop needs the same one.

### C3 — 2026-12-31T11:42:25.303324412Z preflight [agent, detailing]

**Question**: What does the loop do after an Error on the calling thread? [Task]

**Answer**: It ends the active Agents as Ctrl-C does, waits until their Runs are recorded as aborted and their Tasks released, at no attempt, and then ends as an error: exit 1, the problem with runs and totals, the Stop Summary with the cause error. The Error comes before a stop or an error seen earlier. Without --parallel the Run itself is held on the calling thread: an Error there ends its process and releases its Task or ticket too, and the loop reports it as an aborted Run, as it does today.

**Why**: Nothing guarantees that a loop after an Error, such as no more memory or threads, sees the end of long Runs, unlike after an exception of next, where TICKET-0197 item 12 lets them finish. Interruption already ends them in order, so the port only gets a method to ask for it.

### C4 — 2026-12-31T11:42:28.035337131Z preflight [agent, detailing]

**Question**: How do loop and run end when Ctrl-C comes before their work has begun, the JVM ending already? [Task]

**Answer**: Nothing is started. loop ends as interrupted, with stopped as its last line and no internal error on stderr; run refuses before it reserves a Run, with the problem interrupted and exit 130. The dispatcher in common, whose own shutdown hook fails in the same way for every streaming command, writes stopped (interrupted) too.

**Why**: Once the JVM ends it takes no hook, so nobody waits for the work: a Run started then would leave its Task in progress. Both hooks have to be covered, or the internal error stays for a signal that comes a little earlier.

### C5 — 2026-12-31T11:42:30.745009490Z preflight [agent, detailing]

**Question**: Which line does the loop leave in the History after its approval, and what when it cannot be written? [Task]

**Answer**: After at-task approve it calls at-task log with 'the loop of at-prompt-runner gave this approval', under the author of the call. When the line cannot be written, the approval stands, the event approved is written and the log has a warning.

**Why**: Before the approval the line could be untrue, and an error after it would count as a refused step although the Task is approved.

### C6 — 2026-12-31T11:42:33.422012212Z preflight [agent, detailing]

**Question**: Which lines of the two contracts are overlong? [Task]

**Answer**: Every line above 120 characters in the contracts of at-task and at-prompt-runner is wrapped, one-line descriptions included; their text stays the same but for the line breaks. The other contracts stay as they are. The finding of REVIEW-0166 meant is its finding 3, not 1.

**Why**: 120 is the width the code and the wrapped texts keep. The Task names these two contracts only, and REVIEW-0166 finding 3 names the one-line descriptions of the responses as examples.

### C7 — 2026-12-31T11:42:36.263554364Z preflight [agent, detailing]

**Question**: How does the test of the exit code after SIGINT stay reliable? [Task]

**Answer**: The existing test of the signal runs for SIGTERM (143) and SIGINT (130), reads the exit code of the process, and waits for a file its Agent writes instead of sleeping. It is disabled on Windows, and SIGINT is skipped where the build itself runs with SIGINT ignored, which child processes inherit.

**Why**: A shell without job control starts a background build with SIGINT ignored, and the JVM then leaves it so: the test would hang there without a fault of the loop.

## History

- 2026-12-31T11:38:20.189065169Z r1 agent:meta create content — created
- 2026-12-31T11:41:21.159756264Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T11:42:02.829499704Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-31T11:42:19.567664592Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T11:42:22.442850048Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T11:42:25.303324412Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T11:42:28.035337131Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T11:42:30.745009490Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T11:42:33.422012212Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-31T11:42:36.263554364Z agent:coder log lifecycle — decision C7 [agent, detailing]
- 2026-12-31T11:42:40.093683289Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled seven open points (C1 to C7), corrected the finding of REVIEW-0166 meant and added the contract of at-prompt-runner to the outputs.; waiting for approval
- 2026-12-31T11:42:49.593293154Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T11:42:58.233769966Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T11:47:34.543891372Z agent:coder log lifecycle — Tests for findings 4 to 7 written and seen failing for the fixes of 1 to 3; the fixes of findings 4 to 6, the constants of review submit and the wrapped javadoc are in.
- 2026-12-31T11:55:23.152327745Z agent:coder log lifecycle — Findings 4 to 8 are done, the contracts and tools/CLAUDE.md follow; the new concurrent and signal tests passed six times in a row, and Ctrl-C at 14 instants of the loop's start and 12 of run's left no internal error and no Task in progress. The full build follows.
- 2026-12-31T12:00:09.348820008Z agent:coder log lifecycle — Full mvn verify green: 2581 tests, 0 failures, 0 errors, 1 skipped (Windows only), 4:33 min.
- 2026-12-31T12:00:14.337839161Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Findings 4 to 8 of the P7 review are fixed with tests, the full build is green; a reviewer should also look at Cli.stream in common (a stream that begins when the JVM is ending), at JdkProcessLauncher, RunTask and RunTicket (an Error or an early Ctrl-C) and at the two contracts, whose lines are wrapped without a change of text beyond the loop's new fields and ends.; waiting for review
- 2026-12-31T12:10:09.442699323Z r8 agent:reviewer [in-review → open] review submit lifecycle — changes requested in REVIEW-0167
- 2026-12-31T12:10:48.639576569Z r9 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T12:16:34.933455205Z agent:coder log lifecycle — Rework after REVIEW-0167: LoopTest passes no JSON and no line break through a launcher any more; the test of the Error fails within 3 s without interruption.request() (seen, restored). Checking all tests changed since main with CRLF sources, a German locale and Windows argument splitting in a scratch copy.
- 2026-12-31T12:24:29.091469232Z agent:coder log lifecycle — Full mvn verify green: 2581 tests, 0 failures, 0 errors, 1 skipped (Windows only), 5:03 min.
- 2026-12-31T12:24:33.694542022Z r10 agent:coder [in-progress → in-review] finish lifecycle — finished: Both errors of REVIEW-0167 are settled in the tests alone: (1) LoopTest passes the description with --description and the question with the line break from a bash script, so no quotes or line breaks go through a .cmd launcher; (2) the test of the Error waits 3 s at most and asserts the reason interrupted of both Runs, and was seen failing without interruption.request() in RunLoop.broken, since restored. The search of all tests changed since main, by reading and by a full build of a scratch copy with Windows argument splitting, CRLF sources and a German locale (on Linux, not on Windows), found two more, both fixed: StopSummaryTest depended on the line ends of the checkout, and the deleting thread in NioTextFilesTest#aSearchLeavesOutWhatIsDeletedMeanwhile gave up when Windows refuses a delete. Open until the build runs on Windows: if that test still fails there, in NioTextFiles.glob, it is the product that does not leave out a directory deleted meanwhile, since glob goes on only after NoSuchFileException. A reviewer should also look at these two tests; waiting for review
- 2026-12-31T12:32:43.759642660Z r11 agent:reviewer [in-review → open] review submit lifecycle — changes requested in REVIEW-0168
- 2026-12-31T12:33:28.269354649Z r12 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T12:37:02.222783898Z agent:coder log lifecycle — Rework after REVIEW-0168: StubAgent starts a command given as a path (Windows or POSIX form, told by its text before any Path.of) as it is; StubAgentTest failed on Linux for all 8 paths before it. The way of the four tests on Windows is traced; the full build follows.
- 2026-12-31T12:42:07.470918336Z agent:coder log lifecycle — Full mvn verify green: 2592 tests, 0 failures, 0 errors, 1 skipped (Windows only), 4:51 min.
- 2026-12-31T12:42:12.064289081Z r13 agent:coder [in-progress → in-review] finish lifecycle — finished: Finding 1 of REVIEW-0168 is settled: StubAgent starts a command given as a path as it is, told by its text, and looks only bare names up in bin/; StubAgentTest fails on Linux without it. Traced by reading, not run on Windows, with nothing else to fix found: (a) LoopTest, LoopParallelTest and RunReviewTest: Bash.required() gives a full path never of WSL, Gson escapes its backslashes in the script, and the script file is passed as C:/..., the form of LauncherArgumentsTest; (b) commands the stub calls go to the .cmd launcher, without quotes, line breaks or percent signs in any argument, as in RunTaskTest; at-* inside a bash script are the sh launchers, found on the PATH as in RunCommandTest; (c) the variables of a Run are passed as in RunCommandTest; (d) the stub closes the stdin of a command and waits for it, the only Agent ended by force there is a sleeping stub as in RunTaskTest, the signal tests are disabled on Windows, and no test keeps a file open when @TempDir is cleaned; (e) StopSummaryTest starts no process and depends only on the line ends, which it evens out. Only the Windows run can show: several launchers and the loop reading and replacing the same files at once in LoopParallelTest (a replace is retried for about 0.9 s, a refused read is not), compgen and the waiting loops in Git Bash and their speed, and NioTextFiles.glob beside a delete (REVIEW-0168 finding 3, left as it is). A build started from PowerShell or cmd, where the variable is Path, may get PATH twice in the tests, as RunCommandTest does already. A reviewer should look at StubAgent.launcher and StubAgentTest; waiting for review
- 2026-12-31T12:48:38.247530830Z r14 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0169
