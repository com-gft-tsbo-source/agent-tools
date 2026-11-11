---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title]
agent-commands: [at-task log, at-task blocker add, at-task finish]
---
# {{ .task.handle }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

You work on one Task of the Group "{{ .group.title }}".
{{- with trim .task.description }}

{{ . }}
{{- end }}
{{- with .inputs }}

## Inputs
{{ range $name, $input := . }}
- {{ $name }}{{ with index $input "handle" }}: {{ . }} ({{ index $input "path" }}){{ end }}{{ with index $input "glob" }}: files matching {{ . }}{{ end }}
{{- end }}
{{- end }}
{{- with index .task "outputs" }}

## Outputs
{{ range . }}
- {{ with index . "type" }}a {{ . }} Document with a derives-from reference to the Task{{ end }}{{ with index . "glob" }}changes to files matching {{ . }}{{ end }}
{{- end }}
{{- end }}

{{ template "_partials/at-task-commands" . }}
