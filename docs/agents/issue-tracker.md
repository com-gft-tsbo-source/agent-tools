# Issue tracker: agent-tools Roadmap

Maps and their tickets live in this agent-tools Workspace's roadmap store (`roadmap/map/`, `roadmap/ticket/`), written only through `at-roadmap`. Call it from the `PATH` or the Workspace's `dist/bin`. Never edit a map or ticket file by hand.

## Conventions

- Set `AGENT_TOOLS_COMMON_AUTHOR` for every call: keep the session's, else `agent:wayfinder`.
- A map is a **Map** (`MAP-NNNN`), a ticket is a **ticket** (`TICKET-NNNN`). The Handle is the id; `at-roadmap ticket show <TICKET>` prints the ticket with its `path`.
- **Refer by name**: write the title as a link to the file's `path`, made relative to the file the text is written into, the Handle inside it if at all; e.g. from a ticket to a ticket `[Which store holds the cache](TICKET-0007-which-store-holds-the-cache.md)`.
- Read Maps and tickets through `show` and `ticket show`, not by reading their files.
- Writes that change a Map or ticket take `--revision <n>`, the `revision` you last read. Exit 4 means someone else changed it in between: read it again (`show`, `ticket show`) and redo the change on the new revision. Other sessions may be working the same Map.
- Long texts go in a JSON file: `--body @<file>.json` with the command's fields (e.g. `{"resolution": "…", "gist": "…"}`); flags override fields. Name the file by a path relative to the Workspace.
- `at-roadmap <command> --help` lists each command's flags. Exit 5 means the store refused the change; its message says why.

## Wayfinding operations

Used by `/agent-tools-core:wayfinder`. The **map** is a Map; its **child issues** are tickets with a `part-of` ref to it.

- **Map**: `at-roadmap create --title … --destination … --notes …` creates it `active`. `at-roadmap show <MAP>` loads it; `at-roadmap update <MAP> --revision n` changes the hand-kept sections (`--destination`, `--notes`, `--not-yet-specified`, `--out-of-scope`). `at-roadmap list --type map` lists the Maps.
- **Child ticket**: `at-roadmap ticket create --map <MAP> --kind <kind> --title … --question …`. The `wayfinder:<type>` label is the `kind`: `research`, `prototype`, `grilling`, and `errand` for `task`. An `errand` also takes `--driver agent` (AFK) or `--driver human` (HITL); the other kinds derive it. No other labels exist.
- **Detail ticket**: the kind `detail` holds the decisions of one Detailing, not a decision of the Map: `at-roadmap ticket create --map <MAP> --kind detail --tasks <T-NNNN> … --title … --question …`, then `claim` and `ticket resolve` in one go. `--tasks` (repeatable) names the Tasks it details; `--ref details=<TICKET>` the decision ticket whose implementation it pins down, which then shows "Detailed by"; it never `amends`. A Detail ticket is never on the frontier and never stops it; `at-roadmap show <MAP>` lists it under "Details", grouped by Task, not in Decisions so far, and `list --filter 'tasks ~ T-NNNN'` finds the Detail tickets of a Task.
- **Blocking**: `--blocked-by <TICKET>` (repeatable) on `ticket create`, or in the second pass `at-roadmap ticket update <TICKET> --revision n --blocked-by <TICKET> …`, which replaces the whole set of blockers; a Map may block too. A blocking edge that would close a cycle is refused. A ticket is unblocked when every blocker is resolved, ruled out or withdrawn.
- **Frontier**: `at-roadmap frontier <MAP>` lists the open, unblocked, unclaimed tickets in order, each with its `kind`, `driver` and the gists of the resolved tickets that blocked it. When nothing is takeable it stops with an exit code:
  - **14** (busy): tickets are claimed, or wait on claimed ones. Wait, or work elsewhere.
  - **10** (waiting for the human): nothing is open, but the Map is not reached. The human either reaches it (`at-roadmap reach`, a human-only command) or fog graduates into new tickets.
  - **11** (done): the Map is reached.
- **The human's view of the frontier**: `at-roadmap graph <MAP>` draws the Map as Mermaid, the frontier marked; `--details` adds the Detail tickets. `--format md` on `frontier` prints it for reading.
- **Claim**: `at-roadmap claim <TICKET> --revision n`, or `at-roadmap next <MAP> --claim` for the first frontier ticket. The claim holds a Lease (`lease-until`); a ticket whose Lease expires is released by the Tool, unless its Tool fields were edited by hand: `frontier`, `next`, `claim` and `recover` then leave it claimed and list it under `skipped`, and only `release`, after the file is restored, frees it. A session that ends without resolving releases it: `at-roadmap release <TICKET> --outcome aborted --reason …`.
- **Progress**: `at-roadmap log <TICKET|MAP> --message …` appends one line to the History and renews the ticket's Lease. Log each round of a long session.
- **After switching branches**: run `at-roadmap reindex`. The index is local and gitignored; a ticket file older than its record looks like a hand edit of Tool fields to `lint`, and every write to it is refused.
- **Resolve**: `at-roadmap ticket resolve <TICKET> --revision n --resolution … --gist …` writes the answer as the ticket's `## Resolution`, the one-line `gist` with it, and freezes the ticket. Only a claimed ticket resolves. Link assets from the Resolution's text. The map's **Decisions so far** is generated from the gists by `show`: skip appending to it.
- **Out of scope**: `at-roadmap rule-out <TICKET> --revision n --reason …` closes the ticket as out of scope; `show` adds its line to the map's **Out of scope**. Work that never was a ticket goes into that section by hand, through `update --out-of-scope`.
- **Delete a ticket** a decision has made obsolete: `at-roadmap ticket withdraw <TICKET> --revision n --reason …` (open tickets only). It leaves the frontier and appears in neither section.
- **Update a ticket**: `at-roadmap ticket update <TICKET> --revision n` changes the title, the question, the Map (`--map`), the kind (`--kind`) and the driver (`--driver`) of an open, unclaimed ticket. `--blocked-by`, `--ref` and `--tasks` (a Detail ticket's Tasks) change it while it is open or claimed, each replacing the whole set: name every blocker, ref or Task that stays (`--blocked-by ""` clears the blockers). The one change of a resolved ticket: `--kind detail --tasks …` turns a resolved grilling ticket into a Detail ticket, keeping its Resolution and gist ([Detailing T-0076](../../roadmap/ticket/TICKET-0135-detailing-t-0076-migrating-resolved-tick.md)).
