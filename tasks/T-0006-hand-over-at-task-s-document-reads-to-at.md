---
id: T-01M75EDCE4NE9V01FH8R9DRF5S
handle: T-0006
type: task
title: Hand over at-task's Document reads to at-doc
status: done
revision: 21
created: 2026-11-11T13:57:58.872773500Z
updated: 2026-11-17T10:04:05.773240100Z
author: agent:meta
refs:
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
group: p2
role: coder
rework: 1
attempts: 1
blockers:
  - id: B1
    question: 'finish cannot pass in a Run after a Failed Run whose work was done
      before: every glob output must change after the new start. The rework (in-process
      calls, ADR 0006) is complete, mvn verify is green, the code waits on p2/at-doc-handover.
      Resolve once the follow-up Task about glob outputs in later Runs is done, then
      start and finish T-0006.'
    raised-by: agent:coder
    raised: 2026-11-17T08:41:37.898482100Z
    answer: 'T-0018 changed the output rules: T-0006''s first finish succeeded, so
      its rework Run only needs its named outputs to exist. Start and finish T-0006.'
    resolved-by: human:Thomas Brunko
    resolved: 2026-11-17T09:48:49.838224700Z
template: work-on-task
outputs:
  - path: tools/CLAUDE.md
  - path: types/task.schema.json
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/InvocationContext.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/port/Documents.java
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: gaps
    glob: architecture/roadmap/tickets/038-at-doc-handover-gaps.md
  - name: refinements
    glob: architecture/roadmap/tickets/039-at-doc-handover-refinements.md
  - name: calls
    glob: architecture/roadmap/tickets/040-in-process-calls-between-tools.md
  - name: adr
    glob: architecture/adr/0006-tools-call-each-other-through-their-contract.md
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
  - name: review
    min-status: draft
    id: REVIEW-01M7M9QQ4AKJA1BQ153NXY27Y4
---
at-task stops reading docs/ through DocumentStore. A port Documents in at-task, whose adapter calls at-doc in-process through its contract, takes over every read of Documents, the lint and the approval of Findings. The decisions are in 'Handing at-task's Document reads to at-doc' (input decision), its amendment 'Gaps in handing Document reads to at-doc' (input gaps), their refinements 'Refinements to handing Document reads to at-doc' (input refinements) and 'In-process calls between Tools' (input calls) with ADR 0006 (input adr); where they differ, the later ticket wins. Read them first, together with phase-2 deliverable 6.

## Rework 1 (Review Report REVIEW-0011)

The first Run built a child-process mechanism (Executables, JavaExecutables, CallExecutable in tools/common). Replace it as 'In-process calls between Tools' decides; everything else of the first Run stays:

- A: an adapter-neutral request check in common.domain.contract (unknown parameters, type and enum of each parameter via SchemaValidation, defaults, required parameters, the body), building the OperationRequest; OperationArguments uses it after turning tokens into typed values.
- B: InvocationContext.call(executable, operationId, parameters, body) returning the response body as a plain tree (JsonCodec round trip), implemented by common.adapter.local.LocalCalls: modules via the ServiceLoader (passed in by its tests), each callee's contract loaded and checked once per invocation, the callee's context (the caller's Workspace, environment, files, clock and configFile; its own config without the flag layer; its own logger writing through the caller's handlers; emit refused), a callee's ToolException keeps its exit code with the call as a detail prefix and its problem under problem, any other exception is exit 1, a call into an executable already in the chain and a streaming operation or Result.Stopped are exit 1.
- C: AtDocDocuments calls at-doc through context.call; lint reads exit 5 with the nested problem's issues as a result. Remove Executables, JavaExecutables, CallExecutable and their tests, and InvocationContext.configFile() if nothing else needs it.
- D: rewrite 'One Tool calling another' in tools/CLAUDE.md.


## Scope

