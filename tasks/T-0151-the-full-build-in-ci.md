---
id: T-01MB1SP1F40846T2ETN6YKYZDT
handle: T-0151
type: task
title: The full build in CI
status: done
revision: 9
created: 2026-12-29T21:00:46.441830497Z
updated: 2026-12-29T21:28:37.430538756Z
author: agent:meta
refs:
  - id: T-01MB1PMQDNV3HF9HXTXHEN3A7B
    rel: depends-on
    handle: T-0150
  - id: TICKET-01MB1SNWSJZB8N0S5SEVV2EE6Q
    rel: input
    handle: TICKET-0194
    via:
      - glob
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
  - name: rules
    glob: roadmap/ticket/TICKET-0194-*.md
outputs:
  - path: .github/workflows/verify.yml
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 145.5
preflight-validation:
  revision: 5
  policy: v2
---
Run the full `mvn verify` in CI on every PR and on `main`, and put the rules that rely on it in force. The rules are [Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md) (input `rules`), items 2 to 4.

- **The workflow** `.github/workflows/verify.yml`: GitHub Actions on Linux, Java 21, the full `mvn verify` on each PR to `main` and each push to `main`, read-only permissions, the Maven repository cached. A failing build keeps the surefire reports as an artifact. The Whitelist check of the build stays in force. No secret is needed. It uses only GitHub's own actions, by major tag; a new push cancels the older run of the same PR, never a run on `main`; the time limit is 45 minutes.
- **The rules**: items 2 and 3 go into `tools/CLAUDE.md` beside item 1, which is there already, and into the working rules of the Group `p6b` (`at-task group update`), whose "green before you start" they replace.

Outside its scope: Windows, a faster build (the next Task), and the repository settings. Making the check required for a merge is the human's step: name it in the finish summary.

Tests: no Java test.

- Before the start, one full local `mvn verify`. At the end, the green CI run on the last commit of the branch replaces the second local one; if code had to change, the full local build runs again too.
- The workflow has run green on this Task's branch: commit, push and open a **draft** PR before `finish`, an exception from the Group's rule for this Task only. The human has agreed to this push. The PR is marked ready only when the human has reviewed the Task and asks for it.
- A PR with a failing test must show red, with the surefire reports attached: on the throwaway branch `p6b/ci-red` with a draft PR of its own to `main`, never on the Task's branch, since even a reverted commit would reach `main` with the merge commit. Then close that PR and delete the branch, and link the run in the finish summary.

## Clarifications

### C1 — 2026-12-29T21:08:48.466379416Z preflight [agent, grilling]

**Question**: How does the green CI run on the Task's branch come about, when the Group's rule opens the PR only after the review? [Task]

**Answer**: Commit, push and open a draft PR before finish, as an exception for this Task only; the PR is marked ready when the human asks. This covers the first push.

**Why**: The workflow only starts on a PR to main or a push to main; a trigger on p6b/** would go beyond TICKET-0194 and build each PR commit twice.

### C2 — 2026-12-29T21:08:51.252246730Z preflight [agent, grilling]

**Question**: Where is the failing test shown? [Task]

**Answer**: On a throwaway branch p6b/ci-red with its own draft PR to main; once CI is red with the surefire reports attached, the PR is closed and the branch deleted. The finish summary links the run.

**Why**: On the Task's own branch even a reverted commit would reach main with the merge commit.

### C3 — 2026-12-29T21:08:53.857312088Z preflight [agent, grilling]

**Question**: Action versions, overlapping runs and time limit of the workflow? [Task]

**Answer**: Major tags of GitHub's own actions only; a new push cancels the older run of the same PR, never a run on main; time limit 45 minutes.

**Why**: The token is read-only and there are no secrets; rule 2 of TICKET-0194 needs a result for each commit on main.

### C4 — 2026-12-29T21:08:56.586027642Z preflight [agent, grilling]

**Question**: Which full builds does this Task itself need? [Task]

**Answer**: One full local mvn verify before the start; at the end the green CI run on the last commit replaces the second local one. If code has to change, the full local build runs again too.

**Why**: The new rules are in force only once CI exists, and the Task changes no Java code unless a test fails only on the CI machine.

## History

- 2026-12-29T21:00:46.382898623Z r1 agent:meta create content — created
- 2026-12-29T21:01:07.667225358Z r2 agent:meta move lifecycle — moved before T-0146
- 2026-12-29T21:06:21.249125367Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T21:08:48.466379416Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-29T21:08:51.252246730Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-29T21:08:53.857312088Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-29T21:08:56.586027642Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-29T21:08:59.873356180Z r4 agent:coder refine content {description} — refined
- 2026-12-29T21:09:03.510457583Z r5 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled four points with the human (draft PR before the review, the red run on a throwaway branch, details of the workflow, the full builds) and wrote them into the description; waiting for approval
- 2026-12-29T21:11:32.817414916Z r6 human [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T21:18:57.209816495Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T21:18:58.894238162Z agent:coder log lifecycle — Before the start: main (a8a0b97) green in a scratch clone, every module's verify, run in three parallel parts; 2263 tests, 1 skipped
- 2026-12-29T21:19:14.303618490Z agent:coder log lifecycle — Wrote the workflow and put items 2 and 3 of TICKET-0194 into tools/CLAUDE.md and the working rules of p6b
- 2026-12-29T21:21:10.969080604Z agent:coder log lifecycle — Shown red: PR #270 (p6b/ci-red, a failing test), run https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52616209071, surefire reports attached; PR closed, branch deleted
- 2026-12-29T21:26:13.750425548Z agent:coder log lifecycle — Shown green: draft PR #269, commit f82b3d2, run https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52616192531, 2263 tests, 1 skipped, 5m46s
- 2026-12-29T21:26:17.680307434Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: CI runs the full mvn verify on every PR to main and every commit of main, and the rules that rely on it are in tools/CLAUDE.md and the working rules of p6b (also look at tasks/G-0009). Green in 5m46s on draft PR #269 (https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52616192531), red on the closed throwaway PR #270 (https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52616209071). Not shown yet: a run on main, which starts with the merge. Left to the human: make the check 'verify' required for a merge to main in the repository settings.; waiting for review
- 2026-12-29T21:28:37.429891829Z r9 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0144
