---
id: TICKET-01MB66JMK5897CKFS1KSHFK83Q
handle: TICKET-0208
type: ticket
title: The review and the closing of a Group as special Tasks
status: resolved
revision: 3
created: 2026-12-31T14:03:04.169461471Z
updated: 2026-12-31T14:16:59.165006629Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: derives-from
    handle: TICKET-0070
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: derives-from
    handle: TICKET-0184
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: amends
    handle: TICKET-0070
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: amends
    handle: TICKET-0073
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
kind: grilling
gist: 'Review and closing get the templates `reviewer/review-group` and `meta/close-group`,
  a Workspace''s own steps in partials; the review creates the fix Tasks; `lint` warns
  when a detailed Group lacks one of the two or their order is wrong, opt-out `review-and-close:
  none`; checks in P8, templates in P9.'
resolved: 2026-12-31T14:16:59.159506615Z
---
# The review and the closing of a Group as special Tasks

## Question

Raised by the human after P7 (2026-12-31): should the Tasks that review and close a Group be special Tasks like the one that details it? By their `task-type` they already are ([Interaction Modes](TICKET-0183-interaction-modes.md) items 8 and 9, [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 3): `group-detail`, `group-review` and `group-close` keep the human under `supported`, have their own section in the Prompt under `automatic`, and `at-task lint` warns when a Group has two of one type. Two things are missing. The procedure: all three use `work-on-task`, so each Detailing writes the steps of review and closing into the descriptions again, from [Reviewing a phase](TICKET-0070-reviewing-a-phase.md) and [Closing P2](TICKET-0073-closing-p2.md); P9 plans `meta/detail-group` but no counterpart for the other two. The guarantee: nothing notices a Group without a review or a closing, or a Task added later that they do not wait for.

To decide:

1. Do review and closing get Prompt Templates of their own, next to `meta/detail-group`, and under which names (proposed: `reviewer/review-group` and `meta/close-group`)? What is the fixed procedure in them, and what stays in the Task's description?
2. How do the templates stay codebase-agnostic? The State line of `CLAUDE.md` and the phase table of VISION are this repository's; where do such steps of a Workspace go?
3. Which checks does `at-task lint` get: a detailed Group without a `group-review` or `group-close` Task, a review that does not depend on every ordinary Task, a closing that does not depend on the review and on the fix Tasks? How does it recognise a detailed Group and a fix Task, is each a warning or an error, and what about Groups from before `task-type` and Groups that need no review?
4. Who creates the two Tasks: the Detail Task, as now (proposed, since their inputs and dependencies are known only then), or `at-task group create` together with it?
5. When is it built: the templates in P9 with `meta/detail-group`, the checks there too or earlier?

A Document Type of its own for these Tasks was rejected in TICKET-0184 item 3 and is not reopened here. Expected to amend TICKET-0070 and TICKET-0184. Blocks nothing.

## Resolution

Grilled with the human on 2026-12-31; the rounds are in the History. Amends [Reviewing a phase](TICKET-0070-reviewing-a-phase.md) (items 3 and 7), [Closing P2](TICKET-0073-closing-p2.md) (the closing's steps become a template) and [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) (item 3, what `lint` checks). No new term, no ADR.

**The Prompts**

1. **Templates of their own**: `reviewer/review-group` and `meta/close-group`, next to `meta/detail-group`. The rules for working without the human, today in `prompts/_partials/group-task.md`, move into the three templates, and that partial goes.
2. **`reviewer/review-group` fixes the procedure** of [Reviewing a phase](TICKET-0070-reviewing-a-phase.md): the "done when" table with evidence, the drift, the findings with a proposed outcome each; every Task of the Group, those added later included, and every ticket resolved while building; the decisions Agents took without the human; the fix Tasks (item 5); what only the human can answer last, in one Blocker. The reviewer changes nothing in the work it reviews.
3. **`meta/close-group` fixes the procedure**: check that every fix Task is done; carry out the findings left to the closing; fill the Decision lines without touching the reviewer's verdicts, what came later under "After the review"; hand each deferred finding and each open ticket to a later Group; record who decided what, the human or an Agent; put the steps only the human may take into one Blocker at the end; finish with `lint` clean and the links checked. It details no other Group.
4. **The description keeps what is special** to the Group. The inputs are named by role: `criteria` is the file or Document with the "done when" list, here the phase file, elsewhere for example the Transformation Plan. The outputs name the review file.

**Who does what**

5. **The review Task creates the fix Tasks**, for the findings to be fixed in the Group. Each depends on the review Task, and the reviewer adds each to the `depends-on` of the closing. It settles the outcomes with the human before it creates any: in a session by going through the findings, in a headless Run through `consult`. Without the human it takes its own proposals. When the human still changes an outcome in the review of the review Task, they request changes and cancel the fix Task that falls away, and the reviewer takes it out of the closing's `depends-on`, since a cancelled Task never counts as done. (Rejected: the closing creates them in its Preflight; a session does it by hand between the two, as in P7, which the loop cannot.)
6. **The Detail Task creates the review and the closing**, as its last step, since their inputs, dependencies and the "done when" list are known only then. `at-task group create` creates no Task.

**The guarantee**

7. **Every detailed Group has both Tasks**, unless it opts out with the Group field `review-and-close: none`, absent by default and set with `group create` or `group update`. It is meant for Groups that consist only of Command Tasks. (Rejected: deriving it from the Tasks, since the answer would change silently with one more Task.)
8. **Who may opt out**: the human, and the Detail Task with the human. Without them the Detail Task may do so only when all ordinary Tasks of the Group are Command Tasks, recorded as a decision marked `agent`. This is a rule of `meta/detail-group`; the Tool does not enforce it.
9. **`at-task lint` warns**, never with an error, since a Group is incomplete while it is changed:
   - a review or a closing is missing: when the Group's own `group-detail` Task is `done` and the Group does not opt out. Groups from before `task-type` have no such Task and stay quiet;
   - the order is wrong: when the Group has a review or a closing, opted out or not, and the closing is not `done`. Every other Task of the Group is either before the review (the review depends on it) or after it (it depends on the review); the closing depends on the review and on every other Task. Indirect dependencies count, cancelled Tasks do not. So a fix Task needs no mark of its own.
10. **Agent Commands**: `at-task create`, `update` and `lint` become Agent Commands, since Prompt Templates may use no others and these three templates need them. `update` keeps refusing an Agent what is the human's. `cancel` stays a human command.

**A Workspace's own steps**

11. **One partial per template**, shipped empty, which a Workspace overrides along the Template Search Path; the templates themselves stay codebase-agnostic. This repository's own steps, such as the State line of `CLAUDE.md` and the phase table of VISION, go into a directory that is not shipped, such as `prompts-local/`, first in `template.search-path`, since its `prompts/` is what ships. The human approved this change of the config; it is made with the partials.

**When**

12. **P8** builds items 7, 9 and 10, as one small Task: Tool features come before the Prompts ([Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md) item 1). **P9** builds the templates and partials (items 1 to 5, 8 and 11). Until then the Detail Tasks of P8 and P8b write this procedure, the fix Tasks included, into the descriptions of the two Tasks.

## History

- 2026-12-31T14:03:04.109281070Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T14:09:47.667828224Z agent:griller log lifecycle — Round 1: Q1 Templates of their own [decision] — yes: reviewer/review-group and meta/close-group next to meta/detail-group; the rules of _partials/group-task.md move into the three templates and the partial goes; Q2 Who creates the fix Tasks [decision] — the review Task in its Run, one or more for the findings it proposes to fix, each depending on the review, added to the closing's depends-on; the human may change or cancel them; amends TICKET-0070 item 3; Q3 Who creates the review and closing Tasks [decision] — the Detail Task as its last step, group create unchanged; Q4 Does every detailed Group need both [decision] — by default yes, but with an opt-out (the human's choice against the proposal), useful for Groups consisting only of non-agent Tasks; its form is open; Q5 The order lint checks [decision] — every other Task is before the review or after it, the closing depends on the review and every other Task, transitively, cancelled Tasks left out
- 2026-12-31T14:12:13.023115024Z agent:griller log lifecycle — Round 2, all as proposed: Q6 The form of the opt-out [decision] — a Group field review-and-close: none, absent by default, for both Tasks; lint still checks the order of either one that exists; non-agent Tasks means Command Tasks; Q7 Who may opt out [decision] — the human, the Detail Task with the human, and without them only when all ordinary Tasks are Command Tasks, recorded as an agent decision; a rule of meta/detail-group, not enforced by the Tool; Q8 What reviewer/review-group fixes [decision] — the procedure of TICKET-0070, every Task and ticket of the Group, the Agents' decisions, the fix Tasks, one Blocker last; inputs by role (criteria), the review file by outputs; Q9 What meta/close-group fixes [decision] — fix Tasks done, remaining findings, Decision lines without touching verdicts, After the review, deferred findings and open tickets to later Groups, who decided, one Blocker last, lint and links; Q10 Where a Workspace's own steps go [decision] — a partial per template, shipped empty, overridden through the Template Search Path; this repository's own in an unshipped directory such as prompts-local/, first in template.search-path (config change approved by the human); Q11 Which Groups lint checks [decision] — warnings only; missing when the Group's own group-detail Task is done and there is no opt-out; order while the closing is not done; Q12 When it is built [decision] — lint checks and opt-out in P8 as one small Task, templates and partials in P9, until then the Detail Tasks of P8 and P8b write the procedure into the descriptions
- 2026-12-31T14:14:38.382869259Z agent:griller log lifecycle — Round 3, both as proposed: Q13 at-task create, update and lint are not Agent Commands [decision] — all three get marked, cancel stays human, part of the P8 Task of Q12; Q14 When the human decides a finding differently [decision] — the reviewer settles the outcomes with the human before it creates any fix Task, in the session or through consult in a headless Run, without the human it takes its own proposals; a later change of mind goes through changes-requested, cancel and corrected dependencies, since a cancelled Task never counts as done; refines Q2, amends TICKET-0070 item 3
- 2026-12-31T14:14:39.506182987Z agent:griller log lifecycle — Closing: the human confirmed the shared understanding after 3 rounds (Q1 to Q14, all at the level decision); nothing parked, no open questions. The ticket is not claimed or resolved by this session
- 2026-12-31T14:16:57.033956224Z r2 agent:wayfinder [open → claimed] claim lifecycle — claimed
- 2026-12-31T14:16:59.160492421Z r3 agent:wayfinder [claimed → resolved] ticket resolve content — resolved
