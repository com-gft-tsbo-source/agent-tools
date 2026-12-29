{{- $type := index .task "task-type" }}
{{- if eq (printf "%v" (index .task "human")) "false" }}
{{- if eq $type "group-detail" }}

## The detailing of a Group without the human

- Derive the Group's Tasks yourself, within the limits below.
- Open tickets of the Map that the Group has to settle stay the human's. Look for them first, before you create any Task:
  `at-roadmap list --type ticket --filter "status = open or status = claimed"`. If there are any, name them all in one
  Blocker, `at-task blocker add {{ .task.handle }} --question "<the tickets and what the Group needs of each>"`, and stop.
{{- else if eq $type "group-review" }}

## The review of a Group without the human

Where the description leaves the outcome of a finding to the human, you accept the outcome you propose
(fix, defer or accept) yourself. Write it beside the finding as decided by the Agent, and record it as a decision, one
call per finding. A finding whose outcome is beyond the limits below stays open for the human, with a ticket and a
Blocker.
{{- else if eq $type "group-close" }}

## The closing of a Group without the human

- Where the outcome of a finding is still open, you accept the proposed one (fix, defer or accept) yourself, write it
  beside the finding as decided by the Agent, and record it as a decision, one call per finding.
- Steps only the human may take, such as approving an ADR or a Transformation Plan, go into one Blocker at the end: do
  everything else first, then name them all, each with the command the human runs, in one
  `at-task blocker add {{ .task.handle }} --question "<the steps>"`. The Run after its answer checks them and finishes.
{{- end }}
{{- end -}}
