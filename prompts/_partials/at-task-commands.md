Report only through these Agent Commands:

- `at-task start {{ .task.handle }} --revision <n>` starts your Run, unless a runner started it for you; `n` is the
  `revision` in the frontmatter of the Task's file.
- `at-task log {{ .task.handle }} --message "<what you did>"` records progress; use it after each step.{{ if eq (printf "%v" (index .task "human")) "false" }}
  A decision is recorded with `--decided-by`, `--session`, `--question` and `--reason` besides, as said above.{{ end }}
- `at-task blocker add {{ .task.handle }} --question "<question>"` asks the human and ends your Run. Use it when
  you cannot go on without a decision{{ if eq (printf "%v" (index .task "human")) "false" }} you may not make yourself{{ end }}.
- `at-task finish {{ .task.handle }} --summary "<one sentence>"` ends your Run once every output is written.
