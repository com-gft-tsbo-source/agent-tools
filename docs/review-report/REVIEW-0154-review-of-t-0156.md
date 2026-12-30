---
id: REVIEW-01MB4AFG24D1YRJN9R52JHC2HC
handle: REVIEW-0154
type: review-report
title: Review of T-0156
status: review
revision: 3
content-revision: 2
created: 2026-12-30T20:32:46.664739650Z
updated: 2026-12-30T20:33:01.520713287Z
author: agent:reviewer
refs:
  - id: T-01MB46T0Q6F4SRS7Y4T98ST8C8
    rel: reviews
    handle: T-0156
    revision: 8
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-30T20:33:01.520437268Z
  revision: 3
---
# Review of T-0156

## Summary

Checked the uncommitted changes against the description, the working rules of P7, TICKET-0196, TICKET-0065 and the Clarifications C1 to C5: a Review Report linked by `at-task review submit` no longer counts as open in `at-review create`, in `at-doc`'s writes and in `lint`; an unlinked one counts as before. Both outputs, the help texts, `architecture/README.md` and `tools/CLAUDE.md` describe the new rule.

Tests run: the full `mvn verify` (exit 0; 2308 tests, no failure or error, 1 skipped), which includes the three cases the description names (`ReviewExecutableCliTest`, `ReviewCliTest`, `ReviewPromptCliTest`); `at-template lint --dir prompts`, `at-doc lint`, `at-task lint` and `at-roadmap lint` without errors or warnings; `at-task review list` by hand with `--format md`, for a Task with a linked report, one without and an unknown one (exit 3).

Verdict: approved.

## Findings

None of these needs rework.

1. **`at-task` does change**, against the description's "`at-task` itself does not change": it has the new leaf operation `review list` (`tools/task/src/main/resources/openapi.yaml`, `GET /tasks/{task}/reviews`). C4 records and justifies it: `at-task show` reads Documents through `at-doc`, so `at-doc lint` calling it is a refused call cycle. It contradicts no decision ticket, only reads, and calls no Tool. The human should know of the added command.
2. **Stale-pin warning** (C5): an Agent's linked report left in `review` gets a stale-pin warning in `lint` once the Task moves on, as before; it fails nothing.
3. **Coupled texts**: `TaskHistory.LINKED` (`tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskHistory.java`) repeats as a pattern the three messages `Transitions.submitReview` writes. A reworded message would silently make its reports count as open again; the tests cover "approved by an Agent" and "changes requested", not the final "approved". Shared constants would be safer.
4. **Style**: the first changed javadoc line of `tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/FakeTaskModule.java` (line 21) is 143 characters long and should be wrapped.

## Requested changes

None.

## History

- 2026-12-30T20:32:46.603921299Z r1 agent:reviewer create content — created
- 2026-12-30T20:33:00.119714855Z r2 agent:reviewer revise content — revised
- 2026-12-30T20:33:01.520713287Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
