---
id: TICKET-01M8EGSPYB8J0XN4RAMKA57S3W
handle: TICKET-0043
type: ticket
title: No status field in the review submit refusal
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: depends-on
    handle: TICKET-0042
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: amends
    handle: TICKET-0042
kind: grilling
gist: the refusal of an unsubmitted Review Report carries no extra field; a problem's
  `status` is always the RFC 9457 status code.
resolved: 2026-11-27T12:48:31.609978200Z
---
# No status field in the review submit refusal

## Question

[Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md) (item 4) has the refusal's problem carry `status`, the Review Report's status. But `status` is the RFC 9457 member of every Problem, a required integer, and setting it to `draft` overwrites it, so the refusal no longer matches the Problem schema. Rename the field, drop it, or keep it?

## Resolution

Proposed by the agent, decided by the human while T-0015 was blocked on it. Amends [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md) (item 4). No new term, no ADR.

1. **No extra field**: the refusal carries none. Its detail names the status and, for a draft, the command to run next; nothing acts on the status by machine, since submitting a Review Report is the reviewer's act. The other refusals of `review submit` carry no fields either.
2. **`status` stays RFC 9457's**: a problem's `status` is always the integer status code; a Tool never puts a field of its own under that name.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/043-no-status-field-in-the-review-submit-refusal.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
