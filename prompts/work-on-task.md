---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title]
agent-commands: [at-task start, at-task log, at-task blocker add, at-task finish, at-doc schema, at-doc create, at-doc lint, at-roadmap list, at-roadmap show, at-roadmap ticket create, at-roadmap claim, at-roadmap ticket resolve]
---
{{- $alone := eq (printf "%v" (index .task "human")) "false" -}}
# {{ .task.handle }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

You work on one Task of the Group "{{ .group.title }}".
{{- with trim .task.description }}

{{ . }}
{{- end }}
{{- with trim .group.description }}

## Working in this Group

{{ . }}
{{- end }}
{{- template "_partials/human-answers" . }}
{{- template "_partials/decisions" . }}
{{- template "_partials/group-task" . }}
{{- with .inputs }}

## Inputs
{{ range $name, $input := . }}
- {{ $name }}{{ with index $input "handle" }}: {{ . }} ({{ index $input "path" }}){{ end }}{{ with index $input "glob" }}: files matching {{ . }}{{ end }}
{{- end }}

Read the inputs before you change anything. They decide the rules; {{ if $alone }}what they leave open or contradict you
decide only within the limits below.{{ else }}decide nothing they leave open or
contradict, ask the human with `at-task blocker add` instead.{{ end }}
{{- end }}
{{- template "_partials/amending-tickets" . }}
{{- if $alone }}

{{ template "_partials/agent-decides" . }}
Record each decision when you make it, one call per decision, whatever its level:
`at-task log {{ .task.handle }} --decided-by agent --session detailing --question "<question> [<level>]" --message "<answer>"
--reason "<reason>"`, with `<level>` one of `Task`, `detail` or `decision`. It becomes the entry `C<n>` of the Task's
section `## Clarifications`. Once it has also gone into a ticket, name both with
`at-task log {{ .task.handle }} --message "recorded in <ticket>: C<n>, …"`. In addition:

- **detail**: the other Tasks learn of it from a Detail ticket. Create it with
  `at-roadmap ticket create --map <Map> --kind detail --tasks <Task>`, a `--tasks` for each of the other Tasks only,
  since {{ .task.handle }} has the decision already, and a `--ref details=<ticket>` for each decision ticket whose
  implementation it pins down. Then run `at-roadmap claim` and `at-roadmap ticket resolve … --session detailing`; each
  numbered item of its Resolution ends in `[agent]`.
- **decision**: one decision ticket, `at-roadmap ticket create --map <Map> --kind grilling` with `--ref amends=<ticket>`
  for each ticket whose gap it fills (`--amends-none` when there is none), then `at-roadmap claim` and
  `at-roadmap ticket resolve … --decided-by agent`.

A future feature or an independent idea does not block: open a ticket for it, undecided, name it in your finish
summary and go on.
{{- else }}

When your work raises a question no input decides, open a ticket for it: `at-roadmap ticket create` on the
Workspace's Map, open and undecided, as a decision ticket, never of kind `detail`: a Detail ticket only records
a Detailing settled with the human. If it concerns a Task of the Task List (a decision missing or
contradicted), it blocks: run `at-task blocker add` naming the ticket, which ends your Run; when in doubt, it
blocks. If it is a future feature or an independent idea, it does not block: name it in your finish summary
and go on.

{{ template "_partials/declaring-amends" . }}
{{- end }}
{{- with index .task "outputs" }}

## Outputs

What this Task promises to the human and to the Tasks after it; change other files as your work requires.
{{ range $o := . }}
- {{ with index $o "path" }}the file {{ . }}{{ end }}{{ with index $o "type" }}a {{ . }} Document with a derives-from reference to the Task{{ with index $o "kind" }} (kind {{ . }}){{ end }}{{ end }}{{ with index $o "id" }}the draft {{ . }}, extended (enrich), with a derives-from reference to the Task{{ end }}
{{- end }}
{{- end }}
{{- template "_partials/finding-output" . }}

{{ template "_partials/at-task-commands" . }}
