---
id: REVIEW-01M8Y4FG4TQA1JQPPSH35ADS0H
handle: REVIEW-0079
type: review-report
title: Review of T-0077
status: approved
revision: 3
content-revision: 2
created: 2026-12-03T14:21:05.051607900Z
updated: 2026-12-03T14:31:59.898156200Z
author: human:tsbo
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: reviews
    handle: T-0077
    revision: 8
verdict: approved
approved:
  by: human:tsbo
  at: 2026-12-03T14:31:59.898156200Z
  revision: 3
---
# Review of T-0077

These are the decisions to the findings of T-0077 in @architecture/roadmap/reviews/phase-3-review.md:

1. **README's Tools table lacks the P3 commands of `task`, `roadmap` and `review`, and lists `reopen-to` as a command.** Source: Done when 10, Drift rows 1–2. Proposed: **fix in P3**, in T-0078 or a docs Task before it. Reason: Done when 10 names the table; three rows.
   Decision: Accepted as proposed.
2. **`CONTEXT.md` lags P3: seven entries outdated, the P3 terms missing.** Source: Done when 10, Drift rows 3–7. Proposed: **fix in P3**, in a docs Task before T-0078; the human picks which of Preflight Pin, Preflight Run, Execute Run, ticket wait, `awaiting-approval` and `waiting-for-human` become terms (the tickets said "No new term", the code and docs use them as terms). Reason: Done when 10 asks `CONTEXT.md` to match the terms used, and Agents read it as the vocabulary.
   Decision: Accepted as proposed.
3. **`import-batch` writes a Detail ticket whose `tasks` name no Task.** Source: Done when 3, Drift row 15. A dry run and the real run of `"tasks":["T-0099"]` exit 0; `lint` then reports an error. Proposed: **fix in P3**: call `Writes.tasks()` in `Imports`, with a test; name `tasks` in `ImportedDocument.fields`; the article and the Handle of Drift row 18 go along. Reason: 0126 item 3 decides the same rules on `import-batch`, and the contract claims them.
   Decision: Accepted as proposed.
4. **`preflight-task` tells the human to approve with a revision that is always one too low.** Source: Done when 4, Drift row 12. Proposed: **fix in P3**: "with `n` the revision `finish` wrote", with a test assertion on the rendered text. Reason: every approval after a `refine` runs into exit 4 first; it happened in this Task's own Preflight.
   Decision: Accepted as proposed.
5. **`create --draft`'s help predates the default Preflight.** Source: Drift row 13. Proposed: **fix in P3**: say that every Task with a prompt gets the Preflight unless the human omits it, and that `--draft` alone is released by its Preflight Run. Reason: the help contradicts `approve`'s refusal.
   Decision: Accepted as proposed.
6. **`reopen-to` is undocumented in the help.** Source: Done when 4, Drift row 14. Proposed: **fix in P3** with one sentence in `at-task review submit` and `at-review create` help; **defer to P3b** a dedicated `--reopen-to` flag. Reason: the feature works but nobody finds it.
   Decision: Accepted as proposed.
7. **`VISION.md` still says one Blocker halts processing, linking ADR-0003.** Source: Drift row 8. Proposed: **fix in P3**, in T-0078. Reason: VISION is where the big picture lives, and ADR-0010 is approved.
   Decision: Accepted as proposed.
8. **ADR-0011 says `at-task` reads only a ticket's status through `resolve`; the Pin also reads its revision and History through `ticket show`.** Source: Done when 1, Drift row 11. Proposed: **accept**, recording that "reads … never writes" is the principle and the exact read is decided in 0129. Reason: an approved ADR changes only by `supersede`, a review cycle for one clause; the principle holds.
   Decision: Accepted as proposed.
9. **`at-task lint` says `done` "implies" `stage execute`.** Source: Done when 9, Drift row 16. Proposed: **fix in P3**: "stores stage execute, which its status done does not carry", one string and its assertion in `TaskStatusCliTest`. Reason: the message misstates 0132 item 2 on every Task finished before T-0082.
   Decision: Accepted as proposed.
10. **`CLAUDE.md` omits `refine` from the Agent Commands.** Source: Drift row 9. Proposed: **fix in P3**, in T-0078 with the "State:" line. Reason: one word in the line every session reads first.
    Decision: Accepted as proposed.
