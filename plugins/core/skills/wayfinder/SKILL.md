---
name: wayfinder
description: Plan a huge chunk of work (more than one agent session can hold) as a shared map of decision tickets on your issue tracker, and resolve them one at a time until the way to the destination is clear.
disable-model-invocation: true
---

A loose idea has arrived, too big for one agent session, and wrapped in fog: the way from here to the **destination** isn't visible yet. Wayfinding is about finding that way, not charging at the destination. This skill charts the way as a **shared map** on the repo's issue tracker, then works its **decision tickets** (questions whose resolution is a decision, not slices of a build to execute) one at a time until the route is clear.

The destination varies per effort, and naming it is the first act of charting: it shapes every ticket. It might be a spec to hand off and iterate on, a decision to lock before planning starts, or a change made in place like a data-structure migration. The map is domain-agnostic: engineering work, course content, whatever fits the shape.

## Plan, don't do

Wayfinder is **planning** by default: each ticket resolves a decision, and the map is done when the way is clear, with nothing left to decide before someone goes and does the thing. The pull to just do the work is usually the signal you've reached the edge of the map and it's time to hand off. An effort can override this in its **Notes**, carrying execution into the map itself, but absent that, produce decisions, not deliverables.

## Refer by name

Every map and ticket is an issue, so it has a **name**: its title. In everything the human reads (narration, the map's Decisions-so-far), refer to it by that name, never by a bare id, number, or slug. A wall of `#42, #43, #44` is illegible; names read at a glance. The id and URL don't vanish; a name wraps its link, but they ride _inside_ the name, never stand in for it.

## The Map

The map is a single issue on this repo's issue tracker, the canonical artifact. Its tickets are child issues of the map.

The map is an **index**, not a store. It lists the decisions made and points at the tickets that hold their detail; a decision lives in exactly one place, its ticket, so the map never restates it, only gists it and links.

**Where the map, its child tickets, blocking, and frontier queries physically live is tracker-specific.** The issue tracker should have been provided to you. If not, or if there is no agent-tools Workspace (a directory with `.agent-tools/`), tell the user to run `/agent-tools-core:setup-matt-pocock-skills` and stop. Consult the tracker doc's "Wayfinding operations" section for how _this_ repo expresses them.

### The map body

The whole map at low resolution, loaded once per session. Open tickets are **not** listed: they are open child issues, found by query.

```markdown
## Destination

<what reaching the end of this map looks like: the spec, decision, or change this effort is finding its way to. One or two lines; every session orients to it before choosing a ticket.>

## Notes

<domain; skills every session should consult; standing preferences for this effort>

## Decisions so far

<!-- the index: one line per closed ticket, enough to judge relevance, then zoom the link for the detail the ticket holds -->

- [<closed ticket title>](link): <one-line gist of the answer>

## Not yet specified

<!-- see "Fog of war": in-scope fog you can't ticket yet; graduates as the frontier advances -->

## Out of scope

<!-- see "Out of scope": work ruled beyond the destination; closed, never graduates -->
```

### Tickets

Each ticket is a **child issue** of the map; the tracker's issue id is its identity. Its body is the question, sized to one 100K token agent session:

```markdown
## Question

<the decision or investigation this ticket resolves>
```

Each ticket carries a type, one of `research`, `prototype`, `grilling`, `task` (see [Ticket Types](#ticket-types)); the tracker doc says how it is stored. The type is the only label a map and its tickets carry: they are decisions, not implementation work.

A session **claims** a ticket through the tracker's claim, **first**, before any work, so concurrent sessions skip it. An open, unclaimed ticket is takeable.

Blocking uses the tracker's **native** dependency relationship, never a body convention: the tracker's graph of the map renders the frontier _visually_, so the human sees what's takeable without opening the map. A ticket is **unblocked** when every ticket blocking it is closed; the **frontier** is the open, unblocked, unclaimed children, the edge of the known.

The answer isn't part of the body; it's recorded on resolution (see [Work through the map](#work-through-the-map)). Assets created while resolving a ticket are linked from the issue, by a path relative to the ticket's file, not pasted in.

## Ticket Types

Every ticket is either **HITL** (human in the loop, worked _with_ a human who speaks for themselves) or **AFK**, driven by the agent alone. A HITL ticket only resolves through that live exchange; the agent never stands in for the human's side of it (a grilling agent that answers its own questions has broken this).

- **Research** (AFK): Reading documentation, third-party APIs, or local resources like knowledge bases to surface a fact a decision waits on. Resolved by a subagent that calls the Skill tool with "agent-tools-core:research". Use when knowledge outside the current working directory is required.
- **Prototype** (HITL): Raise the fidelity of the discussion by making a cheap, rough, concrete artifact to react to (an outline, a rough take, a stub, or UI/logic code) by calling the Skill tool with "agent-tools-core:prototype". Links the prototype as an asset. Use when "how should it look" or "how should it behave" is the key question.
- **Grilling** (HITL): Conversation. The default case. Always call the Skill tool twice, for "agent-tools-core:grilling" and "agent-tools-core:domain-modeling", handing grilling the ticket (see [Handing over to grilling](#handing-over-to-grilling)).
- **Task** (HITL or AFK): Manual work that must happen before a _decision_ can be made: nothing to decide, prototype, or research, but the discussion is blocked until it's done. Signing up for a service so its API can be judged, provisioning access, moving data so its shape can be seen. This is the one type that _does_ rather than decides, and it earns its place by unblocking a decision, not by delivering the destination. The agent drives it alone where it can (AFK); otherwise it hands the human a precise checklist (HITL). Resolved when the work is done; the answer records what was done and any resulting facts (credentials location, new URLs, row counts) later tickets depend on.

## Fog of war

The map is _deliberately_ incomplete: don't chart what you can't yet see. Beyond the live tickets lies the **fog of war**: the dim view of decisions and investigations you can tell are coming but can't yet pin down, because they hang on questions still open. Resolving a ticket clears the fog ahead of it, graduating whatever's now specifiable into fresh tickets, one at a time, until the way to the destination is clear and no tickets remain.

The map's **Not yet specified** section is where that dim view is written down: the suspected question, the area to revisit later. It's the undiscovered frontier _toward_ the destination: everything here is in scope, just not sharp enough to ticket. Write as loosely or as fully as the view allows; it doubles as a signpost for collaborators reading where the effort is headed.

**Fog or ticket?** The test is whether you can state the question precisely now, _not_ whether you can answer it now.

- **Ticket when** the question is already sharp, even if it's blocked and you can't act on it yet.
- **Not yet specified when** you can't yet phrase it that sharply. Don't pre-slice the fog into ticket-sized pieces: it's coarser than a ticket, and one patch may graduate into several tickets, or none, once the frontier reaches it.

**Not yet specified** excludes what's already decided (Decisions so far), what's already a live ticket, and what's out of scope (the next section).

## Out of scope

Fog only ever gathers _toward_ the destination. The destination fixes the scope, so work beyond it is **out of scope**: it isn't fog, and it doesn't belong in **Not yet specified**. It gets its own **Out of scope** section on the map: work you've consciously ruled out of _this_ effort. Scope, not sharpness, lands it here.

Out-of-scope work never graduates (the frontier stops at the destination), so it returns only if the destination is redrawn, and then as a fresh effort, not a resumption.

Ruling something out of scope is a scoping act, not a step on the route. When a ticket that already exists turns out to sit past the destination (mis-scoped in while charting, or exposed by a resolution), **rule it out** through the tracker (a ruled-out ticket is unambiguously off the frontier) and leave one line in the **Out of scope** section: the gist plus why it's out of scope, linking the ticket (where the tracker generates that line, the reason you rule it out with is the line). It stays out of **Decisions so far**, which records the route actually walked; a scope boundary isn't a step on it.

## Invocation

Three modes, told apart by the call. Whichever, **never resolve more than one ticket per session**, with the exception of research tickets.

- `/agent-tools-core:wayfinder <loose idea>`: [Chart the map](#chart-the-map).
- `/agent-tools-core:wayfinder [<MAP>] <TICKET>` or `/agent-tools-core:wayfinder [<MAP>] next`: [Work through the map](#work-through-the-map).
- `/agent-tools-core:wayfinder <MAP>`, or the call alone: [Tend the map](#tend-the-map).

### Chart the map

User invokes with a loose idea.

1. **Name the destination.** Call the Skill tool twice, for "agent-tools-core:grilling" and "agent-tools-core:domain-modeling", to pin down what this map is finding its way to: the spec, decision, or change. The destination fixes the scope, so it's settled first.
2. **Map the frontier.** Grill again, **breadth-first** this time: fan out across the whole space rather than deep on any one thread, surfacing the open decisions and the first steps takeable now. **If this surfaces no fog** (the way to the destination is already clear, the whole journey small enough for one session), you don't need a map. Stop and ask the user how they'd like to proceed.
3. **Create the map**: Destination and Notes filled in, Decisions-so-far empty, the fog sketched into **Not yet specified**. Grilling in steps 1 and 2 had no map to record on, so log one entry on the new map with the decisions that named the destination and the points grilling parked, and place those points (see [Parked points](#parked-points)). What steps 1 and 2 ruled beyond the destination is a decision, not a parked point: write each as a line in **Out of scope** (the tracker's `update --out-of-scope`), not only into that entry.
4. **Create the tickets you can specify now** as child issues of the map, then wire blocking edges in a **second pass** (issues need ids before they can reference each other). Write cross-references in that pass too, with real ids: a placeholder `#<n>` auto-links to an unrelated issue. Wiring sorts them into the frontier and the blocked; everything you can't yet specify stays in the fog: the **Not yet specified** section. Each grilling or prototype ticket declares what it amends (see [What a ticket amends](#what-a-ticket-amends)).
5. **Fire the research subagents.** For each `research` ticket you just created, spin up a subagent with a fresh context window that calls the Skill tool with "agent-tools-core:research" to resolve it in parallel (see [Research tickets](#research-tickets)). It pushes no branch: its findings go into the ticket's resolution.
6. Stop with the closing message (see [Research tickets](#research-tickets)): charting is one session's work; it hand-resolves nothing.

### Work through the map

User invokes with a ticket (its Handle or link, alone or after its map's) or with the word `next` (alone or after a map's Handle). A ticket alone names its map: the map it is `part-of`. A map with a ticket of another map is refused.

1. Load the **map**: the low-res view, not every ticket body. With `next`, step 2 comes first: load the map of the ticket it claimed.
2. Choose the ticket. If the user named one, use it and **claim it** through the tracker (`at-roadmap claim <TICKET> --revision n`) before any work. With `next`, claim the first frontier ticket through the tracker in one step: `at-roadmap next <MAP> --claim`, or `at-roadmap next --claim` over every active map. When it stops because nothing is takeable (14, 10 or 11), tell the user what the stop means, as the tracker doc's "Frontier" puts it, and stop; on 10 also name the two ways on: tending the map (`/agent-tools-core:wayfinder <MAP>`) to graduate fog, or the human reaching it (`at-roadmap reach`). Never switch to tending by yourself.
3. First settle the other tickets that amend the same ones, if the claim lists any (see [What a ticket amends](#what-a-ticket-amends)). Then resolve it as the type the ticket carries (see [Ticket Types](#ticket-types)). Read the type, not just the body: the body never states the type. **Zoom as needed**: fetch the full body of any related or closed ticket on demand; call the Skill tool for whichever skills the `## Notes` block names, fully qualified (`agent-tools-core:<name>`). If in doubt, call the Skill tool twice, for "agent-tools-core:grilling" and "agent-tools-core:domain-modeling".
4. Check which done Tasks the answer reaches (see [What a ticket amends](#what-a-ticket-amends)), then record the resolution: write the answer as the ticket's **resolution** with its one-line gist, which **closes** it, and **append a context pointer** to the map's Decisions-so-far (skip that where the tracker doc says it is generated).
5. Add newly-surfaced tickets (create-then-wire); graduate any fog the answer has made specifiable, confirming each new ticket with the user as [Tend the map](#tend-the-map) step 3 says, clearing each graduated patch from **Not yet specified** so it lives only as its new ticket. If the answer reveals that a ticket (this one or another) sits beyond the destination, **rule it out of scope** rather than resolving it on the route. If the decision invalidates other parts of the map, update or delete those tickets.

### Tend the map

User invokes with a map only (its Handle or link), or with nothing. Tending maintains the map: it claims nothing and resolves nothing.

1. **Choose the map.** The named one. Without one, the map of the ticket `at-roadmap next` (without `--claim`) returns; when it stops with 14 or 10, the first active map in creation order (`at-roadmap list --type map --filter 'status = active'`); when it stops with 11, tell the user that every map is reached or none is active, name charting (`/agent-tools-core:wayfinder <idea>`) and stop. Name the map you chose, title and Handle, and go on.
2. **Show it**: load the map and its frontier (`at-roadmap frontier <MAP> --format md`). Ask the user what to do: create, wire or update tickets, graduate fog, withdraw a ticket or rule it out of scope, change the hand-kept sections.
3. **Grill on the map**: hand grilling the map as subject (see [Handing over to grilling](#handing-over-to-grilling)), also for a change the user asks for directly, so each change is a logged round with its reason. Graduating fog confirms each new ticket's type, blockers, question and [what it amends](#what-a-ticket-amends) with the user before creating it. Place what grilling parks (see [Parked points](#parked-points)).
4. **Write the confirmed changes**: new tickets create-then-wire; clear each graduated patch from **Not yet specified** so it lives only as its new ticket.
5. Stop. Tending fires no research subagents: name the research tickets it created in your closing message, for a later `next` to resolve.

The user may run unblocked tickets in parallel, so expect other sessions to be editing the tracker concurrently.

## In an agent-tools Workspace

The tracker is the Workspace's roadmap store, written through `at-roadmap` (from the `PATH` or the Workspace's `dist/bin`) as the tracker doc says. Keep the `AGENT_TOOLS_COMMON_AUTHOR` the session has set; if none is set, set `AGENT_TOOLS_COMMON_AUTHOR=agent:wayfinder` for every call. Research subagents act as `agent:researcher` instead (see [Research tickets](#research-tickets)). A session in Claude Code has no Run: claim, log and resolve without `--run`. A session that stops without resolving its ticket releases the claim (`release --outcome aborted` with the reason).

### Handing over to grilling

When a HITL ticket or the map needs the human's decisions, call the Skill tool with "agent-tools-core:grilling" and pass, as its "Starting a session" asks:

- the **subject**: the ticket's Handle, or the map's when the session tends it (see [Tend the map](#tend-the-map));
- the **purpose**: "work the ticket", or "build the roadmap" for the map;
- the **frame**: the map, the resolved tickets the ticket rests on (the gists the frontier lists) and whatever the map's Notes name;
- the **author**: this skill's own, the session's `AGENT_TOOLS_COMMON_AUTHOR` or else `agent:wayfinder`, so the subject's History reads as one actor.

Grilling records each round on the subject itself; it never claims or resolves, that stays with this skill. While charting (steps 1 and 2) there is no map yet: grill without a subject, and log the outcome on the map once step 3 has created it.

### What a ticket amends

A grilling or prototype ticket names the decided tickets whose decision it may change or whose gap it fills, or says that there are none; the tracker refuses it otherwise. The Tasks that build on a ticket it names then wait for the human's triage, so a missing one lets work go on that the decision may overturn, and a needless one holds it up.

- **Finding them**: start with the tickets the question names, rests on or came out of; then go through the map's Decisions so far for others on the same subject, and open each candidate. It is amended when a possible answer would make a sentence of its Resolution untrue or incomplete; a ticket that is only background is linked in the text, not amended. Follow its "Amended by" lines and name the later ticket too where that holds the sentence. Confirm the answer with the user as you confirm the question.
- **The other tickets that amend the same ones**: `claim`, `next` and `ticket show` list them under `also-amending`. Before any other question of the session, ask about each, with your recommendation: is that one decided first (release this ticket and take that one), does this one wait for it (`ticket update --blocked-by`, then release the claim), or are the two independent? One that is decided already is read and taken as settled, or the contradiction is named. Log the answer on the ticket. Skip one that `blocked-by` or an answer in the History settles already.
- **The done Tasks the answer reaches**: once the answer stands and before you write the Resolution, which freezes the ticket, run `at-task affected <TICKET>`. Add a ticket the answer turned out to amend first (`ticket update --ref`, naming every ref that stays). For each Task listed as done, tell the user whether its result still holds, and propose a follow-up Task where it does not. The Resolution names the follow-up Tasks the user agreed to, or says that none is needed. Tasks that are not done find the decision in their own Preflight.

### Parked points

Grilling hands back the points it parked. Propose a place for each and let the human confirm the list before you write anything:

- a question sharp enough now and inside the destination: an open **ticket** (create, then wire);
- in scope but not yet sharp: **fog** in **Not yet specified**;
- beyond the destination: a line in **Out of scope**, written by hand since it never was a ticket;
- a point contradicting a decision already made (a resolved ticket, an approved ADR): an open **ticket** that reopens it.

### Research tickets

The subagent's prompt names the ticket's Handle, says that the subagent is the research agent, and tells it to set `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` for every call, `at-roadmap` included, and not to log. Each research subagent claims its own ticket, then resolves it through "agent-tools-core:research", which writes a Research Note (with a `derives-from` ref to the ticket) and submits it. The subagent then resolves the ticket with a short answer that links the Note in its text, and a gist; the ticket gets no ref of its own to the Note. Approving the Note is the human's: in the message that ends the session, name each submitted Note with `at-doc approve <NOTE> --revision n`, and the research tickets whose subagent has not finished yet.

### Logging and prototypes

Grilling logs its own rounds. On a prototype or task ticket, log one line per round of the human's reactions or per step of the work, which also keeps the claim alive. A prototype or a task's files stay in the Workspace, or in a scratch directory on the human's word (ask before you build), never on a branch; the resolution links them.
