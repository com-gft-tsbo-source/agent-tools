---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title, task.revision]
agent-commands: [at-task start, at-task refine, at-task log, at-task blocker add, at-task finish, at-task approve, at-task affected, at-roadmap list, at-roadmap show, at-roadmap ticket create, at-roadmap claim, at-roadmap ticket resolve, at-template render]
---
{{- $task := .task.handle }}
{{- $alone := eq (printf "%v" (index .task "human")) "false" }}
{{- $approveAlone := $alone }}
{{- with index .task "interaction" }}{{ $approveAlone = not .human }}{{ end -}}
# Preflight of {{ $task }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

Before {{ $task }} is worked on, its Preflight checks that it can be worked on as it is described, and details it
where it cannot: afterwards the Task's own Prompt needs nothing from the human's request. This session
holds two Runs: first the Preflight Run, which checks the Task and settles {{ if $alone }}without{{ else }}with{{ end }} the human what it finds, then the
Execute Run, which does the Task's work as the Task's own Prompt at the end says.
{{- template "_partials/human-answers" . }}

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
  depends on. Record which ones you checked, `at-task log {{ $task }} --message "Preflight: undecided tickets checked:
  <ticket>, …"`, or that there were none. One listed in the Prompt below as not waited for has its answer from the
  human: do not raise it again.

Decide none of them {{ if $alone }}yet, step 3 does{{ else }}yourself{{ end }}. Only a Detail ticket that already details {{ $task }} needs no question:
`at-roadmap list --type ticket --filter "tasks ~ {{ $task }}"` lists them; add each one the Task does not name
as an input yet through `refine` (step 3), since it was settled when that ticket was resolved.
{{- if index .task "decisions" }}

The decisions listed under "Decisions so far" in the Task's Prompt below are not raised again on their own. Only a
point that the reason for the Task's return to `draft` (its History), a changed input or something you find puts in
question is open again: settle it anew in step 3 and record the new decision, which replaces the old one.
{{- if $alone }} Weigh the
earlier decision as one of the alternatives; where you depart from one marked `user`, the reason says why.
{{- else }} Where
the earlier decision differs from what you recommend now, present it to the human as an additional option.
{{- end }}
{{- end }}

## 3. Settle what you found

If you found nothing, record in one line what you checked, `at-task log {{ $task }} --message "Preflight: nothing
found; checked <what>"`, and go on with step 4{{ if not $alone }} without asking the human{{ end }}.

