---
id: TICKET-01M8EGSPYG5BXHBDVG7NTDS4R4
handle: TICKET-0090
type: ticket
title: Group vars raise every member
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGMYVQBT8H3AESJQHZ
    rel: depends-on
    handle: TICKET-0089
  - id: TICKET-01M8EGSPYGMYVQBT8H3AESJQHZ
    rel: amends
    handle: TICKET-0089
kind: grilling
gist: 'T-0053: the merged `vars` count, so a Group var change raises every member;
  only a title change raises selectively.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Group vars raise every member

## Question

Working on T-0053 against [Detailing group update revisions](TICKET-0089-detailing-group-update-revisions.md) found that the ticket contradicts itself. Item 1 compares a member's whole render, its merged `vars` included, and every member inherits the Group's `vars` (`show` and the Prompt carry them), so a change of a Group var changes every member's rendered definition. Item 10 expects a test "a var change raises only the members using it".

## Resolution

Decided by the human on 2026-11-25 on the Blocker of T-0053. Amends [Detailing group update revisions](TICKET-0089-detailing-group-update-revisions.md) (item 10). No new term, no ADR.

1. **Item 1 stands**: the merged `vars` count. A change of a Group var (set, changed or unset) raises every member of the Group, whether or not its fields or body use the var: Prompt Templates read `vars.*`, and `show` lists them, so what a member's reader sees has changed. Comparing only the rendered fields and the body was rejected: a Prompt Template using `vars.x` would change without a raise.
2. **The tests of item 10** become: a var change raises every member, with the History line; a `--title` change raises only the members using `.group.title`, and a member not using it keeps its revision; the other tests stay.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/090-group-vars-raise-every-member.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
