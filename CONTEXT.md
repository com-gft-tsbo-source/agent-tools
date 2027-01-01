# agent-tools

A small agentic framework for source-code Transformations — above all migrating legacy code to a modern, re-architected codebase — with a human in the loop at every decisive step.

## Transformations

**Transformation**:
Everything one Workspace carries out: turning a starting point into a result, together with a human.
_Avoid_: project, migration (unless the kind is meant)

**Project Kind**:
The named kind of a Transformation, such as `migration`, with a directory of its own for everything specific to it: its Seed File and its Prompt Templates. The framework ships three; a user can add others to their Workspace.
_Avoid_: Transformation kind, project type

**Seed File**:
The file of a Project Kind that says what a new Workspace of that kind starts with: the first Map's Destination, tickets, Groups and Tasks. A Project Kind exists when it has one.
_Avoid_: init template, scaffold

**Tailoring**:
The first step of a Transformation with Legacy Source, before any analysis, and its result: which tools of the Legacy Toolchain help, the Extractors that use them, and the Workspace's own additions to the shipped Prompt Templates. The human approves it on the evidence of a trial.
_Avoid_: customisation, calibration, configuration

**Migration**:
The Project Kind `migration`: existing source code to a re-architected codebase (something → something).
_Avoid_: port, rewrite

**Creation**:
The Project Kind `creation`: nothing to a new product (nothing → something).
_Avoid_: greenfield project, new build

**Documentation Transformation**:
The Project Kind `documentation`: existing source code to documentation only, without runnable output (something → documentation).
_Avoid_: reverse engineering, analysis project

## Planning

**Roadmap**:
One effort of deciding, kept by the `roadmap` Tool: a Destination, its Map and its Tickets; a Workspace may hold several, chained. This repository's own plan is the Roadmap of the Self-hosting Workspace.
_Avoid_: Transformation Plan, Build Roadmap, plan

**Map**:
The index Document of a Roadmap: Destination, Notes, Not yet specified and Out of scope kept by hand, Decisions so far generated from the resolved Tickets.
_Avoid_: roadmap file, board

**Destination**:
What reaching the end of a Roadmap looks like; fixes its scope. Reached by a human's judgement, which may leave fog behind.
_Avoid_: goal, milestone

**Ticket**:
A question of a Roadmap whose resolution is a decision (research, prototype, grilling) or the errand that unblocks one; resolved once, in place. A Detail ticket records implementation detail instead.
_Avoid_: Task, issue, job

**Detail ticket**:
A Ticket of the kind `detail` recording a Detailing's decisions that concern several Tasks of the Task List; names those Tasks, never amends a decision and never stops the work.
_Avoid_: detailing grilling, implementation ticket

**Errand**:
The Ticket type for work that must happen before a decision can be made; driven by an Agent or a human (`driver`).
_Avoid_: task ticket, chore

**Frontier**:
The open, unblocked, unclaimed Tickets of a Roadmap.
_Avoid_: ready tickets

**Fog of war**:
In-scope decisions that can be sensed but not yet phrased as a Ticket; kept as prose in the Map's Not yet specified.
_Avoid_: later

**Transformation Plan**:
A Document the framework produces at runtime, together with a human, describing how one Transformation is carried out, organised into Groups.
_Avoid_: Migration Plan

**Transformation Brief**:
The human-authored Document stating a Transformation's goals, constraints, target stack and whether the target architecture is given or still to be proposed; the first approved input of every Transformation Plan.
_Avoid_: Migration Brief, requirements, guidelines, project config

**Stop Summary**:
The short report to the human whenever the prompt-runner's loop stops, from a template or written by the Orchestrator: what is done, what is blocked and why, and what is needed.
_Avoid_: status report, log

**Test Project**:
A codebase used solely to exercise the framework end to end (currently `minijinja-cli`: Migration Rust → Python 3.13, and a Documentation Transformation whose output feeds a separate Creation); its specifics never shape the framework itself.
_Avoid_: pilot, reference project, sample project

