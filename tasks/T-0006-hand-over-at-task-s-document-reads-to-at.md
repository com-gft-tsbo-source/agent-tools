---
id: T-01M75EDCE4NE9V01FH8R9DRF5S
handle: T-0006
type: task
title: Hand over at-task's Document reads to at-doc
status: open
revision: 6
created: 2026-11-11T13:57:58.872773500Z
updated: 2026-11-13T11:30:22.566399900Z
author: agent:meta
refs:
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
template: work-on-task
outputs:
  - glob: tools/task/**
  - glob: tools/common/**
  - glob: tools/CLAUDE.md
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: store
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: findings
    glob: architecture/roadmap/tickets/019-structured-findings.md
  - name: written-state
    glob: architecture/roadmap/tickets/034-supersede-chains-and-written-state.md
  - name: review-report
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
  - name: tools-guide
    glob: tools/CLAUDE.md
---
at-task stops reading docs/ through DocumentStore. A port Documents in at-task, whose adapter runs at-doc as a child process, takes over every read of Documents and the approval of Findings. The decisions are in 'Handing at-task's Document reads to at-doc' (input decision); read it first, together with phase-2 deliverable 6.

## Scope

1. Port Documents (task/port) with domain methods: the approved Brief's vars, one entry by Document ID or Handle (id, handle, type, title, status, path, refs, revision, author, verdict), the Documents that derive-from a given id, a full read (frontmatter and body) and approve(id, revision). No at-doc argument reaches the use cases.
2. Move every read of TaskListContext.documents to the port: TaskListContext.renderer (Brief vars: the approved brief with the newest created), inputData, outputsOf, Readiness.unsatisfied, Planning.checkEnrichTarget, Transitions.snapshotEnriched, checkOutput, checkEnriched, finish and submitReview. The TypeRegistry (Finding Kinds in Planning) stays local.
3. The adapter runs at-doc find once per at-task invocation, lazily on the first access, over every status (--status repeated, superseded included) with --fields refs,revision,author,vars,verdict, and keeps the result for the invocation; it filters derives-from itself. It calls at-doc show only for a body or a Finding's full frontmatter. at-doc itself is not changed.
4. A general mechanism in tools/common starts another Executable: the running JVM's java executable, its java.class.path, -Dagent-tools.home, then Launcher <executable> with --workspace <ws> and the AGENT_TOOLS_* variables forwarded from the Environment port. It parses the JSON result, and maps a failure: exit 2-5 keep their code with a detail naming the call and carrying the child's problem; a child that cannot start or whose output cannot be read is exit 1. No timeout, no new config. Describe in tools/CLAUDE.md how one Tool calls another.
5. finish: at-doc lint <Handles> on the Run's Findings replaces the own kind check, as part of the output checks; lint errors are a Failed Run and the issues go to the next attempt's previous-attempt section. Then at-doc approve <Handle> --revision n for each Finding, and the Task is written last. If an approve fails, finish ends with at-doc's error and the Task stays in-progress; a repeated finish accepts Findings already approved. approved.by is the caller's author.
6. at-task may read the bytes and mtime of a file at a path at-doc returned (the enrich snapshot in start, a Finding's mtime in finish), but never parses docs/ itself.
7. Remove DocumentStore's mode without an index (indexName null) and the docs/ store in TaskModule, once nothing else uses it.
8. review submit keeps its behaviour; refusing a draft Review Report is T-0015.

## Tests

Test-first. tools/task/pom.xml takes the doc module as a test dependency, so the CLI tests (TaskCliTest, SetsAndLoopsCliTest, RecoveryCliTest) run the real at-doc as a child process through CliHarness in a scratch Workspace. Make the fixtures (document, review, Findings) lint-clean for at-doc. Cover: Brief vars, input bodies, readiness by min-status, Loop outputs, enrich snapshot, finish approving Findings with an approved record, a lint error as a Failed Run, a repeated finish after a failed approve, and an at-doc failure passed through with its exit code (e.g. exit 4 from approve). Unit-test the common mechanism (argument and environment building, problem mapping). Check the --format md output of finish with a Failed Run.

## History

- 2026-11-11T13:57:58.848197800Z agent:meta — created
- 2026-11-12T09:19:56.984342300Z agent:meta — updated depends-on, description
- 2026-11-12T11:27:10.288276800Z agent:meta — updated template
- 2026-11-12T11:28:13.398698200Z agent:meta — updated outputs
- 2026-11-12T12:24:51.489936Z agent:coder — updated review
- 2026-11-13T11:30:22.566399900Z agent:meta — updated description, inputs, outputs
