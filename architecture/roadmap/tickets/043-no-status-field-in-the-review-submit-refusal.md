---
id: 043
title: No status field in the review submit refusal
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [42]
---

## Question

[Refusing an unsubmitted Review Report](042-refusing-an-unsubmitted-review-report.md) (item 4) has the refusal's problem carry `status`, the Review Report's status. But `status` is the RFC 9457 member of every Problem, a required integer, and setting it to `draft` overwrites it, so the refusal no longer matches the Problem schema. Rename the field, drop it, or keep it?

## Resolution

Proposed by the agent, decided by the human while T-0015 was blocked on it. Amends [Refusing an unsubmitted Review Report](042-refusing-an-unsubmitted-review-report.md) (item 4). No new term, no ADR.

1. **No extra field**: the refusal carries none. Its detail names the status and, for a draft, the command to run next; nothing acts on the status by machine, since submitting a Review Report is the reviewer's act. The other refusals of `review submit` carry no fields either.
2. **`status` stays RFC 9457's**: a problem's `status` is always the integer status code; a Tool never puts a field of its own under that name.
