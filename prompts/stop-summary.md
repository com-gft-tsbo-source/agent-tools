{{- /* The Stop Summary of at-prompt-runner's loop, for the human; no Prompt. Its data: `stop`, the data of the event
`stopped` with its reason, `at` (when), `took` (how long the loop ran) and `again` (the command that goes on, with
the Group and the limits given by flag); `todo`, what the human has to do, each with the fields of its item, `step`
(which kind) and `commands`. */ -}}
# Stop Summary

The loop{{ with index .stop "group" }} over the Group {{ . }}{{ end }} stopped at {{ .stop.at }}:
{{- if and (eq .stop.cause "aborted-run") (eq .stop.reason "budget-limit") }} The usage or credit limit of the AI CLI ended a Run.
{{- else if eq .stop.cause "aborted-run" }} A Run was aborted.
{{- else if eq .stop.cause "repeated" }} The same step came again and again.
{{- else if eq .stop.cause "refused" }} A step was refused.
{{- else if eq .stop.cause "error" }} An error ended it.
{{- else }} {{ .stop.detail }}
{{- end }}

## What is done
{{ range .stop.runs }}
- {{ .run }}: {{ or (index . "task") (index . "ticket") }}{{ with index . "stage" }} {{ . }}{{ end }}, {{ .title }}: {{ .outcome }}{{ with index . "reason" }}, {{ . }}{{ end }}
{{- else }}
No Run was held.
{{- end }}
{{- $totals := .stop.totals }}
{{- if .stop.runs }}

Together {{ $totals.runs }} {{ if eq (printf "%v" $totals.runs) "1" }}Run{{ else }}Runs{{ end }} in {{ .stop.took }}
{{- with index $totals "cost-usd" }}, {{ . }} USD{{ end }}
{{- with index $totals "runs-without-cost" }} ({{ . }} without a reported cost){{ end }}
{{- with index $totals "tokens" }}{{ if or .input .output }}, {{ .input }} tokens in and {{ .output }} out{{ end }}{{ end }}.
{{- end }}

## What is blocked, and why
{{ $blocked := false }}
{{- range index .stop "waiting-for-human" }}{{ $blocked = true }}
- {{ .handle }}{{ with .title }}, {{ . }}{{ end }}: {{ with index . "blocker" }}Blocker {{ . }}: {{ end }}{{ .reason }}
{{- end }}
{{- range index .stop "disabled-groups" }}{{ $blocked = true }}
- {{ . }}: the Group is disabled, so its Tasks are not started
{{- end }}
{{- range index .stop "running" }}{{ $blocked = true }}
- {{ . }}: is being worked on elsewhere
{{- end }}
{{- range index .stop "claimed" }}{{ $blocked = true }}
- {{ . }}: is claimed, so somebody works on it
{{- end }}
{{- range index .stop "blocked" }}{{ $blocked = true }}
- {{ .handle }}: waits for {{ join ", " (index . "open-blockers") }}
{{- end }}
{{- range index .stop "skipped" }}{{ $blocked = true }}
- {{ .handle }}: {{ .reason }}
{{- end }}
{{- if has .stop.cause (list "aborted-run" "repeated" "refused" "error") }}{{ $blocked = true }}
- {{ .stop.detail }}
{{- end }}
{{- if not $blocked }}
Nothing.
{{- end }}

## What you have to do
{{ $placeholders := false }}
{{- range .todo }}{{ range .commands }}{{ if contains "<" . }}{{ $placeholders = true }}{{ end }}{{ end }}{{ end }}
{{- if $placeholders }}
In the commands, replace what stands in `<…>`; `<n>` is the revision a command before it shows or returns.
{{ end }}
{{- range .todo }}
{{- if index . "handle" }}
### {{ .handle }}{{ with index . "title" }}: {{ . }}{{ end }}
{{ end }}
{{ if eq .step "blocker" -}}
Answer the Blocker {{ .blocker }}: {{ .reason }}
{{- with index . "ticket" }}

