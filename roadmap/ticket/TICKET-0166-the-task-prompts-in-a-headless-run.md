---
id: TICKET-01MAQB1BTFTE8YT0DGGAJWKP68
handle: TICKET-0166
type: ticket
title: The Task Prompts in a headless Run
status: open
revision: 3
created: 2026-12-25T19:32:24.531786224Z
updated: 2027-01-01T22:41:20.750817475Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: derives-from
    handle: TICKET-0143
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: amends
    handle: TICKET-0143
kind: grilling
---
# The Task Prompts in a headless Run

## Question

Raised in the Preflight of T-0126 (2026-12-25); to be decided in P9, before the first real Agent Runs. The Preflight Prompt (prompts/preflight-task.md) is written for a session with the human: it has the Agent grill the human, wait for the approval and go on with the Execute Run in the same session. Started by at-prompt-runner, each Stage is its own Run without a human: the Agent should end after the Preflight Run and ask through consult, as the Consult Level allows, of which neither the Preflight Prompt nor work-on-task speaks. TICKET-0143 item 5 left both templates unchanged and passes task.consult in the Prompt data for P9. How do the Prompts tell a headless Run from a session, and what do they say in each?

Added from the P7 review (finding 13, REVIEW-0159 finding 1): the same question for the Prompt of the reviewing Agent (prompts/review-task.md). It says 'This session is no Run of the Task', which is untrue in a review Run that at-prompt-runner starts (TICKET-0197 item 3). What does review-task say in a headless review Run and what in a session?

## History

- 2026-12-25T19:32:24.472245357Z r1 agent:coder ticket create content — created
- 2026-12-31T13:45:17.254245409Z r2 agent:meta ticket update content {question} — updated
- 2027-01-01T22:41:20.746839262Z r3 agent:coder ticket update content {ref} — updated
