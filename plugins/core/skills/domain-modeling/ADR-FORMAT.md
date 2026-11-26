# ADR Format

ADRs are Documents of the Workspace's doc store, in `docs/adr/`, named by Handle (`ADR-0007`). They are written only through `at-doc`, never by hand: `at-doc` numbers them, creates `docs/adr/` and keeps their status (draft, review, approved, superseded). All ADRs of a Workspace are in this one store; a decision that belongs to one context names that context in its title or its Context paragraph.

## Writing one

1. Run `at-doc create --type adr --title "<short title of the decision>"`. Add `--ref derives-from=<Handle>` for the ticket or Task that drives the decision and `--ref depends-on=<ADR Handle>` for each ADR it builds on, whenever you know them. It returns the Handle, the path and the revision.
2. Fill in the body of that file along the skeleton's comments: the context, what was decided, and why. A few sentences are enough; replace the comments with your text.
3. Record the edit with `at-doc revise <Handle> --revision <n>`, `n` being the revision you last read.
4. Submit it with `at-doc submit <Handle> --revision <n>` and report the Handle. Approving it is the human's.

A draft or reviewed ADR you change the same way: edit the file, `revise`, and `submit` again if it was sent back. An approved ADR is never edited; the human replaces it with `supersede <Handle> --revision <n>`, which starts a new draft you fill in as above.

## Body

```md
# {Short title of the decision}

{1-3 sentences: what's the context, what did we decide, and why.}

## Considered Options

## Consequences
```

That's it. An ADR can be a single paragraph. The value is in recording *that* a decision was made and *why*, not in filling out sections.

## Optional sections

Only fill these when they add genuine value. Most ADRs leave them empty.

- **Considered Options**: only when the rejected alternatives are worth remembering
- **Consequences**: only when non-obvious downstream effects need to be called out

## When to offer an ADR

All three of these must be true:

1. **Hard to reverse**: the cost of changing your mind later is meaningful
2. **Surprising without context**: a future reader will look at the code and wonder "why on earth did they do it this way?"
3. **The result of a real trade-off**: there were genuine alternatives and you picked one for specific reasons

If a decision is easy to reverse, skip it: you'll just reverse it. If it's not surprising, nobody will wonder why. If there was no real alternative, there's nothing to record beyond "we did the obvious thing."

### What qualifies

- **Architectural shape.** "We're using a monorepo." "The write model is event-sourced, the read model is projected into Postgres."
- **Integration patterns between contexts.** "Ordering and Billing communicate via domain events, not synchronous HTTP."
- **Technology choices that carry lock-in.** Database, message bus, auth provider, deployment target. Not every library: just the ones that would take a quarter to swap out.
- **Boundary and scope decisions.** "Customer data is owned by the Customer context; other contexts reference it by ID only." The explicit no-s are as valuable as the yes-s.
- **Deliberate deviations from the obvious path.** "We're using manual SQL instead of an ORM because X." Anything where a reasonable reader would assume the opposite. These stop the next engineer from "fixing" something that was deliberate.
- **Constraints not visible in the code.** "We can't use AWS because of compliance requirements." "Response times must be under 200ms because of the partner API contract."
- **Rejected alternatives when the rejection is non-obvious.** If you considered GraphQL and picked REST for subtle reasons, record it; otherwise someone will suggest GraphQL again in six months.