1. Port Documents (task/port) with domain methods: the approved Brief's vars, one entry by Document ID or Handle (id, handle, type, title, status, path, refs, revision, author, created, verdict, kind), the Documents that derive-from a given id, a full read (frontmatter and body), lint(handles) returning the issues, and approve(id, revision). No at-doc argument reaches the use cases.
2. Move every read of TaskListContext.documents to the port: TaskListContext.renderer (Brief vars: the approved brief with the newest created), inputData, outputsOf (also reached by the Set generator outputs-of in Iteration), Readiness.unsatisfied, Planning.checkEnrichTarget, Transitions.snapshotEnriched, checkOutput, checkEnriched, finish and submitReview. The TypeRegistry (Finding Kinds in Planning and Transitions) stays local: take it from the Task store's types (context.tasks().types(), the same registry).
3. The adapter runs at-doc find once per at-task invocation, lazily on the first access, with --status draft --status review --status approved --status superseded and --fields refs,revision,author,created,vars,verdict,kind, and keeps the result for the invocation; it filters derives-from itself (by ID or Handle, as refersTo does today). It calls at-doc show only for a body or a Finding's full frontmatter. lint runs at-doc lint <Handles>; its exit 5 carries the issues and is a result, not a failure. at-doc itself is not changed.
4. Layered vars (refinements item 1): RenderTask builds vars as a layered map. A lookup searches iteration, Task and Group first and fetches the Brief only for a key none of them holds, or a key from the workspace config (which the Brief overrides). Group and Task vars are still rendered when the scope is built, against a view of the layers below instead of a copy, so a broken var fails as early as today. Listing the keys, range over vars or printing vars fetches the Brief; the sources of a key follow the same rule. The template engine stays unchanged. Every command returning a Task view prints the merged vars and so fetches the Brief once (show, create, update, the transitions, next picking a Task); list, lint, progress and ready start no at-doc when the Tasks' own vars cover what their templates use. at-template render --task copies the data and so always fetches the Brief; that is accepted, tools/template's main code is not changed.
5. (Replaced by rework 1.) A general mechanism in tools/common starts another Executable: the running JVM's java executable, its java.class.path passed directly as -cp, -Dagent-tools.home only when Environment.installation() is present, -Duser.home from Environment.userHome(), -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 and no other JVM argument, then Launcher <executable> with --workspace <absolute root>, and --config <absolute file> when the parent was called with one (InvocationContext gets configFile() for that). The child's working directory is the parent's; its environment is cleared and filled with all variables of the Environment port. It parses the JSON result and hands its caller the child's exit code and problem. A caller that does not handle a failure itself maps it: exit 2-5 and 14 keep their code with a detail naming the call and carrying the child's problem; every other failure (including 130, a child that cannot start or whose output cannot be read) is exit 1. No timeout, no new config. Describe in tools/CLAUDE.md how one Tool calls another. Check that java.class.path under Surefire (possibly a manifest-only booter jar) works as -cp for the child.
6. finish: the Findings that count for an output are the fresh drafts and those approved in an earlier Run. For each, compare its kind from find with the kind the Task's output expects (a mismatch is a Failed Run), and run lint on all of them instead of the own schema check, as part of the output checks. Lint errors are ordinary violations (Handle: message) in the History line failed run and in the problem's violations; warnings are ignored. Then approve (at-doc approve <Handle> --revision n) each Finding that find does not report as approved, and write the Task last. If an approve fails, finish ends with at-doc's error and the Task stays in-progress; a repeated finish accepts Findings already approved. approved.by is the caller's author (the child sees the same environment).
7. start records the revision find returns for each enrich output in a new Task field enriched (a map from Document ID to revision; declare it in types/task.schema.json). finish, a Failed Run and a release (Recovery.releaseNow) remove it together with started and lease-until. checkEnriched reads only enriched; a missing entry is a violation. start still writes the snapshot to runs/<key>/before/ as a copy for people; no Tool reads it back. at-task may read the bytes and mtime of a file at a path at-doc returned (the enrich snapshot in start, a Finding's mtime in finish), but never parses docs/ or such a file itself.
8. Remove DocumentStore's mode without an index (indexName null), the docs/ store in TaskModule and the comments describing it (TaskList, TaskModule), once nothing else uses it.
9. review submit keeps its behaviour; refusing a draft Review Report is T-0015.
10. Not in scope: a Failed Run leaves run in the Task, so a later start without --run writes the snapshot under a stale key. Name it in the finish summary.

## Tests

Test-first. tools/task/pom.xml and tools/template/pom.xml take the doc module as a test dependency, so the CLI tests (TaskCliTest, SetsAndLoopsCliTest, RecoveryCliTest, and TemplateCliTest for a Prompt using vars) run the real at-doc as a child process through CliHarness in a scratch Workspace. Make the fixtures (document, review, Findings) lint-clean for at-doc. Cover: Brief vars (newest approved Brief), a Task var overriding a Brief var, a render that uses only the Task's own vars starting no at-doc, input bodies, readiness by min-status, Loop outputs, enrich snapshot and the recorded enriched revision (and its removal on finish, a Failed Run and a release), finish approving Findings with an approved record, a Finding of the wrong kind and a lint error each as a Failed Run with the issue in violations, a repeated finish after a failed approve, and an at-doc failure passed through with its exit code (e.g. exit 4 from approve). Unit-test the layered vars, the request check and LocalCalls with the sample module (parameter checks and defaults, wrapped failures incl. exit 4 and 14, the recursion and streaming guards, the callee's config and logger). Check the --format md output of finish with a Failed Run.

