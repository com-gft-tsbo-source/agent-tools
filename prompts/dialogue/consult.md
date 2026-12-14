---
kinds: [migration, creation, documentation]
requires: [task.handle, task.title, task.revision, task.stage]
agent-commands: [at-task dialogue, at-task resume, at-task log, at-task blocker add]
---
{{- $task := .task.handle -}}
{{- $stage := "Execute" }}{{ if eq .task.stage "preflight" }}{{ $stage = "Preflight" }}{{ end -}}
# Dialogue on {{ $task }}: {{ with index .task "display" }}{{ . }}{{ else }}{{ .task.title }}{{ end }}

{{ $task }} awaits the human: its {{ $stage }} Run met questions only the human can answer and asked them with
`consult`, which ended the Run. This session is no Run: hold the Dialogue with the human, record it in the Task, and
hand the Task back to its {{ $stage }}. Do not work on the Task itself; its next Run does that with the Decisions.

## 1. Read where the Run stopped

Read the open Dialogue entry and the History below, the Prompt of the {{ $stage }} at the end, and the work the Run
left in the Workspace: the files and Documents the History and the progress name. Look facts up yourself; ask the
human only for decisions.
{{- template "_partials/human-answers" . }}
{{- with .consulted.entry }}

## The Dialogue {{ .entry }}
{{- with .questions }}

### Questions

{{ . }}
{{- end }}
{{- with .progress }}

### Progress

{{ . }}
{{- end }}
{{- range .rounds }}

### Round {{ .round }} — {{ .instant }} {{ .author }}

{{ .text }}
{{- end }}
{{- with .decisions }}

### Decisions

{{ . }}
{{- end }}
{{- end }}

## The History since the Task entered its {{ $stage }}

{{ range .consulted.history }}- {{ . }}
{{ end }}
## 2. Hold the Dialogue

Call the Skill tool with `agent-tools-core:grilling` (not another plugin's grilling) and hand it {{ $task }} as its
subject, purpose "dialogue", and the questions, the progress and the Prompt below as its frame. The questions seed
its design tree; rounds already recorded above are settled, so go on from the frontier they leave. A question that
reaches beyond the Task (another Task, a decision of the Roadmap) is no Dialogue: raise it with
`at-task blocker add {{ $task }} --question "<question>"` and stop.

Record each round as soon as the human has answered it: write the questions and the answers to a file and run
`at-task dialogue {{ $task }} --entry <file>`. The session ends when the frontier is empty and the human confirms the
shared understanding.

## 3. Record the Decisions and resume

Write the Decisions in full to a file, since the next Run reads only them, and run
`at-task dialogue {{ $task }} --entry <file> --decisions`. Then run `at-task resume {{ $task }} --revision <n>`, `n`
being the `revision` in the frontmatter of the Task's file ({{ .task.revision }} when this Prompt was rendered): it
returns the Task to its {{ $stage }}, {{ if eq .task.stage "preflight" }}`draft`{{ else }}`open`{{ end }}, ready for its next Run.

If the human wants the Task back without Decisions, they run
`! at-task resume {{ $task }} --revision <n> --reason "<why>"` themselves.

## The Prompt of the {{ $stage }}

{{ .consulted.prompt }}
