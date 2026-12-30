---
id: REVIEW-01MB4P2EV2P7QC3BAJP6YMSXBH
handle: REVIEW-0158
type: review-report
title: Review of T-0160
status: review
revision: 3
content-revision: 2
created: 2026-12-30T23:55:22.341996726Z
updated: 2026-12-30T23:55:37.389355643Z
author: agent:reviewer
refs:
  - id: T-01MB46TENR1714AQ7XKE6BTCH1
    rel: reviews
    handle: T-0160
    revision: 9
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-30T23:55:37.389030698Z
  revision: 3
---
# Review of T-0160

## Summary

Approved: `at-task review claim` and everything around it do what the description, C1 to C6, TICKET-0200 and TICKET-0197 items 3 and 13 ask for.

Checked: the whole uncommitted change, untracked files included, against the description and the inputs. The description changed in the Preflight still holds everything the committed one asked for (claim, Run and Lease, ends, attempts, expired Lease, `next`, overlap, all the tests); only the sentence that left the command's name to the Preflight is replaced, by the reference to TICKET-0200. The refine with the wrong description left nothing behind.

Tests: a full `mvn verify` is green (2371 tests, 0 failures, 0 errors, 1 skipped), among them `ReviewClaimCliTest` and `InputsAtStartCliTest`. In a scratch Workspace with the built launchers: claim with `--format md`, `next` busy (exit 14), `start` and `finish` on a claimed Task refused (exit 5), `review submit --run` and `common.run` of another Run refused (exit 4), the holder's submit ending the claim, `redo --group --dry-run` releasing it, `lint` clean, the help text.

## Findings

None needs a change in this Task.

1. Low, `tools/task/src/test/java/com/gft/tsbo/agenttools/task/ReviewClaimCliTest.java`, `ItsEnd`: every submit goes through `at-review submit` with `common.run`; the flag `--run` of `at-task review submit` itself has no test. It works, tried by hand.
2. Note for T-0161, `Transitions.claimReview`: the claim raises the Task's revision, and `review submit` refuses a Review Report whose `reviews` Pin is an older one. The review Prompt therefore has to be rendered after the claim.

## Requested changes

None.

## History

- 2026-12-30T23:55:22.295042019Z r1 agent:reviewer create content — created
- 2026-12-30T23:55:35.994819290Z r2 agent:reviewer revise content — revised
- 2026-12-30T23:55:37.389355643Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