**Workspace**:
The directory holding everything for one Transformation — legacy sources, Transformation Plan, documents, tasks, generated code. Usually a directory of its own; the Self-hosting Workspace is the framework repository itself.
_Avoid_: project, repo

**Self-hosting Workspace**:
The framework repository's root as its own `creation` Workspace: the framework's own Transformation, tracked as Tasks and Documents with the framework's Tools.
_Avoid_: repo Workspace, framework Workspace

## Documents

**Document**:
A Markdown file with frontmatter inside a Workspace, managed by the Tools; Tasks, specs, ADRs, analyses, the Transformation Plan, review reports and Run records are Documents.
_Avoid_: file, artefact, page

**Legacy Source**:
The existing source code a Migration or Documentation Transformation starts from; read-only inside the Workspace and never a Document.
_Avoid_: old code, input code

**Target Source**:
The source code produced by Coder-Agents in the target architecture; not a Document.
_Avoid_: new code, output code, generated code

**Document Type**:
The kind of a Document (brief, analysis, spec, adr, transformation-plan, group, task, set, loop, finding, review-report, run), fixing its mandatory fields and lifecycle.

**Document ID**:
The permanent internal identity of a Document: its type prefix plus a ULID; the only identity the Tools' core works with.
_Avoid_: UUID, key

**Handle**:
The short, human- and Agent-facing name of a Document (type prefix plus a sequence number), unique within a Workspace, never changed or reused, translated to the Document ID at the Tool boundary.
_Avoid_: short id, alias, number

**Type Extension**:
An additive addition to a built-in Document Type, contributed by the framework or a Workspace: it adds optional fields or relation kinds, never changes the built-in ones.
_Avoid_: custom field, plugin, override

**Effective schema**:
A Document Type's schema with its Type Extensions merged in: what `validate`, `lint`, `finish` and Filter Expressions check against, and what `schema <type>` prints.
_Avoid_: merged schema, full schema, extended schema

**Reference**:
A typed relation from one Document to another; the five built-in relation kinds (derives-from, implements, supersedes, reviews, depends-on) can be supplemented per Document Type.
_Avoid_: link, dependency

**Evidence Anchor**:
A pointer from a Document to a location in source code that is not a Document (a file, optionally a line range), fixed by a content hash so it can be detected as stale.
_Avoid_: source link, citation

**Pin**:
The revision of a ref's target that the ref's writer read, kept on the ref so that a later change of the target shows as a stale Pin; carried by `reviews` refs and refs to a draft Document, except the refs of a tool-owned rel, renewed only deliberately. Every Pin belongs to a Pin Context: the ordinary Pin is the ref's `revision`, a Pin of another context sits beside it under `pins.<context>`.
_Avoid_: version lock, snapshot ref, Reference Pin

**Pin Context**:
What a Pin on a ref was taken for, so that renewing the Pin of one context never certifies another: the ordinary context of the ref's writer, and `preflight` for the Preflight Pin. Several contexts may pin the same ref, each with its own revision.
_Avoid_: pin type, pin scope

