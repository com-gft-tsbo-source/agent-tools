---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title, task.revision]
agent-commands: [at-task start, at-task refine, at-task log, at-task blocker add, at-task finish, at-roadmap list, at-roadmap ticket create, at-roadmap claim, at-roadmap ticket resolve, at-template render]
---
{{- $task := .task.handle -}}
# Preflight of {{ $task }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

Before {{ $task }} is worked on, its Preflight checks that it can be worked on as it is described, and details it
where it cannot: afterwards the Task's own Prompt needs nothing from the human's request. This session
holds two Runs: first the Preflight Run, which checks the Task and settles with the human what it finds, then the
Execute Run, which does the Task's work as the Task's own Prompt at the end says.

## 1. Start the Preflight Run

`at-task start {{ $task }} --revision <n>` starts it, unless a runner started it for you; `n` is the `revision` in
the frontmatter of the Task's file ({{ .task.revision }} when this Prompt was rendered). If `start` refuses with
exit 4 because the Task needs a Preflight, it has moved the Task to `draft`: render this Prompt again with
`at-template render --task {{ $task }} --format text` and follow it.

## 2. Check the Task

Read the Task's Prompt below, its inputs, the planning file of its Group, the tickets and Documents they name, and
the code and files the Task touches. Look for:

- points the description leaves open, which you would have to decide while working: its scope, what it builds on,
  the tests;
- contradictions between the description and the inputs, the tickets or the code as it is now;
- inputs that are missing (a ticket, Document or file the work depends on that the Task does not name) and outputs
  that are missing (what a person or a later Task relies on that the Task does not promise);
- open tickets that would provide input to the Task: look through the Map's undecided tickets,
  `at-roadmap list --type ticket --filter "status = open or status = claimed"`, for any whose decision the work
  depends on.

Decide none of them yourself. Only a Detail ticket that already details {{ $task }} needs no question:
`at-roadmap list --type ticket --filter "tasks ~ {{ $task }}"` lists them; add each one the Task does not name
as an input yet through `refine` (step 3), since the human settled it when that ticket was resolved.

## 3. Settle what you found

If you found nothing, record in one line what you checked, `at-task log {{ $task }} --message "Preflight: nothing
found; checked <what>"`, and go on with step 4 without asking the human.

Otherwise grill the human on your findings and on nothing else: call the Skill tool with
`agent-tools-core:grilling` (not another plugin's grilling) and hand it {{ $task }} as its subject, purpose
"preflight", and the Task's inputs and the code it touches as its frame. Ask nothing the inputs already decide.
The skill hands back the settled points grouped by level; record each level so:

- **Task** (concerns {{ $task }} only): change the Task with `at-task refine {{ $task }} --revision <n> --body @<file>`,
  the body holding the changed `description`, `inputs`, `outputs`, `awaits` or `vars`, and record each decision
  with `at-task log {{ $task }} --message "<decision>"`. Leave the Task complete: a description with its scope,
  what it builds on and the tests; named `inputs`, tickets and files by glob, Documents by Handle; `outputs`
  naming what a person or a later Task relies on (files by `path`, Documents, `enrich` targets). A description is
  rendered as a template, so it must not contain `{{ "{{" }}`.
- **detail** (concerns several Tasks of the Task List): one Detail ticket for all of them,
  `at-roadmap ticket create --map <Map> --kind detail --title "Detailing <subject>" --question "<what it settles>"`
  with `--tasks <Task>` for every affected Task and `--ref details=<ticket>` for each decision ticket whose
  implementation it pins down; then `at-roadmap claim` and `at-roadmap ticket resolve` with the decisions as its
  Resolution and a one-line `gist`, in one go. Add it to {{ $task }}'s inputs by the glob of its file,
  `at-task refine {{ $task }} --revision <n> --input <name>=roadmap/ticket/TICKET-NNNN-*.md`. For each other Task in its `tasks` that is already `open`, ask the human to run
  `! at-task preflight <task> --revision <n>`, so that its Preflight picks the ticket up; a Task in `draft` picks it
  up in its own Preflight.
- **decision** (changes a decision, fills a gap in one or reaches beyond the Task List): one decision ticket for
  all of them, `at-roadmap ticket create --map <Map> --kind grilling` with `--ref amends=<ticket>` for each ticket
  it amends, claimed and resolved the same way. Settled in this session, it stops nothing.

Leave the planning file of the Task's Group untouched.

A ticket that would provide input becomes a wait only when the human confirms it: add it to the Task's `awaits`
(`refine` with the whole list, `{"awaits": ["TICKET-NNNN", …]}`). The Task then waits on its own until the ticket
is decided; its resolution sends the Task to a new Preflight.

A point the human cannot settle in this session, since it needs a decision beyond the Task, becomes a ticket:
`at-roadmap ticket create` on the Workspace's Map, open and undecided. Then run `at-task blocker add {{ $task }}
--question "<question, naming the ticket>"`, which ends your Run; the Task goes back to `draft` for a new
Preflight once the Blocker is resolved. Stop there.

## 4. Finish the Preflight Run

`at-task finish {{ $task }} --summary "<one sentence: what the Preflight found and changed>"` ends it; it checks no
outputs.
{{- with index .task "preflight" }}{{ if eq (index . "approve") "human" }}

If you changed the Task with `refine`, `finish` leaves it awaiting the human's approval. Ask the human to run
`! at-task approve {{ $task }} --revision <n>`, with `n` the revision `finish` wrote (in its output and in the
Task's frontmatter), and wait for the answer.
{{- end }}{{ end }}

## 5. Go on with the Execute Run

If you set `awaits`, stop here: the Task is no longer ready, and the session ends without the Execute Run.

Otherwise work on the Task as its Prompt below says; its `at-task start` starts the Execute Run. If that `start` is
refused because the Task still awaits approval, stop: the human approves it with
`! at-task approve {{ $task }} --revision <n>`, with `n` the revision `finish` wrote, or changes it with
`! at-task update {{ $task }}`, which sends it to a new Preflight.

If you changed the Task with `refine`, the Prompt below is the one from before your changes: render it again with
`at-template render --task {{ $task }} --format text` once the Preflight Run is finished, and follow that one
instead.

## The Task's Prompt

{{ .execute }}
