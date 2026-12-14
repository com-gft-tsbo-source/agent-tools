{{- $blockers := false }}
{{- range index .task "blockers" }}{{ if index . "answer" }}{{ $blockers = true }}{{ end }}{{ end }}
{{- $decisions := false }}
{{- range index .task "dialogue" }}{{ if .decisions }}{{ $decisions = true }}{{ end }}{{ end }}
{{- if and (not (index . "embedded")) (or $blockers $decisions) }}

## Answers of the human

The human answered these questions about this Task; the answers hold for the rest of the Task.
{{- if $blockers }}

### Blockers
{{ range $b := index .task "blockers" }}{{ with index $b "answer" }}
- {{ $b.id }}: {{ $b.question }}
  Answer: {{ . }}
{{- end }}{{ end }}
{{- end }}
{{- if $decisions }}

### Dialogue Decisions
{{- range index .task "dialogue" }}{{ if .decisions }}

#### {{ .entry }} ({{ .stage }})

{{ .decisions }}
{{- end }}{{ end }}
{{- end }}
{{- end -}}