11. **The tracker doc understates `ticket update`.** Source: Drift row 10. Proposed: **fix in P3**, one line in `docs/agents/issue-tracker.md`. Reason: wayfinder sessions read it to know what they may do.
    Decision: Accepted as proposed.
12. **The phase file's Scope still says `reopen --to`.** Source: Drift row 19. Proposed: **fix in P3**, in T-0078. Reason: 0122 item 9 decided it; the closing Task writes the phase file anyway.
    Decision: Accepted as proposed.
13. **Done when 6 names T-0078 and T-0079, which have not had their Preflight.** Source: Done when 6, Drift row 20. T-0078 runs it when handed out; T-0079 moved to `p3b` by the human (126193f) and runs it there. Proposed: **accept**, recorded in the Status line. Reason: the mechanism holds them (`open/waiting · preflight`, `draft`); seven other Tasks are the evidence, T-0076 three times.
    Decision: Accepted as proposed.
14. **The phase file does not name T-0080, T-0081, T-0083 or the tickets 0123, 0124, 0130, 0135, 0136.** Source: Drift row 21. Proposed: **accept**, listed in the Status line by T-0078. Reason: each has its ticket or its Task's record; they were added after the Detailing.
    Decision: Accepted as proposed.
15. **0126 and 0127 stayed `grilling` although their text says "T-0076 migrates it".** Source: Done when 8, Drift row 22. Proposed: **accept**. Reason: 0136 and T-0076's classification decide it; `lint` is clean.
    Decision: Accepted as proposed.
16. **TICKET-0133 (Adding one input with refine) and TICKET-0134 (A Detail ticket naming a Task as a precondition) belong to no phase.** Source: Drift row 24. Proposed: **fix in P3**, in T-0078: name both in a later phase file, the human picking it (both suggest P3b, beside the Quality check). Reason: as [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md) decides.
    Decision: Accepted as proposed.
17. **The P3b phase file lists `waiting-for-human` as its work and misses 0121 item 2 and 0132 items 5 and 7.** Source: Drift row 23. Proposed: **defer to P3b**: T-0078 names them in the P3b phase file, T-0079 details them. Reason: P3b's scope, not P3's work.
    Decision: Accepted as proposed.
18. **`next` gives an input-glob wait the reason "awaits TICKET-NNNN".** Source: Done when 7, Drift row 17. Proposed: **defer to P3b**. Reason: the shape is the decided one; the wording can mislead the human, who finds no `awaits` on the Task.
    Decision: Accepted as proposed.
19. **Six Tasks keep a leftover `stage`.** Source: Done when 9. Proposed: **accept**. Reason: the repair on the next write is what 0132 item 3 decides; `lint` exits 0.
    Decision: Accepted as proposed.
20. **An `update` of a precondition also sends an `awaiting-approval` Task to `draft`.** Source: Done when 5, Drift row 27. Proposed: **accept** as a deliberate extension of 0120 item 7. Reason: tested, and the template relies on it.
    Decision: Accepted as proposed.
21. **A Task's own output can make its Pin stale.** Source: Done when 5. T-0076's migration changed TICKET-0126, an input; after a Blocker its next start (r16) saw "TICKET-0126 r3→r4" and ran the Preflight a third time. Proposed: **defer to P3b**, through a new ticket on MAP-0001: whether a Task's own writes count. Reason: as decided by 0120 item 5, but it costs a Run each time.
    Decision: Accepted as proposed.
22. **History's `{fields}` are flag names (`ref`), not frontmatter keys (`refs`).** Source: Done when 2. Proposed: **accept**. Reason: 0122 item 3 says "changed fields" only; nothing reads them for meaning.
    Decision: Accepted as proposed.
23. **Help and javadoc cite Detailing tickets of this repository's Tasks.** Source: Drift row 25. Proposed: **defer to P3b**: decide whether help texts cite only decision tickets. Reason: harmless here, meaningless in another Workspace.
    Decision: Accepted as proposed.
24. **Small drift**: T-0073's description (md table, `blocker` field) and the test name `TaskCliTest$ReviewSubmit#reopenToOpenIsTheDefault`, which sets `reopen-to: open` explicitly. Source: Drift row 26; Done when 4. Proposed: **accept**. Reason: the deviations were approved in REVIEW-0073; the default is covered by the changes-requested tests.
    Decision: Accepted as proposed. 
