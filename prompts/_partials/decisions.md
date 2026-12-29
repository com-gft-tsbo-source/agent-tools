{{- with index .task "decisions" }}

## Decisions so far

Settled for this Task in its Preflight or an earlier Run, oldest first, each with who decided (`user`: the human chose
something other than the proposal, else `agent`) and in which session (`grilling`: with the human, `detailing`:
without them). `C<n>` is its entry in the section `## Clarifications` of the Task's file. The description says what to
build, a decision why. They hold for the rest of the Task: do not decide the same point again. Where two concern the
same point, the later one holds.
{{ range . }}
- {{ with .entry }}{{ . }} {{ end }}[{{ index . "decided-by" }}, {{ .session }}] {{ with .question }}{{ . }}
  Answer: {{ end }}{{ .answer }}
{{- with .reason }}
  Why: {{ . }}
{{- end }}
{{- end }}
{{- end -}}
