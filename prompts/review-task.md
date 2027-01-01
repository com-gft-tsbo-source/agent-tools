---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title, task.revision]
agent-commands: [at-doc find, at-doc create, at-doc revise, at-doc submit, at-task review submit, at-task blocker add, at-template render, at-roadmap show, at-roadmap ticket create]
---
{{- $task := .task.handle -}}
# Review of {{ $task }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

The work on {{ $task }} is finished, and you review it: you check the result against what the Task asks for and decide
with a Review Report whether it is accepted or goes back. You start with a fresh context and are not the Agent that did
the work. If you did it, or this session holds its context, stop here and say so: another Agent has to review it.

Change nothing in the work, not even an obvious mistake: you report it. This session is no Run of the Task: do not start
it, and do not finish it.
{{- template "_partials/human-answers" . }}

## 1. Read what the Task asks for and what was done

Read {{ if index .review "prompt" }}the Task's own Prompt at the end{{ else }}the Task at the end{{ end }}, the inputs it names, and the outputs:
{{ range $o := index .task "outputs" }}
- {{ with index $o "path" }}the file {{ . }}{{ end }}{{ with index $o "type" }}a {{ . }} Document with a derives-from reference to the Task{{ with index $o "kind" }} (kind {{ . }}){{ end }}{{ end }}{{ with index $o "id" }}the draft {{ . }}, extended (enrich), with a derives-from reference to the Task{{ end }}
{{- else }}
- the Task names none; the result is what its description asks for.
{{- end }}

The History since the Task was last ready to be worked on. What the Agent reported in it, its finish summary included,
is its own claim: check it, do not rely on it.

{{ range .review.history }}- {{ . }}
{{ end }}
`at-doc find --type review-report --filter "refs.handle = {{ $task }}"` lists the earlier Review Reports of the Task, if there
are any. Read them: what the last one requested has to be done now.

## 2. Check the work

- **The outputs**: each one is there and holds what the description promises.
- **The changes**: look at everything that was changed, not only at the outputs. If the Workspace is under version
  control, take the changes from there, those not committed yet included; otherwise go by the outputs and the files the
  History names. Look for what the description does not ask for as well as for what is missing.
- **The rules**: compare the work with the description, the working rules of the Group and the inputs. The inputs decide,
  each together with the resolved tickets that amend it.
- **What changed meanwhile**: the History line of `finish` names the inputs changed since the start, and the tickets that
  amend one and came up or were resolved since then (`amending ticket …`). Read them. Nothing made the Agent take them
  up, so a gap against one resolved after the start is a finding for the human, with the follow-up you propose; request
  changes only when the result would be wrong without it.
- **The tests**: run those the description and the working rules name, else those that cover what was changed. Report
  what you ran and its result, and say so if there is nothing to run.

## 3. Decide

- `changes-requested` when the work misses something the description asks for, contradicts an input, lacks an output, has
  a defect or fails its tests. If the description itself is wrong, so that doing the work again would not help, the Task
  has to go back to be detailed again: the report then also gets `--field reopen-to=draft`.
- `approved` otherwise. Anything smaller, such as wording, style or an idea for later, is no reason to send the Task
  back: write it under Findings of the approving report.

You do not decide a point that changes or contradicts an existing decision, touches an ADR or the Whitelist, or reaches
into later phases; when in doubt, it is one of these. If the verdict depends on such a point, write no Review Report:
open a ticket for it with `at-roadmap ticket create` on the Workspace's Map, open and undecided, as a decision ticket, and
run `at-task blocker add {{ $task }} --question "<question, naming the ticket>"`. Stop there. The Task stays in review, and
its review is due again once the human has answered.

{{ template "_partials/declaring-amends" . }}

## 4. Write and submit the Review Report

Set `AGENT_TOOLS_COMMON_AUTHOR=agent:reviewer` for every call.

1. `at-doc create --type review-report --title "Review of {{ $task }}" --ref reviews={{ $task }}@{{ .task.revision }} --field verdict=<approved|changes-requested>`
   creates the draft and returns its Handle and path. `@{{ .task.revision }}` is the revision of the Task this Prompt shows.
   If an earlier Review Report of the Task is still in `draft` or `review` and was never handed to the Task as in
   step 5, add `--ref supersedes=<its Handle>`, of several the newest: a Task has only one open Review Report, and
   without the reference step 4 refuses yours and names the open one. A report the Task already got, such as the one
   that requested the last changes, no longer counts as open and needs no reference.
2. Write the report in that file, in place of whatever text its sections already hold: under Summary what you checked,
   which tests you ran and the verdict in one sentence; under Findings each finding with its place; under Requested
   changes what has to change, concretely enough to be done without asking you, or "None."
3. `at-doc revise <report> --revision <n>` records the text; `n` is the report's revision, 1 after `create`. If its output
   lists {{ $task }} in `stale-pins`, the Task has changed since this Prompt was rendered: render it again with
   `at-template render --task {{ $task }} --format text`, check what changed, set `revision` of the `reviews` ref in the
   report's file to the Task's, and revise again.
4. `at-doc submit <report> --revision <n>` submits it.
5. `at-task review submit {{ $task }} --report <report> --revision <n>`, `n` being the revision `submit` returned, gives the
   verdict to the Task: with changes requested it goes back to be worked on, approved it is
   {{ if and (eq (printf "%v" .task.human) "true") (eq (printf "%v" (index .task "review")) "agent+human") }}left to the human, who reviews it after you{{ else }}done{{ end }}.
   If it is refused because the Task has changed since (exit 4), check what changed and start again with step 1; the new
   report supersedes this one.

End with the verdict, the report's Handle and what the human should know about it.
{{- if index .review "prompt" }}

## The Task's own Prompt

It was written for the Agent that did the work. Read it for what the Task asks for and which rules hold; the Agent
Commands it names were that Agent's, not yours.

{{ .review.prompt }}
{{- else }}

## The Task

{{ $task }} has no Prompt of its own{{ if index .task "command" }}: it runs a command{{ end }}.
{{- with trim .task.description }}

### Description

{{ . }}
{{- end }}
{{- with index .task "command" }}

### Command

```
{{ . }}
```
{{- end }}
{{- with trim .group.description }}

### Working in its Group

{{ . }}
{{- end }}
{{- with .inputs }}

### Inputs
{{ range $name, $input := . }}
- {{ $name }}{{ with index $input "handle" }}: {{ . }} ({{ index $input "path" }}){{ end }}{{ with index $input "glob" }}: files matching {{ . }}{{ end }}
{{- end }}
{{- end }}
{{- template "_partials/amending-tickets" . }}
{{- template "_partials/decisions" . }}
{{- end }}
