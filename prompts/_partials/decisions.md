{{- with index .task "decisions" }}

## Decisions so far

Settled for this Task in its Preflight or an earlier Run, oldest first, each with who decided (`user`: the human chose
something other than the proposal, else `agent`) and in which session (`grilling`: with the human, `detailing`:
without them). They hold for the rest of the Task: do not decide the same point again. Where two concern the same
point, the later one holds.
{{ range . }}
- [{{ index . "decided-by" }}, {{ .session }}] {{ .text }}
{{- end }}
{{- end -}}
