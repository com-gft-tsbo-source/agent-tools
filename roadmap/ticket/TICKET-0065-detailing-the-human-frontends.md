---
id: TICKET-01M8EGSPYG025136B6ST4NT1RJ
handle: TICKET-0065
type: ticket
title: Detailing the human Frontends
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: depends-on
    handle: TICKET-0053
  - id: TICKET-01M8EGSPYCSMXNK9659EFV1JZS
    rel: depends-on
    handle: TICKET-0054
  - id: TICKET-01M8EGSPYCSMXNK9659EFV1JZS
    rel: amends
    handle: TICKET-0054
kind: grilling
gist: one "does not cover" refusal form, built on `Scope`, on every path of a Frontend,
  naming only the owning Executable for other Tools' types; `at-doc create --type
  review-report` is generic and `at-doc submit` does not link; the lint error marks
  the newer open report (`created`, then Handle), `at-review create` keeps its exit
  4; `x-agent` removed from the Frontends without a contract check; the generic Review
  Report flow is documented with P3's first Agent reviewer.
resolved: 2026-11-27T12:48:31.617150900Z
---
# Detailing the human Frontends

## Question

Detailing T-0027. [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) settles that `at-doc` writes every type of the doc store and that `at-spec` and `at-review` become Frontends without Agent Commands, and gives the refusal wording for one case (`submit`). Open: the wording on the other paths (create, import, show, `list --type`, lint) and for types another Tool owns; what `at-doc create --type review-report` does without `--task` and `--verdict`; how "newer" is decided in the lint rule "one open Review Report per Task", its message, and whether `at-review create` keeps its own refusal; whether the contract enforces "no Agent Commands on a Frontend"; whether `at-doc submit` links a Review Report to its Task; where an Agent learns the generic Review Report flow; and which tests change.

## Resolution

> Amended while building T-0027 (decided by the human on 2026-11-19): in item 4, the Review Reports of one `supersedes` chain count as one, so a successor never collides with a report it supersedes, directly or further back. Taken literally, the rule refused the approve of a successor to a report in review, and no path was left.

Grilled with the human on 2026-11-19. Amends [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) (items 3 and 4: wording and lint details). No new term, no ADR.

1. **One refusal form on every path**: the write commands (revise, submit, approve, rework, supersede, reanchor), create, import, show, `list --type` and lint of a Frontend all refuse a type outside its subset in the form of 054 item 3, built by one helper on `Scope` so the paths cannot drift: `SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc submit SPEC-0001.`; for create `at-review does not cover spec. Use at-spec create, or at-doc create --type spec.`; for import, per refused file, `use at-spec import or at-doc import`. A type no Frontend covers names `at-doc` alone. All exit 2.
2. **Types other Tools own**: a Frontend refuses them in the same form, naming only the owning Executable, as `at-doc` does: `T-0003 is a task, which at-spec does not cover. at-task writes it.`
3. **`at-doc create --type review-report`** is generic: the house skeleton of the type, refs through `--ref reviews=<Task>`, no check that the Task is in review, no `--task` or `--verdict` (they stay `at-review` vocabulary). A missing or wrong `reviews` ref and a second open report surface as lint errors, which refuse `submit`.
4. **The lint rule "one open Review Report per Task"**: of two Review Reports in `draft` or `review` with a `reviews` ref to the same Task, the newer gets the error: the later `created`, on a tie the higher Handle number. The older stays clean. Message: `REVIEW-0023: T-0027 already has the open Review Report REVIEW-0021 (review); a Task has one open Review Report.` Approved and superseded reports do not count. `at-review create` keeps its earlier refusal (exit 4) as a convenience; `at-doc create` does not check.
5. **Agent Commands**: the eleven `x-agent` marks on `at-spec` and `at-review` operations are removed. No contract check enforces it ([Specialised Executables for Agents](TICKET-0056-specialised-executables-for-agents.md) may reverse the decision); a test asserts that neither Frontend exposes an Agent Command.
6. **Linking**: `at-doc submit` of a Review Report only moves it from `draft` to `review`, as for every type; it does not call `at-task`. The Agent then runs `at-task review submit`, whose hint for a draft names `at-doc submit <R> --revision <n>` (054 item 5). `at-review submit` keeps its own check of exactly one `reviews` ref, since it needs the Task to link.
7. **Where Agents learn it**: ADRs in `architecture/CLAUDE.md` (054 item 6). The generic Review Report flow is written down with the first Task in which an Agent reviews (P3 Quality check); until then the descriptions of `at-doc`'s operations suffice.
8. **Cleanups that come along**: the `info` text and the operation descriptions of the doc Tool's contract that speak of "at-doc's types" and hints to `at-spec`; the doc module notes in `tools/CLAUDE.md` (`Scope` lives in `doc.domain`, not `common.domain.filter`, and no longer has an owner per stored type); the description in `tools/doc/pom.xml` (names `at-review` too); the leftover Javadoc above `Checks.reviewedTask`.
9. **Building it**: T-0027, detailed with these items; tests that assert the old ownership are rewritten, not kept beside the new ones.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/065-detailing-the-human-frontends.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
