{{- $findings := false }}
{{- range $o := index .task "outputs" }}{{ with index $o "type" }}{{ if eq . "finding" }}{{ $findings = true }}{{ end }}{{ end }}{{ end }}
{{- if $findings }}

## Findings

Write each Finding through at-doc; it stays a draft until `finish`, which checks and approves it.
{{- range $o := index $.task "outputs" }}{{ with index $o "type" }}{{ if eq . "finding" }}
{{- with index $o "kind" }}

For the Finding of kind {{ . }}:

1. `at-doc schema finding --kind {{ . }}` shows the fields and the items a {{ . }} Finding must have.
2. `at-doc create --type finding --title "<title>" --field kind={{ . }} --ref derives-from={{ $.task.handle }}` creates
   the draft and returns its path; write the Finding in that file.
{{- else }}

For the Finding without a given kind:

1. `at-doc schema finding` lists the Finding Kinds; choose one (`note` if none fits) and run
   `at-doc schema finding --kind <kind>` for its fields and items.
2. `at-doc create --type finding --title "<title>" --field kind=<kind> --ref derives-from={{ $.task.handle }}` creates
   the draft and returns its path; write the Finding in that file.
{{- end }}
3. Leave it a draft: `finish` approves it, so do not submit it for review.
4. Before `finish`, run `at-doc lint <its Handle>` and fix every error; `finish` runs the same check.
{{- end }}{{ end }}{{ end }}
{{- end -}}
