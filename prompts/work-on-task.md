---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title]
agent-commands: [at-task start, at-task log, at-task blocker add, at-task finish, at-doc schema, at-doc create, at-doc lint, at-roadmap ticket create]
---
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
{{- with .inputs }}

## Inputs
{{ range $name, $input := . }}
- {{ $name }}{{ with index $input "handle" }}: {{ . }} ({{ index $input "path" }}){{ end }}{{ with index $input "glob" }}: files matching {{ . }}{{ end }}
{{- end }}

Read the inputs before you change anything. They decide the rules; decide nothing they leave open or
contradict, ask the human with `at-task blocker add` instead.
{{- end }}

When your work raises a question no input decides, open a ticket for it: `at-roadmap ticket create` on the
Workspace's Map, open and undecided, as a decision ticket, never of kind `detail`: a Detail ticket only records
a Detailing settled with the human. If it concerns a Task of the Task List (a decision missing or
contradicted), it blocks: run `at-task blocker add` naming the ticket, which ends your Run; when in doubt, it
blocks. If it is a future feature or an independent idea, it does not block: name it in your finish summary
and go on.
{{- with index .task "outputs" }}

## Outputs

What this Task promises to the human and to the Tasks after it; change other files as your work requires.
{{ range $o := . }}
- {{ with index $o "path" }}the file {{ . }}{{ end }}{{ with index $o "type" }}a {{ . }} Document with a derives-from reference to the Task{{ with index $o "kind" }} (kind {{ . }}){{ end }}{{ end }}{{ with index $o "id" }}the draft {{ . }}, extended (enrich), with a derives-from reference to the Task{{ end }}
{{- end }}
{{- end }}
{{- template "_partials/finding-output" . }}

{{ template "_partials/at-task-commands" . }}
