---
id: REVIEW-01MB4XNZ3GS120BRFJ7JMD1A5Y
handle: REVIEW-0164
type: review-report
title: Review of T-0165
status: review
revision: 3
content-revision: 2
created: 2026-12-31T02:08:21.620611354Z
updated: 2026-12-31T02:08:34.563052497Z
author: agent:reviewer
refs:
  - id: T-01MB46V3P2ABQQWSDW0P9H0QGW
    rel: reviews
    handle: T-0165
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T02:08:34.562730849Z
  revision: 3
---
# Review of T-0165

## Summary

Checked: the whole uncommitted change (code, contract, both documentation rows, TICKET-0206, tests) against the description, C1 to C5, TICKET-0197 items 11 and 13, TICKET-0184 items 10 and 11, TICKET-0190, TICKET-0200 and TICKET-0013 item 8. Full `mvn verify`: green, 2524 tests, 0 failures, 1 skipped. In a scratch Workspace with the built `at-task`: `ready` with `--format md` and `fields:`, `--group`, and a Task without outputs left out, returned alone, and running while another Group asks (exit 10, kind `waiting`; exit 14 without `--group`). Verdict: approved, the work does what the Task asks for.

## Findings

None of these blocks the approval.

1. Minor, `ReadyCliTest.theOtherFormatsKeepTheOrder`: the description names a test with `fields:`; the test uses `print:` instead. Both formats read the same list of objects, and `fields:` gave the right order when run by hand, so only the literal test is missing.
2. Note, removed test `NextForAGroupCliTest.readyStillListsThemAsWaiting`: it asserted that `ready` lists an Agent's review as waiting, which TICKET-0197 item 11 reverses. What is still wanted, that the human's approvals and reviews stay in `waiting-for-human`, is covered by `ReadyCliTest.theHumansStayWithTheHuman`. No behaviour lost its test.
3. Note, `ReviewClaimCliTest.aReadyTaskWithTheSameOutputWaits`: its free Task now declares an output of its own, since without one it is rightly held back beside the claimed review. The test still checks the overlap; the new rule has `ReadyCliTest.waitsForADueAndForAClaimedReview`.
4. Note for T-0166, `Transitions.ready`: a Task without declared outputs is skipped while anything runs or stands before it, so a loop that fills each free place at once runs it only after the other work that is ready, whatever its Planned Order. This is C1 as decided. The delay is bounded, since the Task List is finite and the Task is returned once nothing else runs or is due before it. It blocks others only while it is the first due Run or is running, and an expired Lease ends that.
5. Note, Quality check of a Task without outputs: C1 says it follows the ordinary rules, and `runsAlone` looks at the Stage `execute` only, but no test covers it. The description does not ask for one.
6. Note, `ready` does not check the Preflight Pin, as before this Task: `start` may still refuse a returned Task or send it to its Preflight, which T-0166 has to handle.

## Requested changes

None.

## History

- 2026-12-31T02:08:21.568229702Z r1 agent:reviewer create content — created
- 2026-12-31T02:08:33.065765133Z r2 agent:reviewer revise content — revised
- 2026-12-31T02:08:34.563052497Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
