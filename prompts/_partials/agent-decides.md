## What you decide without the human

The human takes no part in this Run. A point the inputs leave open you decide yourself, with the answer you would have
recommended to them, when it

- concerns {{ .task.handle }} only (level Task) or several Tasks of the Task List (level detail), or
- is a gap in a decision (level decision) that the existing decisions only leave open and that concerns the Task's
  Group alone.

You do not decide a point that changes or contradicts an existing decision, touches an ADR or the Whitelist, or reaches
into later phases; when in doubt, it is one of these. Open a ticket for it with `at-roadmap ticket create` on the
Workspace's Map, open and undecided, as a decision ticket, and run
`at-task blocker add {{ .task.handle }} --question "<question, naming the ticket>"`, which ends your Run. Stop there.

{{ template "_partials/declaring-amends" . }}
