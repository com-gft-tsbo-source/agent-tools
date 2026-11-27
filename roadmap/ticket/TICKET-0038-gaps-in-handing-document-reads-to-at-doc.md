---
id: TICKET-01M8EGSPY9DJ5T1HBEJ1P72W3C
handle: TICKET-0038
type: ticket
title: Gaps in handing Document reads to at-doc
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: depends-on
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: amends
    handle: TICKET-0035
kind: grilling
gist: the one `find` also returns `created` and `kind`; `finish` checks a Finding's
  expected `kind` itself and lint the rest; `start` records the `enrich` revision
  in the Run; the Brief is looked up only when a template uses `vars`; the child `at-doc`
  sees only the `Environment` port's variables; exit 2–5 and 14 pass through.
resolved: 2026-11-27T12:48:31.609978200Z
---
# Gaps in handing Document reads to at-doc

## Question

Checking [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) against the code before T-0006 started left open or contradicted:

- Item 7 picks the Brief with the newest `created`, but item 2's `--fields` do not return `created`.
- Item 4 lets `at-doc lint` replace `at-task`'s own kind check. `lint` checks a Finding against the schema of its own `kind`, but not that this `kind` is the one the Task's output expects.
- `checkEnriched` takes the old revision by parsing the `enrich` snapshot in `runs/<key>/before/`, which item 5 forbids.
- Every render looks up the Brief's `vars`, so nearly every `at-task` command (`list`, `show`, `next`, `lint`, `create`, `update`, and `at-template render --task`) would start an `at-doc` JVM, against item 2's "an invocation that needs no Document starts no `at-doc`".
- Item 3 forwards the `AGENT_TOOLS_*` variables, but leaves open whether the child also inherits the OS environment (a developer's own `AGENT_TOOLS_*` would leak into tests), which `user.home` its config comes from, and whether the parent's `--config` reaches it.
- Which JVM arguments the child gets: `-Dagent-tools.home` is missing in an IDE run, and the launchers also set the UTF-8 encodings of stdout and stderr.
- Item 6 passes on only exit 2–5; exit 14 (busy) becomes exit 1.
- `at-template`'s tests render Tasks through `at-task` and would start an `at-doc` child whose class path lacks the doc module.

## Resolution

> Amended by [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md): no child process, so no rules on its environment and JVM arguments; `at-doc` runs with the caller's Workspace, environment and `--config` and its own configuration; its exit codes are kept as they are.

> Amended by [Refinements to handing Document reads to at-doc](TICKET-0039-refinements-to-handing-document-reads-to.md): the `enrich` revision goes to a new Task field `enriched`, and the snapshot is no longer read; the lazy Brief is a layered `vars` map in `at-task`, the engine stays unchanged, and a Prompt render always fetches the Brief; the parent's `--config` reaches the child through `InvocationContext.configFile()`.

Proposed by the agent, decided by the human before T-0006 started. Amends [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) (items 2, 3, 4, 5, 6 and 9). No new term, no ADR.

1. **Fields**: the one `find` asks for `--fields refs,revision,author,created,vars,verdict,kind` over the statuses `draft`, `review`, `approved` and `superseded` (each as `--status`).
2. **Expected kind**: `finish` compares each Finding's `kind` from `find` with the `kind` the Task's output expects; a mismatch is a Failed Run. `at-doc lint` checks the rest of the Finding.
3. **Enrich revision**: `start` records the revision `find` returns for each `enrich` output in the Run's record in the Task; `checkEnriched` reads it from there. The snapshot is only compared as bytes, never parsed.
4. **Lazy Brief**: the Brief is looked up only when a template uses `vars`, through a value the template engine evaluates on first use. A render that does not touch `vars` starts no `at-doc`. If the engine cannot evaluate a value lazily yet, T-0006 adds that to it.
5. **Child environment**: the child's environment is cleared and filled with all variables of the `Environment` port, so tests see `FakeEnvironment` and nothing of the developer's shell. It gets `-Duser.home` from the `Environment` port, and a `--config` the parent was called with is passed on. `approved.by` is therefore the same author as the parent's.
6. **JVM arguments**: `-Dagent-tools.home` only when the installation is known, always `-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`, nothing else (no `AGENT_TOOLS_JAVA_OPTS`, none of the parent's other JVM arguments, so no clashing debug ports).
7. **Exit codes**: exit 2–5 and 14 are passed on with the same code; every other failure, including 130, is exit 1 with the child's problem in the detail.
8. **at-template**: `tools/template` takes `doc` as a test dependency like `tools/task`, so a Task Prompt that uses `vars` can be rendered in its tests.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/038-at-doc-handover-gaps.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