**Materialized Reference**:
A ref that a Tool writes from a precondition it resolved, in a relation kind only that Tool writes (a Task's `input`, `detailed-by` and `amended-by`), so it is never written by hand and never overwrites a manual ref.
_Avoid_: generated link, derived ref

**Content revision**:
The revision of a Document's last content write (create, revise, folded hand edits), kept beside `revision`; transitions raise `revision` but not the content revision, so a Pin on the Document is stale only when its content revision is above it.
_Avoid_: content version, edit revision

**Confidence**:
How well a claim is backed: observed (seen in the sources), inferred (derived from observations) or hypothesis (assumed, unconfirmed).
_Avoid_: certainty, probability

**Filter Expression**:
The query language every command that returns Tasks, Groups or Documents accepts in `--filter`: tests on fields (`status <= in-review`, `mtime < 1d`, `exists(run)`) combined with and, or, not and parentheses.
_Avoid_: where clause, query string, filter flag

**Virtual Field**:
A field computed when an object is read, never stored, and addressed like a frontmatter field by Filter Expressions and print templates: `description`, `state`, `path`, `mtime`, `ctime`, `ftime`.
_Avoid_: computed field, pseudo field, derived attribute

## Facts

**Fact**:
An entity (such as a file or build unit) or a relation between two entities, extracted deterministically from source code; generated data, never a Document.
_Avoid_: finding (a Finding is a Document), observation, record

**Fact Base**:
All Scans of a Workspace.
_Avoid_: fact store, knowledge base, inventory

**Scan**:
One immutable set of Facts extracted from the scan roots, tied to the file hashes it saw; ingesting an Extractor's Facts writes a new Scan.
_Avoid_: snapshot (used for Set items), inventory run

**Build Unit**:
What one manifest file (such as `pom.xml` or `package.json`) builds, identified by the manifest's path; it contains the files nearest to its manifest.
_Avoid_: module, project, package

**Extractor**:
A named, versioned rule set or command that produces Facts of the kinds it declares.
_Avoid_: parser, scanner, analyzer

**Legacy Toolchain**:
The compilers, linkers, build tools and analysers that can process the Legacy Source, on the machine of the Workspace or elsewhere.
_Avoid_: target system, target tools (the target is the new codebase), Tool (alone, which is one of the framework's own)

**Toolchain Command**:
A declared command of the Legacy Toolchain, with its class: whether it can run code of the project.
_Avoid_: Command Task (a Task), Agent Command, build command

**Toolchain Copy**:
The copy of Legacy Source in which every Toolchain Command works, so that Legacy Source stays unchanged.
_Avoid_: working copy, build directory, sandbox (it isolates nothing else)

**Toolchain Consent**:
The human's permission, for one Workspace on one machine, that Toolchain Commands may run code of the project in the Toolchain Copy; access to the network is a permission of its own within it.
_Avoid_: consent (alone), Consult Level (how freely an Agent may start a Dialogue), approval

**Container**:
What encloses a symbol in its source file: a type, a function or one without a name such as an anonymous class. The chain of Containers is part of the symbol's id.
_Avoid_: scope (the sub-component of a Document or Group), namespace, parent

**Chunk**:
A part of a large text file, given by its line range; the Chunks of a file do not overlap and together cover it.
_Avoid_: section, fragment, block

## Reconstruction

**High-level Model**:
A Document (type `model`) stating the elements of a system and the relations expected between them, as a technical, domain or target model; divergences that are accepted are explained in it.
_Avoid_: diagram (drawn from it), architecture (alone)

**Mapping**:
A Document (type `mapping`) assigning Facts to the elements of one High-level Model by patterns, and naming the files it covers.
_Avoid_: map (the index Document of a Roadmap), assignment

**Reflexion Report**:
A Document (type `reflexion`) a Tool writes once by comparing a High-level Model with the Fact Base through a Mapping: what agrees, what only the code has (divergence), what only the model has (absence), and what is unmapped.
_Avoid_: comparison, conformance report, Review Report (a judgement of work)

**View**:
A Document (type `view`) presenting a High-level Model to readers, its diagram generated from the model.
_Avoid_: diagram, model

**Business Rule**:
A Document (type `rule`) stating one rule of the business found in Legacy Source, with its evidence and Confidence.
_Avoid_: rule (alone, where the rules of an Extractor could be meant), requirement

**Scope**:
The sub-component a Document or Group belongs to, an optional path such as `billing/invoicing`; it filters and hides nothing.
_Avoid_: context, component, module

## Work

**Task**:
A unit of work assigned to one Agent, with declared input documents, expected output documents and dependencies on other Tasks.
_Avoid_: job, ticket, issue

**Dialogue**:
A planned exchange with the human over one or more rounds, recorded as one entry of the Task's Dialogue section (`## Dialogue`, above the History) with `dialogue`: asked for by an Agent with `consult`, which ends its Run and leaves the Task `awaiting-human` in its Stage, or held in the session itself, which records it without a `consult`. An entry is open until it has its Decisions, or until `cancel` or `redo` abandons it or a human resumes the Task without them; `resume` hands the Task back to its Stage. Part of the normal flow, unlike a Blocker: it is about an answer the Task needs, while a Blocker is about a problem outside the Task that needs fixing.
_Avoid_: Blocker, Q&A, chat

**Consult Level**:
How freely an Agent may start a Dialogue in one Stage (Preflight or Execute): `forbidden`, `tentative` (only when a condition applies), `allowed` or `required`. Set per Stage in a Task's `consult` field, on the Task, its Group's `defaults` or its Loop, with `when` listing the conditions for `tentative`; `tentative` for the Preflight and `forbidden` for Execute by default. `refine` cannot change it: how much a Task may hand back is the human's decision. In a Run whose Interaction Mode is without the human no level counts: the Run cannot `consult` and needs no Dialogue. Under `required` the Stage ends only after a Dialogue since the Task last entered it; the consult limit (`task.consult-limit`, 3 by default) counts the `consult`s per entry into the Stage.
_Avoid_: HITL mode, autonomy level

**Interaction Mode**:
How much the work on Tasks and Groups involves the human: `co-work` (they answer the Preflight's questions, approve and review), `supported` (only the detailing, the review and the closing of a Group are done with them) or `automatic` (not at all). A default of the Workspace, changed by the human for a Group or a Task; a Task's own mode comes before its Group's, the Group's before the default, and it is kept when the Task or Group is done. A Run keeps the mode it was started in; approval and review follow the mode that applies when they are given. Without the human an Agent approves what its Preflight changed, as a formality, and an Agent's review counts in place of the human's. Blockers, and decisions of the Roadmap beyond the current Group, reach the human in every mode.
_Avoid_: autonomy level, automation mode; not Parallel Mode, which says whether Agents run at the same time

**Decision Mark**:
Who made a decision recorded in a Task or as a numbered item of a Detail ticket, `user` when the human chose something other than the proposal, else `agent`, together with the kind of session, `grilling` (with the human) or `detailing` (without them); it tells a proposal the human accepted from one nobody looked at. A Task's marks are on its Clarifications. A decision ticket carries none, except the one an Agent decided without the human, which is marked as decided by the Agent. The Decisions of a Dialogue carry none and are not counted with them.
_Avoid_: decision author, approval

**Clarification**:
One decision about a Task, kept with its question, answer, reason and Decision Mark in the Task's section `## Clarifications`: settled with the human (`grilling`) or by an Agent without them (`detailing`), in the Preflight or in an Execute Run without the human.
_Avoid_: Dialogue (an exchange the Consult Levels govern), Q&A

**Special Task**:
A Task its `task-type` marks: the one that details (`group-detail`), reviews (`group-review`) or closes (`group-close`) its Group, or one that is itself a session on the Map (`roadmap`). A Group that has been detailed has a review and a closing, unless it opts out of both. `supported` keeps the human for the first three, and a `roadmap` Task is always `co-work`. Every other Task is an ordinary one. A `group-detail` Task that depends on a Task of its own Group details another Group; the mode of the Group it is in does not apply to it.
_Avoid_: meta task, task kind

**Detailing**:
Completing a Task, adapting it to new tickets, findings and rules, and checking that its wording and preconditions still hold; part of working the Task List, not deciding. Detailing is the Task's Preflight, which settles what it finds with the human through the skill `grilling`, or, as the Interaction Mode allows, without them through the skill `detailing`; it records what concerns one Task in the Task and what concerns several in a Detail ticket.
_Avoid_: planning, refinement

**Draft**:
A Task in status `draft`: not detailed enough to be executed yet, or due for its Preflight again. A Draft with a Preflight is detailed and released by its Preflight Run, and `approve` refuses it; only a Draft without one, which only the human creates (`create --draft --no-preflight`), waits for the human, who releases it with `approve`. Its dependants wait.
_Avoid_: outline Task, stub

**Output**:
What a Task promises: a named file, a Document deriving from it, or an extended draft, which a person or a follow-up Task relies on; its success test, not a list of everything it touches.
_Avoid_: deliverable, artifact, write scope

**History**:
The append-only log at the end of a Task, Map, ticket or Document of `docs/`, one line grammar for every store, written and parsed by the Tool: `<instant> [r<rev>] <author> [run <Run>] [[<from> → <to>]] <operation> <content|lifecycle> [{<field>, …}] — <message>`. A write that raises the revision records it, `r7`; a transition carries its status change, `[from → to]`; the class follows from the operation: `content` where it changes a precondition or decides a ticket's outcome, `lifecycle` for a mere status change; a Document's line is `content` when its write changes more than Tool fields. A log entry raises no revision and records none; an old line without a class counts as `content`.
_Avoid_: changelog, audit log

**Blocker**:
A recorded reason a Task cannot proceed until a human fixes or supplies something; it stops the line until the human has triaged it, and its answer is optional: given, it goes into the next Prompt; left out, nothing of the Blocker does. One that names a ticket left open ends in a Two-phase stop.
_Avoid_: question, impediment

**Ticket wait**:
A Task waiting on its own while a ticket that concerns it is unresolved (not resolved, ruled out or withdrawn); a ticket concerns a not-done Task when an open Blocker of the Task names it, an input glob of the Task matches it, or the Task has an `awaits` ref to it. `next` skips the Task, `start` refuses it and its dependants wait through `depends-on`; nothing else stops. The Preflight or the human sets `awaits`. A ticket that only amends what the Task builds on is no wait by itself: it needs a Ticket triage first.
_Avoid_: ticket dependency, ticket blocker, cross-store edge

**Ticket triage**:
The human's answer, per Task, whether the Task waits for an undecided ticket that directly amends a ticket it builds on, one it has as an input or names in its own description. Until it is given the Task is not ready: `start` refuses it, and `next` stops at its turn. "Waits" sets `awaits` and so begins a Ticket wait; "does not wait" is recorded with its reason and asked again when the ticket's question, the tickets it amends or the Task's inputs among them change. An Agent may only answer "waits". A Task that waits for the ticket anyway needs none.
_Avoid_: ticket approval, amendment check, triage (unqualified, which is also the human's of a Blocker)

**Two-phase stop**:
How a Blocker naming a ticket left open is triaged: phase 1 stops the line until the human has triaged it; the human starts phase 2 by setting `awaits` on each Task the ticket affects, then resolving the Blocker, and from then on only those Tasks are in a Ticket wait. When nothing is Ready, `next` exits 10 with the `waiting-for-human` list of what only the human can move on.
_Avoid_: partial stop, soft block

**In Review**:
The Task state in which an Agent's output awaits approval by a Review-Agent or a human.
_Avoid_: Review (unqualified) — `review` is also a Document status

**Awaiting Approval**:
The Task state after a Preflight Run whose `refine` changed the Task under `approve: human`: its Execute waits until the human confirms the change with `approve`; an `update` of a precondition sends it back to `draft`.
_Avoid_: pending approval, In Review

**Review Report**:
The Document in which a Review-Agent or a human records the verdict on a Task's output.
_Avoid_: review, review document

**Task List**:
All entries in a Workspace's Task directory — Groups, Tasks, Sets and Loops; exactly one per Workspace.
_Avoid_: queue, task file

**Group**:
An entry in the Task List, defined before the Tasks that belong to it, carrying a title, variables and default Task fields; usually one phase or wave of a Transformation Plan. A disabled Group keeps its Tasks but none of them is started until it is enabled again.
_Avoid_: epic, wave

**Default Group**:
The Group every Task List has automatically, holding all Tasks created without an explicit Group.

**Backlog**:
A disabled Group, by convention with the key `backlog` and kept last, holding open points no Agent works on until the human moves one into a phase with `at-task update --group`; `at-task lint` warns about a `depends-on` into it from an enabled Group.
_Avoid_: parking lot, icebox

**Set**:
An entry in the Task List holding a frozen list of items calculated by a Generator — statically once, at its position, or dynamically each time a Loop uses it.
_Avoid_: list, collection, set task

**Snapshot**:
One frozen list of a Set's items, produced once and never changed; a dynamic Set gets a new one each time a Loop uses it, and deleting a Group deletes its Snapshots.
_Avoid_: item list, run snapshot (the copies a Run starts from)

**Generator**:
The part of a Set that calculates its items: a shell command, a callable Command Task, a template, an inline list, or the outputs of a Loop.
_Avoid_: producer, source

**Loop**:
An entry in the Task List that repeats its inline steps, once for each item (or batch of items) of a Set or round by round until a condition holds; it never runs itself.
_Avoid_: for-each task, iteration task, parent task

**Instance Task**:
A Task generated by expanding a Loop for one round; an ordinary flat Task carrying its round's frozen data.
_Avoid_: child task, subtask

**Command Task**:
A Task whose work is a shell command instead of an Agent; run like any Task, without an LLM.
_Avoid_: script task, exec task, shell task

**Update Task**:
A Task that recalculates a Set at its position in the Planned Order, so that Loops expanded afterwards see the new items.
_Avoid_: refresh task

**Finding**:
A lightweight Document holding one Instance Task's result, approved automatically and used only as input for combining results.
_Avoid_: partial, interim result

**Research Note**:
A Document holding what a research ticket found: the question, the findings with the source of each claim, and the sources; written by the research subagent, referenced by the ticket's Resolution.
_Avoid_: research (that is a ticket kind), report, study

**Finding Kind**:
A registered kind of Finding that fixes the shape of the claims it carries, so that Findings of one kind can be combined by a Tool.
_Avoid_: finding type, finding schema, subtype

**Planned Order**:
The sequence in which Tasks are processed: Group order first, then dependencies, then the order in which they were planned, adjustable only by an explicit reorder.
_Avoid_: priority, queue order

**Agent Command**:
A Tool operation dedicated to answering exactly one question an Agent asks (e.g. "what is my next Task?"); the only kind of operation Prompt Templates may have the Agent run. A Prompt Template may name a command that only the human may run at that point just as a hand-off they run in the session, written `! at-task approve <task> --revision n`.
_Avoid_: agent API, shortcut, alias

**Ready Task**:
An open Task, or a Draft with a Preflight, whose dependencies are done, whose inputs are present, which has no open Blocker and is in no Ticket wait; also an `in-review` or `done` Task whose Quality check a human asked for with `at-task quality-check` is pending. Derived, never stored.
_Avoid_: available task, unblocked task

**Stage**:
One of up to three consecutive parts of working on a Task (Preflight, Execute, Quality check), each its own Run with its own Prompt and role.
_Avoid_: step (a Loop's inline Task definitions), phase (a Group of the Self-hosting Workspace's Transformation Plan)

**Preflight**:
The Stage before Execute that checks whether a Task is described well enough for its predecessors' actual results, and refines it if not; the default for every Task with a prompt (template `preflight-task`), which only the human omits (`preflight: none`). Its Prompt, the Preflight Prompt, includes the Task's own Prompt at its end, so one session holds the Preflight Run and the Execute Run.
_Avoid_: refinement, pre-review, review

**Preflight Pin**:
The revisions of a Task, of its input Documents and tickets (`awaits` tickets included) of every Detail ticket that names it and of every resolved ticket that directly amends one it builds on, and the set of its input glob matches, that its Preflight Run checked: as they were at that Run's `start` (an input `refine` added: at that `refine`), written at its end as Pins of the Pin Context `preflight` on the Task's refs (its `awaits` refs and the Materialized References `input`, `detailed-by` and `amended-by`) together with its Preflight Validation Record. A newer revision with a `content` History line since, a new Detail ticket naming the Task, a newly resolved ticket amending what it builds on, or a new or vanished match, makes it stale, and `next` and `start` send the Task to `draft` for its Preflight again. A ticket change whose History line carries the `run` of one of the Task's own Runs does not count, and `finish` takes the revision that Run wrote; from the comparison rules `v2` on the same holds for a Document's change, while a revision without a History line of its own counts. Rules before `v3` hold no amending tickets, so under them only one resolved after the Preflight counts. A new match one of the Task's own Runs created joins the Pin; a vanished one always makes it stale.
_Avoid_: preflight snapshot, precondition hash

**Preflight Validation Record**:
A Task's checkpoint of its last successful Preflight: the Task revision it checked, the comparison rules its Preflight Pins are read by, and its Preflight Run. It holds no revisions of other Documents; without it the Task counts as never preflighted.
_Avoid_: preflight checkpoint, pin map

**Quality check**:
The optional Stage after Execute that checks the result in the context of its own Task, independently of the Agent that executed it; unlike a Review, it does not judge the result against the project's state and direction. A Task has one only through its `quality-check` block (`template`, `role`, `always`), set on the Task, its Group's `defaults` or its Loop; its result is a Finding of the Finding Kind `quality-check`, one item per issue with a `severity` of `error` or `note`. It is due after the first successful Execute `finish` (`always: true`: after every one) and waits as `open` with `stage: quality-check`; an `error` sends the Task back to Execute as rework with the Finding as its input, notes let it go on to review or done. A human asks for one again with `at-task quality-check`, e.g. after a manual improvement: an `in-review` or `done` Task keeps its status with `stage: quality-check`, so its dependants do not wait again, keeps that status in `check-return` while the check runs and returns there with notes.
_Avoid_: verify, review

**Run**:
One recorded execution of an Agent, or of a Command Task's command, by the prompt-runner Tool.
_Avoid_: session, call, execution

**Review Run**:
A Run in which an Agent with a fresh context reviews an In Review Task and gives its verdict; it claims the review with `at-task review claim`, so no second Run takes it and the Task counts as running meanwhile. It ends with the reviewer's `review submit`, whatever the verdict, or `blocker add`; without either it is released and the review is due again. Its Run record has the stage `review`, though a review is no Stage of the Task.
_Avoid_: Quality check (a Stage inside the Task's own context), review session

**Preflight Run**:
The Run of a Task's Preflight Stage, started by `start` on a Draft with a Preflight (`in-progress · preflight`); it may change the Task only through `refine`, and its `finish` checks no outputs, writes the Preflight Pin and moves the Task to `open`, or to Awaiting Approval when `refine` changed it under `approve: human`. A failed, aborted or released Preflight Run, or a Blocker during it, returns the Task to `draft`.
_Avoid_: preflight session, detailing run

**Execute Run**:
The Run of a Task's Execute Stage, started by `start` on an `open` Task; it does the Task's work, and its `finish` checks the outputs.
_Avoid_: main run, work run

**Run Snapshot**:
The copy of each `enrich` target a Task's `start` writes to `runs/<key>/before/`, for people and the retry diff; the key is `--run`, else the Handle plus the started instant, and no Run's Run Snapshot is overwritten or deleted.
_Avoid_: snapshot (used for Set items), backup, before copy

**Aborted Run**:
A Run that ended early for a reason outside its Task (credits or usage limit, interruption, machine failure, expired Lease); it does not count as an attempt.
_Avoid_: crashed run, cancelled run

**Failed Run**:
A Run that ended without success for a reason inside its Task or Agent (time or turn limit, AI-CLI error, ending without finishing or raising a Blocker); it counts as an attempt.
_Avoid_: broken run, error run

**Lease**:
The time until which a started Task, a Task whose review a Run claimed, or a claimed ticket, is considered actively worked on; once it expires, the Task or ticket is released as if its Run had been aborted, a claimed review staying In Review.
_Avoid_: lock, timeout

**Parallel Mode**:
An explicit human permission to run several Agents at once, up to a given number, for one call of the prompt-runner's loop, for one Group or all; without it, Agents run strictly one after another. Their Runs share one working tree, and only declared outputs are compared: two Runs with overlapping outputs are never active together, and a ticket or an Execute Run of a Task without declared outputs runs alone. No configuration sets it, and an Agent cannot grant it.
_Avoid_: concurrency, multi-agent mode

## Governance

**Whitelist**:
The list of external modules the framework may depend on; anything not on it is forbidden.
_Avoid_: allowlist, approved libraries

## Actors

**Agent**:
One AI CLI invocation on a rendered prompt, acting in a single role, reading input documents and producing output documents.
_Avoid_: bot, assistant, worker

**Tool**:
A deterministic Java CLI program that does one thing well, exposed through one or more Executables that each offer a subset of its operations; contains no AI.
_Avoid_: utility, script, agent

**Executable**:
One `at-<name>` command of a Tool, named after the task it serves; it offers only the operations that task needs and refuses work that belongs to another Executable's context.
_Avoid_: command (that is one operation), binary, launcher

**Frontend**:
An Executable that covers a subset of another Executable's Document Types over the same store, in the vocabulary of one context, for humans; it has no Agent Commands and refuses types outside its subset. `at-spec` and `at-review` are Frontends of `at-doc`.
_Avoid_: facade (a code-level term here), view, wrapper

**Stub Owner**:
An Executable that owns a Document Type before its Tool is built: its `resolve` only answers whether a reference to that type has a valid form, echoing it back unchecked, so references to the type can be resolved like any other. `at-prompt-runner` was one until P6; it still echoes a well-formed reference to a Run it has no record of, since records stay on the machine that ran them.
_Avoid_: dummy tool, placeholder, mock

**Leaf operation**:
An operation that calls no other Tool (`x-leaf` in its contract), so another Tool may call it even when its Executable is already in the chain of calls; every owner's `resolve` is one.
_Avoid_: pure operation, terminal call

**Orchestrator**:
The Agent the prompt-runner's loop calls for the judgement calls of a Transformation, such as what to do after a failed Run. It does not drive the loop: a Tool hands out the work, runs the Agents and stops for the human.
_Avoid_: controller, scheduler

**Meta-Agent**:
An Agent that plans: it drafts the Transformation Plan on a Roadmap ticket and derives each Group's Tasks in its Detail Task.
_Avoid_: planner

**Analyst-Agent**:
An Agent that reads source code and produces documents describing it.

**Author-Agent**:
An Agent that writes specs.

**Coder-Agent**:
An Agent that produces source code.

**Review-Agent**:
An Agent that checks the output of other Agents for quality.
_Avoid_: QA-Agent, checker

## Prompts

**Print Template**:
A Go `text/template` given in `--format print:` that renders one object (a Task, Group or Document) over its fields and Virtual Fields, once per object a command returns.
_Avoid_: output template, format string

**Prompt Template**:
The source text from which the template Tool renders a prompt.

**Template Search Path**:
The ordered, Workspace-specific list of locations where a Prompt Template is looked up, which may vary with the Project Kind and a Task's group and role.

**Prompt**:
The rendered text fed to one Agent invocation.