{{ if $alone -}}
Otherwise settle your findings, and nothing else, without the human: call the Skill tool with
`agent-tools-core:detailing` and hand it {{ $task }} as its subject, purpose "preflight", and the Task's inputs and the
code it touches as its frame. Raise nothing the inputs already decide. The skill answers each question itself within the
limits below, records it at once as an entry `C<n>` of the Task's section `## Clarifications`, and hands back the
settled points grouped by level, and those it left to the human.
{{- else -}}
Otherwise grill the human on your findings and on nothing else: call the Skill tool with
`agent-tools-core:grilling` (not another plugin's grilling) and hand it {{ $task }} as its subject, purpose
"preflight", and the Task's inputs and the code it touches as its frame. Ask nothing the inputs already decide.
The skill does not record a Task's decisions; you do. Record each one as soon as the human has settled it, before you
ask the next round, whatever its level and one call per decision:
`at-task log {{ $task }} --decided-by <user|agent> --session grilling --question "<question> [<level>]" --message "<answer>"`,
with `<level>` one of `Task`, `detail` or `decision`, and `--reason "<reason>"` where there is one to tell. It is `user`
when the human chose something other than your proposal, an earlier decision included, and then takes
`--proposed "<your proposal>"`, or `--proposed "none, raised by the human"` for a point the human raised without a
proposal of yours; else it is `agent`, without `--proposed`. Each becomes an entry `C<n>` of the Task's section
`## Clarifications`; one that is settled anew later is a new entry. At the end the skill hands back the settled points grouped by level.
{{- end }}

Once a decision has also gone into a ticket, name both with
`at-task log {{ $task }} --message "recorded in <ticket>: C<n>, …"`. Bring each level where it belongs:

- **Task** (concerns {{ $task }} only): change the Task with `at-task refine {{ $task }} --revision <n> --body @<file>`,
  the body holding the changed `description`, `inputs`, `outputs`, `awaits` or `vars`. Leave the Task
  complete: a description with its scope, what it builds on and the tests; named `inputs`, tickets and files by
  glob, Documents by Handle; `outputs` naming what a person or a later Task relies on (files by `path`, Documents,
  `enrich` targets). A description is rendered as a template, so it must not contain `{{ "{{" }}`.
- **detail** (concerns several Tasks of the Task List): one Detail ticket for all of them,
  `at-roadmap ticket create --map <Map> --kind detail --title "Detailing <subject>" --question "<what it settles>"`
  with `--tasks <Task>` for every affected Task and `--ref details=<ticket>` for each decision ticket whose
  implementation it pins down; then `at-roadmap claim` and
  `at-roadmap ticket resolve … --session {{ if $alone }}detailing{{ else }}grilling{{ end }}` with the decisions
  as the numbered items of its Resolution, each ending in its mark, {{ if $alone }}`[agent]`{{ else }}`[user]` or `[agent]`{{ end }}, and a one-line
  `gist`, in one go. Add it to {{ $task }}'s inputs by the glob of its file,
  `at-task refine {{ $task }} --revision <n> --input <name>=roadmap/ticket/TICKET-NNNN-*.md`. Each other Task in
  its `tasks` picks the ticket up in its own Preflight: the new ticket sends one that is `open` back to `draft`.
{{ if $alone }}- **decision** (fills a gap in a decision, within the limits below): one decision ticket for all of them,
  `at-roadmap ticket create --map <Map> --kind grilling` with `--ref amends=<ticket>` for each ticket whose gap it
  fills (`--amends-none` when there is none), claimed and then resolved with
  `at-roadmap ticket resolve … --decided-by agent`. It stops nothing.
{{- else }}- **decision** (changes a decision, fills a gap in one or reaches beyond the Task List): one decision ticket for
  all of them, `at-roadmap ticket create --map <Map> --kind grilling` with `--ref amends=<ticket>` for each ticket
  it amends (`--amends-none` when there is none), claimed and resolved the same way, without
  `--session`. Settled in this session, it stops nothing.
{{- end }}

A decision ticket you resolved in this session that amends one of {{ $task }}'s inputs, or a ticket its description names,
becomes an input too: `at-task refine {{ $task }} --revision <n> --input <name>=roadmap/ticket/TICKET-NNNN-*.md`. Then see
which other Tasks it concerns, `at-task affected <ticket>`. Those not done find it in their own Preflight. For each one
that is done, tell {{ if $alone }}in your finish summary{{ else }}the human{{ end }} whether its result still holds under the new decision, and propose a follow-up
Task where it does not; create none yourself.

Leave the planning file of the Task's Group untouched.

{{ if $alone }}An open ticket that would provide input stays the human's to decide: add it to the Task's `awaits` yourself
(`refine` with the whole list, `{"awaits": ["TICKET-NNNN", …]}`) and record that as a decision,
`at-task log {{ $task }} --decided-by agent --session detailing --question "Does {{ $task }} wait for <ticket>? [Task]"
--message "<answer>" --reason "<reason>"`. The Task{{ else }}A ticket that would provide input becomes a wait only when the human confirms it: add it to the Task's `awaits`
(`refine` with the whole list, `{"awaits": ["TICKET-NNNN", …]}`). The Task{{ end }} then waits on its own until the ticket
is decided; its resolution sends the Task to a new Preflight.

{{ if $alone -}}
{{ template "_partials/agent-decides" . -}}
Record the points you settled first, in the Task and its tickets, since a Blocker ends the Run at
once. The Task goes back to `draft` for a new Preflight once the Blocker is resolved.
{{- else -}}
A point the human cannot settle in this session, since it needs a decision beyond the Task, becomes a ticket:
`at-roadmap ticket create` on the Workspace's Map, open and undecided. Then run `at-task blocker add {{ $task }}
--question "<question, naming the ticket>"`, which ends your Run; the Task goes back to `draft` for a new
Preflight once the Blocker is resolved. Stop there.

{{ template "_partials/declaring-amends" . }}
{{- end }}

## 4. Finish the Preflight Run

`at-task finish {{ $task }} --summary "<one sentence: what the Preflight found and changed>"` ends it; it checks no
outputs.
{{- with index .task "preflight" }}{{ if eq (index . "approve") "human" }}
{{- if $approveAlone }}

If you changed the Task with `refine`, `finish` leaves it awaiting approval.
Run `at-task approve {{ $task }} --revision <n>` yourself right away, with `n` the revision `finish` wrote (in its output and in the Task's frontmatter). It is a formality: check
nothing again and involve no second Agent. If it is refused because the human takes part again, ask them to approve and
wait for the answer.
{{- else }}

If you changed the Task with `refine`, `finish` leaves it awaiting the human's approval. Ask the human to run
`! at-task approve {{ $task }} --revision <n>`, with `n` the revision `finish` wrote (in its output and in the
Task's frontmatter), and wait for the answer.
{{- end }}{{ end }}{{ end }}

## 5. Go on with the Execute Run

If you set `awaits`, stop here: the Task is no longer ready, and the session ends without the Execute Run.

Otherwise work on the Task as its Prompt below says; its `at-task start` starts the Execute Run.
{{- if not $approveAlone }} If that `start` is
refused because the Task still awaits approval, stop: the human approves it with
`! at-task approve {{ $task }} --revision <n>`, with `n` the revision `finish` wrote, or changes it with
`! at-task update {{ $task }}`, which sends it to a new Preflight.
{{- end }}

If you changed the Task with `refine` or recorded decisions, the Prompt below is the one from before your
changes: render it again with `at-template render --task {{ $task }} --format text` once the Preflight Run is
finished, and follow that one instead.

## The Task's Prompt

{{ .execute }}
