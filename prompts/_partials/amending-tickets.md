{{- with index . "amending" }}

## Tickets that amend what the Task builds on

Each amends a ticket the Task has as an input or names in its description. A resolved one holds over the ticket it
amends: read it with the inputs. One that is still undecided is listed only because the human said that the Task does
not wait for it, for the reason given: work by the inputs as they are, and do not anticipate its decision.
{{ range . }}
- {{ .title }} ({{ .path }}), {{ .status }}, amends {{ join ", " .amends }}{{ with index . "reason" }}; not waited for: {{ . }}{{ end }}
{{- end }}
{{- end -}}