## History

- 2026-11-11T13:57:58.848197800Z agent:meta — created
- 2026-11-12T09:19:56.984342300Z agent:meta — updated depends-on, description
- 2026-11-12T11:27:10.288276800Z agent:meta — updated template
- 2026-11-12T11:28:13.398698200Z agent:meta — updated outputs
- 2026-11-12T12:24:51.489936Z agent:coder — updated review
- 2026-11-13T11:30:22.566399900Z agent:meta — updated description, inputs, outputs
- 2026-11-16T09:23:31.935049900Z agent:meta — updated description, inputs, outputs
- 2026-11-17T06:59:56.888588Z agent:meta — updated description, inputs, outputs
- 2026-11-17T07:00:58.507709700Z agent:coder — started
- 2026-11-17T07:10:30.280300900Z agent:coder — common: port Executables, adapter JavaExecutables (cleared env, own JVM args, --workspace/--config), usecase CallExecutable (exit 2-5/14 passed on, else 1), InvocationContext.configFile(); tests green, a real child starts from Surefire's class path
- 2026-11-17T07:26:49.206463400Z agent:meta — updated description
- 2026-11-17T07:30:43.347839400Z agent:coder — at-task: port Documents with adapter AtDocDocuments (one lazy at-doc find, show, lint, approve); LayeredVars fetches the Brief only for keys no Group/Task/iteration holds; finish checks the expected kind, lints the counted Findings, approves the unapproved ones, writes the Task last; start records enriched, cleared on finish/failed run/blocker/release; DocumentStore without index removed; tests incl. exit-4 pass-through and Brief vars in at-template; mvn verify green; md output of finish checked
- 2026-11-17T07:30:46.302040900Z agent:coder — finished: at-task reads, lints and approves Documents only through at-doc (port Documents, common CallExecutable/JavaExecutables, layered vars, enriched revisions); outside the outputs: ticket 039 with notes on 035/038, map, phase 2, T-0006 itself, and TemplateCliTest (tools/template/src/test); not done: a Failed Run keeps run, so a later start without --run snapshots under a stale key; waiting for review
- 2026-11-17T08:30:22.649462500Z human:Thomas Brunko — changes requested in REVIEW-0011
- 2026-11-17T08:30:35.990690900Z agent:meta — updated description, inputs
- 2026-11-17T08:30:39.963925500Z agent:coder — started
- 2026-11-17T08:37:04.029862900Z agent:coder — rework 1: RequestCheck in common.domain.contract (used by OperationArguments); InvocationContext.call implemented by adapter.local.LocalCalls (ServiceLoader, contracts once per invocation, callee config/logger, wrapped failures, cycle and streaming guards); AtDocDocuments on context.call; child-process code and InvocationContext.configFile removed; tools/CLAUDE.md rewritten; mvn verify green, TaskCliTest 87 s -> 6 s; md output of finish checked
- 2026-11-17T08:37:06.971908500Z agent:coder — failed run: No file matching tools/template/pom.xml changed since the Run started. No file matching types/task.schema.json changed since the Run started.
- 2026-11-17T08:41:37.898482100Z agent:coder — blocker raised: finish cannot pass in a Run after a Failed Run whose work was done before: every glob output must change after the new start. The rework (in-process calls, ADR 0006) is complete, mvn verify is green, the code waits on p2/at-doc-handover. Resolve once the follow-up Task about glob outputs in later Runs is done, then start and finish T-0006.
- 2026-11-17T09:39:33.697636Z agent:meta — updated outputs
- 2026-11-17T09:48:49.838224700Z human:Thomas Brunko — blocker B1 resolved: T-0018 changed the output rules: T-0006's first finish succeeded, so its rework Run only needs its named outputs to exist. Start and finish T-0006.
- 2026-11-17T09:57:00.552998700Z agent:coder [open → in-progress] — started
- 2026-11-17T09:57:01.668635400Z agent:coder — rework 1 complete (in-process calls, ADR 0006); blocked on the output rules until T-0018; the outputs are named files now
- 2026-11-17T09:57:03.442815500Z agent:coder [in-progress → in-review] — finished: at-task reads, lints and approves Documents only through at-doc, called in-process through its contract (InvocationContext.call, LocalCalls, RequestCheck; ADR 0006); beyond the outputs look at Transitions.finish/start, LayeredVars, AtDocDocuments and LocalCalls, and at ADR 0006, tickets 039/040, REVIEW-0011 and TemplateCliTest; not done: a Failed Run keeps run, so a later start without --run snapshots under a stale key; waiting for review
- 2026-11-17T10:04:05.773240100Z human:Thomas Brunko [in-review → done] — approved in REVIEW-0012
