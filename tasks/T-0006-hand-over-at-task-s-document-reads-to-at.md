---
id: T-01M75EDCE4NE9V01FH8R9DRF5S
handle: T-0006
type: task
title: Hand over at-task's Document reads to at-doc
status: open
revision: 7
created: 2026-11-11T13:57:58.872773500Z
updated: 2026-11-16T09:23:31.935049900Z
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
  - glob: tools/template/pom.xml
  - glob: tools/CLAUDE.md
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: gaps
    glob: architecture/roadmap/tickets/038-at-doc-handover-gaps.md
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
  - name: refresh
    glob: architecture/roadmap/tickets/037-refreshing-every-index.md
  - name: tools-guide
    glob: tools/CLAUDE.md
---
at-task stops reading docs/ through DocumentStore. A port Documents in at-task, whose adapter runs at-doc as a child process, takes over every read of Documents and the approval of Findings. The decisions are in 'Handing at-task's Document reads to at-doc' (input decision) and its amendment 'Gaps in handing Document reads to at-doc' (input gaps); where they differ, the amendment wins. Read both first, together with phase-2 deliverable 6.

## Scope

1. Port Documents (task/port) with domain methods: the approved Brief's vars, one entry by Document ID or Handle (id, handle, type, title, status, path, refs, revision, author, created, verdict, kind), the Documents that derive-from a given id, a full read (frontmatter and body) and approve(id, revision). No at-doc argument reaches the use cases.
2. Move every read of TaskListContext.documents to the port: TaskListContext.renderer (Brief vars: the approved brief with the newest created), inputData, outputsOf, Readiness.unsatisfied, Planning.checkEnrichTarget, Transitions.snapshotEnriched, checkOutput, checkEnriched, finish and submitReview. The TypeRegistry (Finding Kinds in Planning and Transitions) stays local: load it without the docs/ store (e.g. from the Task store's types).
3. The adapter runs at-doc find once per at-task invocation, lazily on the first access, with --status draft --status review --status approved --status superseded and --fields refs,revision,author,created,vars,verdict,kind, and keeps the result for the invocation; it filters derives-from itself (by ID or Handle, as refersTo does today). It calls at-doc show only for a body or a Finding's full frontmatter. at-doc itself is not changed.
4. Lazy Brief: the Brief is looked up only when a template uses vars, through a value the template engine (tools/common domain.template) evaluates on first use. A render that does not touch vars (list, show, next, lint, create, update without vars) starts no at-doc. If the engine cannot evaluate a value lazily yet, add that to it.
5. A general mechanism in tools/common starts another Executable: the running JVM's java executable, its java.class.path, -Dagent-tools.home only when Environment.installation() is present, -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 and no other JVM argument, then Launcher <executable> with --workspace <ws>, and --config <file> when the parent was called with one. The child's environment is cleared and filled with all variables of the Environment port; it gets -Duser.home from Environment.userHome(). It parses the JSON result and maps a failure: exit 2-5 and 14 keep their code with a detail naming the call and carrying the child's problem; every other failure (including 130, a child that cannot start or whose output cannot be read) is exit 1. No timeout, no new config. Describe in tools/CLAUDE.md how one Tool calls another. Check that java.class.path under Surefire (possibly a manifest-only booter jar) works as -cp for the child.
6. finish: for each of the Run's Findings, compare its kind from find with the kind the Task's output expects (a mismatch is a Failed Run), and run at-doc lint <Handles> on them instead of the own schema check, as part of the output checks; lint errors are a Failed Run and the issues go to the next attempt's previous-attempt section. Then at-doc approve <Handle> --revision n for each Finding that find does not report as approved, and write the Task last. If an approve fails, finish ends with at-doc's error and the Task stays in-progress; a repeated finish accepts Findings already approved. approved.by is the caller's author (the child sees the same environment).
7. start records the revision find returns for each enrich output in the Run's record in the Task; checkEnriched reads it from there instead of parsing the snapshot. at-task may read the bytes and mtime of a file at a path at-doc returned (the enrich snapshot in start, a Finding's mtime in finish), but never parses docs/ or such a file itself.
8. Remove DocumentStore's mode without an index (indexName null), the docs/ store in TaskModule and the comments describing it (TaskList, TaskModule), once nothing else uses it.
9. review submit keeps its behaviour; refusing a draft Review Report is T-0015.

## Tests

Test-first. tools/task/pom.xml and tools/template/pom.xml take the doc module as a test dependency, so the CLI tests (TaskCliTest, SetsAndLoopsCliTest, RecoveryCliTest, and TemplateCliTest for a Prompt using vars) run the real at-doc as a child process through CliHarness in a scratch Workspace. Make the fixtures (document, review, Findings) lint-clean for at-doc. Cover: Brief vars (newest approved Brief), a render without vars starting no at-doc, input bodies, readiness by min-status, Loop outputs, enrich snapshot and its recorded revision, finish approving Findings with an approved record, a Finding of the wrong kind and a lint error each as a Failed Run, a repeated finish after a failed approve, and an at-doc failure passed through with its exit code (e.g. exit 4 from approve). Unit-test the common mechanism (argument and environment building, the cleared environment, --config passing, problem and exit-code mapping incl. 14 and 130). Check the --format md output of finish with a Failed Run.

## History

- 2026-11-11T13:57:58.848197800Z agent:meta — created
- 2026-11-12T09:19:56.984342300Z agent:meta — updated depends-on, description
- 2026-11-12T11:27:10.288276800Z agent:meta — updated template
- 2026-11-12T11:28:13.398698200Z agent:meta — updated outputs
- 2026-11-12T12:24:51.489936Z agent:coder — updated review
- 2026-11-13T11:30:22.566399900Z agent:meta — updated description, inputs, outputs
- 2026-11-16T09:23:31.935049900Z agent:meta — updated description, inputs, outputs
