---
id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
handle: TICKET-0035
type: ticket
title: Handing at-task's Document reads to at-doc
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY947ZKBA1TSK9WTBGP
    rel: depends-on
    handle: TICKET-0034
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: amends
    handle: TICKET-0019
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
kind: grilling
gist: the port `Documents` in `at-task` runs one lazy `at-doc find` per invocation
  (filtered in `at-task`) and `show` for bodies, as a child `java` process started
  through `tools/common`; `finish` lints the Run's Findings with `at-doc lint`, approves
  them with `at-doc approve` and writes the Task last; `at-doc` failures keep their
  exit code.
resolved: 2026-11-27T12:48:31.607972500Z
---
# Handing at-task's Document reads to at-doc

## Question

[Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (item 11) gives `at-task` a port `Documents` whose adapter runs `at-doc` (`find`, `show`, `approve`) as a child process. Detailing T-0006 against the code left open:

- `at-task` reads `docs/` in ten places, not only for `find`, `show` and `approve`: the approved Brief's `vars` in every render, input Documents with their body, Loop outputs (`derives-from` a Loop instance), readiness (`min-status`), `enrich` targets (status, snapshot, revision), the outputs `finish` checks, and the Review Report in `review submit`. Every `at-doc` call starts a JVM. How does the port query?
- `at-doc find --ref-to` resolves only Documents of the doc store, so a Task Handle gives exit 3.
- How is `at-doc` started: through its launcher or directly?
- `finish` checks each Finding's kind itself, changes the Task, then sets `status: approved` through `DocumentStore`, without the `approved` record and without lint. `at-doc approve` needs `--revision` and refuses on lint errors. In which order, and who is the approver?
- `start` copies an `enrich` output's raw text to `runs/<key>/before/`, `finish` compares a Finding's mtime with `started`. Is that still allowed?
- How are failures of the child process reported, and how is all of this tested?

## Resolution

> Amended by [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md): `at-task` calls `at-doc` in the same JVM through `InvocationContext.call` ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)), not as a child process; one `find` per invocation stays; a failure of `at-doc` keeps its exit code, every other exception is exit 1.

> Amended by [Gaps in handing Document reads to at-doc](TICKET-0038-gaps-in-handing-document-reads-to-at-doc.md): `find` also returns `created` and `kind`; `finish` compares each Finding's `kind` with the expected one itself; `start` records the `enrich` revision in the Run instead of parsing the snapshot; the Brief is looked up only when a template uses `vars`; the child gets only the `Environment` port's variables, its `user.home` and the parent's `--config`, plus the UTF-8 encodings; exit 14 is passed on too; `tools/template` takes `doc` as a test dependency.

> Amended by [Refinements to handing Document reads to at-doc](TICKET-0039-refinements-to-handing-document-reads-to.md): the port also offers `lint`, and `lint`'s exit 5 is a result; lint errors become ordinary violations; every Finding that counts for an output is linted, only those not yet approved are approved; `at-task` no longer reads the `enrich` snapshot back.

Proposed by the agent, decided by the human before T-0006 started. Amends [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (item 11) and [Structured Findings](TICKET-0019-structured-findings.md) (item 4). No new term, no ADR.

1. **Port**: `Documents` in `at-task` offers domain methods: the Brief's `vars`, one entry by Document ID or Handle, the Documents that `derives-from` a given id, a full read (frontmatter and body), and `approve(id, revision)`. No `at-doc` argument reaches the use cases. Every read of `docs/` in `at-task` goes through it.
2. **One lazy `find` per invocation**: the first time a use case needs an entry, the adapter runs `at-doc find` once, over every status, with `--fields refs,revision,author,vars,verdict`, and keeps the result for the rest of the invocation. `at-task` filters it itself, including `derives-from`. An invocation that needs no Document starts no `at-doc`. `show` is called only for a body or a Finding's full frontmatter. `at-doc` is not changed.
3. **Starting `at-doc`**: as a child `java` process of the running JVM's executable, with its `java.class.path`, `-Dagent-tools.home` and `Launcher at-doc …`, not through the shell launcher (no `cmd` quoting, works in tests). It always passes `--workspace` and forwards the `AGENT_TOOLS_*` variables from the `Environment` port. The general mechanism (starting another Executable, reading its JSON and its problem, mapping its exit code) lives in `tools/common`, so later Tools reuse it; `tools/CLAUDE.md` describes how one Tool calls another.
4. **Findings in `finish`**: `at-doc lint <Handles>` on the Run's Findings replaces `at-task`'s own kind check, as part of the output checks. Errors are a Failed Run, and the lint issues go to the next attempt's "previous attempt" section. Then `finish` approves each Finding with `at-doc approve --revision n`, and writes the Task last. If an approve still fails, `finish` ends with `at-doc`'s error and the Task stays `in-progress`; a repeated `finish` accepts Findings already approved. `approved.by` is the caller's author (the child inherits it), not a Tool name.
5. **Files at paths from `at-doc`**: `at-task` may read the bytes and the mtime of a file whose path `at-doc` returned (the `enrich` snapshot, a Finding's mtime). It never parses it as a Document or scans `docs/`. The `TypeRegistry` (Finding Kinds in `create`/`update`) stays local: it reads Document Types, not Documents.
6. **Failures**: exit 2–5 of `at-doc` are passed on with the same exit code, the detail naming the call and carrying `at-doc`'s problem. A child that cannot start or whose output cannot be read is exit 1. No timeout, no new config.
7. **Brief**: the `vars` come from the approved `brief` with the newest `created`, independent of the order `find` returns.
8. **`DocumentStore`**: its mode without an index (`indexName = null`), used only for `at-task`'s reads of `docs/`, is removed.
9. **Tests**: `tools/task` takes `doc` as a test dependency, so the CLI tests run the real `at-doc` as a child process through CliHarness. The fixtures are made lint-clean; one test shows an `at-doc` failure passed through (e.g. exit 4 from `approve`).
10. **Not in T-0006**: refusing a draft Review Report in `review submit` stays with T-0015 ([Submitting a Review Report](TICKET-0030-submitting-a-review-report.md)); T-0006 only moves its reads to the port.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