It names {{ . }}. Decide that ticket first; or, to let the other Tasks go on before it is decided, make each Task it concerns wait for it with the second command, which replaces the tickets the Task awaits, and only then resolve the Blocker.
{{- end }}
{{- else if eq .step "review" -}}
Review the work. The second command writes a Review Report; to send the Task back, give it the verdict `changes-requested` and write into its file what has to change. The third command records what you wrote there and is not needed if you changed nothing; the last one submits the report.
{{- else if eq .step "approval" -}}
Its Preflight changed the Task. Read it and approve it.
{{- else if eq .step "draft" -}}
Complete the draft, then release it.
{{- else if eq .step "dialogue" -}}
Its Agent has questions for you. Hold the Dialogue in a session of your AI CLI, which follows the Prompt the command prints.
{{- else if eq .step "waiting" -}}
It {{ .reason }}. See to that first, or run the loop without the limit to one Group.
{{- else if eq .step "ticket" -}}
Decide the ticket ({{ .reason }}): in a session with an Agent, the second command, or on your own, by claiming and resolving it with the last two. The session needs a Prompt Template for it, the one it names or `ticket/<kind>` along the Template Search Path.
{{- else if eq .step "triage" -}}
The ticket is undecided and {{ .reason }}. Say for each Task whether it waits until the ticket is decided (the third command) or not (the fourth, with the reason); name in each command only the Tasks it is for. A Task that does not wait goes on with its inputs as they are, and has a new Preflight once the ticket is resolved. Or decide the ticket first{{ if ne (index . "ticket-status") "claimed" }}, in a session with an Agent, the last command{{ else }}; somebody has claimed it already{{ end }}.
{{- else if eq .step "agent-ticket" -}}
An Agent can work on this ticket ({{ .reason }}), but a loop over one Group starts none. Start its Run with the second command, which needs a Prompt Template for it, the one it names or `ticket/<kind>` along the Template Search Path; or decide the ticket on your own, by claiming and resolving it with the last two.
{{- else if eq .step "group" -}}
Create the Group, and the Task that details it.
{{- else if eq .step "plan" -}}
The Transformation Plan cannot be used: {{ .reason }}. Write one that supersedes it and approve it.
{{- else if eq .step "map" -}}
Nothing is left to work on: {{ .reason }}. The commands show the Map, add a ticket to it, and reach it.
{{- else if eq .step "disabled-group" -}}
Enable the Group if its Tasks are to go on.
{{- else if or (eq .step "running") (eq .step "claimed") -}}
Wait until the work on it has ended. If nobody works on it any more, it is released once its Lease has expired.
{{- else if eq .step "aborted-run" -}}
{{ $run := .run }}Find out why {{ $run }} was aborted and put it right.
{{- with index . "record" }}

Its record is `{{ . }}`; what the AI CLI printed is in `runs/{{ $run }}/`.
{{- end }}
{{- else if eq .step "usage-limit" -}}
The usage or credit limit of the AI CLI is reached. Wait until it resets, or raise it.
{{- else if eq .step "repeated" -}}
The same step comes again and again without a result. Read the records of its Runs in `runs/` and put right what keeps it from ending; the command shows where it stands.
{{- else if eq .step "refused" -}}
The step cannot be started. Put right what refuses it; the command shows where it stands.
{{- else if eq .step "error" -}}
Put the error right. The command tells whether it is gone.
{{- else if eq .step "limit" -}}
The loop kept to its limit. Go on, with another limit if you want, once you have looked at what is done. Each call counts from the start.
{{- else if eq .step "interrupted" -}}
You ended the loop. Go on whenever you want.
{{- else -}}
{{ with index . "reason" }}It {{ . }}.{{ else }}Tasks are left that nobody can act on now. The command lists them.{{ end }}
{{- end }}
{{ if .commands }}
```
{{ range .commands }}{{ . }}
{{ end }}```
{{ end }}
{{- end }}
{{- if .todo }}
### Then go on

```
{{ .stop.again }}
```
{{- else }}
Nothing.
{{- end }}
