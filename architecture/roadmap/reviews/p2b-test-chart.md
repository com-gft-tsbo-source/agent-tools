# P2b test chart

The wayfinder test chart of T-0046, as [A tracker doc for the wayfinder skill](../tickets/060-a-tracker-doc-for-the-wayfinder-skill.md), [Detailing P2b](../tickets/076-detailing-p2b.md) item 8 and [Detailing the wayfinder test chart](../tickets/108-detailing-the-wayfinder-test-chart.md) decide. On 2026-11-27 the human charted a small Roadmap on the topic "a small CLI that keeps a personal reading list" with the adapted `agent-tools-core` skills. The scratch Workspace was `C:\Users\tsbo\Projects\p2b-test-chart`, and the Tools ran from this repository's `dist/bin`. The human worked one ticket of each kind through it, ruled one ticket out and withdrew one. `agent:author` prepared the Workspace and wrote this report from three sources: the scratch store, the nine Claude Code transcripts under `~/.claude/projects/C--Users-tsbo-Projects-p2b-test-chart/` (including the research subagent's), and the human's remarks. Every time below is UTC. No skill, no tracker doc and nothing of this repository's Roadmap was changed.

## Run

### Preparation

| Step | What happened |
|------|---------------|
| `.claude/settings.json` | Written as 108 item 3 says: `extraKnownMarketplaces` named this repository as a `directory` source, and `enabledPlugins` held `agent-tools-core@agent-tools`. Claude Code 2.1.302 ignored it: no marketplace, plugin or skill appeared. See finding 1. The human later deleted the file. |
| `start-session.ps1` | The execution policy refused it ("die Ausführung von Skripts auf diesem System deaktiviert"). `start-session.cmd` does the same job and replaced it in every session: `dist\bin` first on the `PATH`, `AGENT_TOOLS_COMMON_AUTHOR` cleared, `claude` started in the Workspace. |
| Plugin install | The human ran `/plugin`, then Marketplaces → Add Marketplace with the repository's Windows path, then installed `agent-tools-core` only, at "just for this folder". That wrote `.claude/settings.local.json` with `enabledPlugins` and added the marketplace user-wide. The transcript shows eight `/plugin` calls between 07:54 and 08:25. |

### Sessions

| # | Session | Time | Typed | Result |
|---|---------|------|-------|--------|
| 1 | `2cff6c92` | 08:32 | `/agent-tools-core:wayfinder` | It found no Workspace, told the human to run setup and stopped (107 item 9). |
| 2 | `8f203615` | 08:33–08:34 | `/agent-tools-core:setup-matt-pocock-skills` | It asked two questions in one prompt: "create `.agent-tools/`?" and "CLAUDE.md or AGENTS.md?". Then it wrote an empty `.agent-tools/`, `docs/agents/issue-tracker.md`, `docs/agents/domain.md` and the `## Agent skills` block in `CLAUDE.md`. Finding 15. |
| 3 | `07dc3f31` | 08:37–08:49 | `/agent-tools-core:wayfinder "a small CLI that keeps a personal reading list"` | Two grilling rounds, one on the Destination and one breadth-first. `CONTEXT.md` gained Reading List, Item and Reading State. MAP-0001 was created at r1 and updated at r2, with one `log` holding both rounds. TICKET-0001 to 0005 were created, then wired in a second pass. A background subagent ran the research for TICKET-0001: claim, three `log`s, NOTE-0001 created and submitted as `agent:researcher`, `ticket resolve`. The closing message named NOTE-0001 as awaiting approval. |
| 4 | `ff1c42b0` | 08:57–09:03 | `/agent-tools-core:wayfinder MAP-0001 TICKET-0002` | Grilling ran three rounds, each logged, plus a closing entry with "Parked: none", then `ticket resolve`. At the human's request it created TICKET-0006 (errand, `--driver agent`) and TICKET-0007 (the title auto-fetch fog, graduated), set TICKET-0005 `--blocked-by TICKET-0002 --blocked-by TICKET-0006` and cleared Not yet specified (Map r3). |
| 5 | `5b9ec582` | 09:08–09:10 | `/agent-tools-core:wayfinder MAP-0001 TICKET-0006` | The errand: it wrote `prototypes/sample-reading-list.json` with 20 Items, logged twice and resolved. |
| 6 | `758b0930` | 09:14 | `agent-tools-core:wayfinder MAP-0001 TICKET-0005`, without the slash | The Skill tool refused (`disable-model-invocation`), and the model told the human to type the slash command. |
| 7 | `2135ad4a` | 09:14–09:35 | `/agent-tools-core:wayfinder MAP-0001 TICKET-0005` | The prototype. It asked where the prototype should go, and the human chose `prototypes/` in the Workspace (107 item 7). It built `prototypes/PROTOTYPE-command-surface.html`, logged three times and resolved. At the human's request it then ruled TICKET-0007 out with a `reason`. |
| 8 | `be4176dc` | 09:43–09:50 | `/agent-tools-core:wayfinder MAP-0001`, then the steering text from T-0046 | It claimed the first frontier ticket, TICKET-0003, at once and grilled two rounds with the human, both logged. After the human objected, it ran `release TICKET-0003 --outcome aborted --reason "Claimed in error; …"`. It then created TICKET-0008, "How the CLI identifies an Item", and ran `ticket withdraw TICKET-0008 --revision 1 --reason "Already decided by 'Which commands the CLI offers and how they point at an Item' (TICKET-0005): …"`. |
| 9 | — | 09:57 | `at-doc approve NOTE-0001 --revision 3` as `human:tsbo` | NOTE-0001 was approved. `at-spec approve` refuses it: "NOTE-0001 is a research-note, which at-spec does not cover. Use at-doc approve NOTE-0001." Finding 16. |

No `at-*` call in the transcripts exited with 4 or 5, and no Map or ticket file was edited by hand. The exits 1 and 2 that did occur came from the shell (finding 18).

### Final state

`at-roadmap list --all --format fields:handle,kind,status,title`:

| handle      | kind      | status       | title                                                         |
| ----------- | --------- | ------------ | ------------------------------------------------------------- |
| MAP-0001    |           | active       | Reading List CLI                                              |
| TICKET-0001 | research  | resolved     | How candidate stacks install as a personal command on Windows |
| TICKET-0002 | grilling  | resolved     | Which fields an Item carries and which Reading States exist   |
| TICKET-0003 | grilling  | open         | Which language and CLI framework the tool is built with       |
| TICKET-0004 | grilling  | open         | Where and in what format the Reading List is stored           |
| TICKET-0005 | prototype | resolved     | Which commands the CLI offers and how they point at an Item   |
| TICKET-0006 | errand    | resolved     | Write a sample Reading List of about 20 Items                 |
| TICKET-0007 | grilling  | out-of-scope | Whether adding an Item by URL auto-fetches its page title     |
| TICKET-0008 | grilling  | withdrawn    | How the CLI identifies an Item                                |

`at-doc list`: NOTE-0001 "Installing a personal CLI on Windows 11 per stack" is `approved`, by `agent:researcher`, approved by `human:tsbo`. `at-roadmap frontier MAP-0001` lists only TICKET-0003 (blocked by the resolved TICKET-0001). The Map's Decisions so far holds the four generated gists of TICKET-0001, 0002, 0005 and 0006. Its Out of scope holds the hand-kept line on sync and the generated line of TICKET-0007 with its reason. TICKET-0008 appears in neither section. `at-roadmap graph MAP-0001` draws TICKET-0001 to 0007, with TICKET-0003 as `frontier` and TICKET-0007 dashed as `out_of_scope`. The withdrawn TICKET-0008 is not drawn.

`at-roadmap lint` reports one error (finding 17):

```
{"severity": "error", "document": "TICKET-0004",
 "message": "hand edit of Tool fields: revision (recorded '1'); every write is refused until they are restored."}
```

### Paths that did not occur

- The stop codes 14 (busy), 10 (waiting for the human) and 11 (done).
- Exit 4 on a stale revision.
- An expired Lease.
- `reach`.
- A rejected Research Note.
- Grilling parking a point, beyond the id-reuse question the errand handed back.

What T-0045's dry run checked mechanically was not provoked again (108 item 11).

## Did not fit

1. **Installing the plugin**, from 108 item 3 (`extraKnownMarketplaces` in the scratch Workspace's `.claude/settings.json`). Claude Code registered no marketplace from that file, so `enabledPlugins` had nothing to resolve. The working route was `/plugin` → Add Marketplace, which is always user-wide, and then an install at "just for this folder", which writes `.claude/settings.local.json`. The test did not check whether the project scope works once the marketplace is registered. Nothing in the repository says how `agent-tools-core` gets installed.
2. **"One wayfinder session"** (060's "done when", 076 item 8) against wayfinder's "**never resolve more than one ticket per session**, with the exception of research tickets". The test took eight Claude Code sessions in one sitting; 108 item 2 had already read it that way.
3. **Charting yields no errand, no rule-out and no withdraw by itself.** It made one research, three grilling and one prototype ticket. The errand, the graduated fog that was then ruled out, and the duplicate that was withdrawn all came from the human's steering. Each of those paths then worked. The skill is not wrong here: a `task` "earns its place by unblocking a decision". But a test of "one ticket of each kind" has to plan the steering.
4. **An out-of-scope point from charting was lost.** The breadth round decided "Q6 export/import — out of scope" (Map History, 08:42:17), but the Map's Out of scope holds only the sync line from the Destination round. Step 3 says to log the decisions and "place those points", but it does not say that out-of-scope answers of the breadth round become Out of scope lines.
5. **The research subagent's author and logging.** 107 items 11 and 12 say research subagents write as `agent:researcher` and do not log. Wayfinder's prompt to the subagent (08:42:49) said "Set AGENT_TOOLS_COMMON_AUTHOR=agent:wayfinder for every at-roadmap call" and "Log progress on the ticket … as you go". So the claim, three `log`s and the resolve of TICKET-0001 are by `agent:wayfinder`; only the `at-doc` calls are by `agent:researcher`. The adapted wayfinder says only "Keep the `AGENT_TOOLS_COMMON_AUTHOR` the session has set; if none is set, set `AGENT_TOOLS_COMMON_AUTHOR=agent:wayfinder`", and its Research tickets section names neither the author nor the logging.
6. **The research skill inside a subagent.** `agent-tools-core:research` opens with "Spin up a **background agent** to do the research". The subagent, which already was that agent, ignored this and did the research itself. The wording assumes the caller is the parent.
7. **Grilling's author.** The grilling rounds on TICKET-0002 and TICKET-0003 were logged as `agent:wayfinder`. Grilling says "Keep the `AGENT_TOOLS_COMMON_AUTHOR` the session has set; if none is set, set `agent:griller`", and 106 says "the session's author or `agent:griller`". The session had none set; wayfinder prefixed its own calls with `agent:wayfinder`, and grilling counted that as "the session's". The wording does not decide this case.
8. **Three conventions for links in the store.**
   - The tracker doc's "Refer by name" (`[…](roadmap/ticket/TICKET-0007-….md)`) and prototype rule 6 ("by its path relative to the Workspace root") link from the Workspace root. TICKET-0001's Resolution (`docs/research-note/NOTE-0001-….md`) and TICKET-0005's (`prototypes/PROTOTYPE-command-surface.html`) follow that, so both are broken when the ticket file is opened in `roadmap/ticket/`.
   - The generated Decisions so far and Out of scope lines link relative to the Map's file (`../ticket/TICKET-0001-….md`).
   - TICKET-0006's Resolution, again by wayfinder, links relative to its own file (`../../prototypes/sample-reading-list.json`).
9. **The tracker doc on `ticket update`** describes it as changing "the title and the question of an open, unclaimed ticket" and names `--blocked-by` only under Blocking ("second pass"). Rewiring an existing ticket after a resolution needed `--help` (08:58–09:03), which also showed that `--blocked-by` replaces the whole set.
10. **Graduating fog without the Map as subject.** On request, wayfinder graduated "title auto-fetch" into TICKET-0007 and chose its kind (grilling), its blocker (TICKET-0005) and its question on its own. It did not confirm them with the human, did not hand the Map to grilling as subject (107 item 4: "applies … when a session works the Map itself or graduates fog") and logged nothing on the Map. The Map's History shows only "r3 … updated not-yet-specified".
11. **Where an errand puts its files.** The errand's question, written by wayfinder in session 4, carried "Store it in the Workspace or a scratch directory, not on a branch", which is prototype rule 6's wording. The errand session then created a top-level `prototypes/` without asking. Nothing in wayfinder says where an errand's output goes.
12. **No way to work the Map itself.** "Work through the map" without a ticket says "you pick the next decision, not the user", and step 2 claims "before any work". A session meant to maintain the Map (create and withdraw a ticket) therefore claimed TICKET-0003, grilled two rounds with the human and had to be stopped and released by hand. The two rounds stay logged on an open ticket. 106 item 11 and 107 item 4 speak of "a session [that] works the Map itself", but the skill offers no entry to it.
13. **`release` speaks of a Run.** `at-roadmap release --help` says "Return a claimed ticket to open after its Run ended", but a Claude Code session has no Run (107 item 3). The model used it correctly anyway.
14. **Grilling looked outside the Workspace.** For TICKET-0003, grilling gathered facts itself instead of through "a sub-agent with a fresh context window". It ran `go`/`cargo`/`python`/`node --version` and `ls ~/Projects`, grepped the `go.mod` of unrelated projects of the human, and cited them in the question ("Two of your projects … are Go, and one uses Cobra").
15. **Setup skipped its drafts.** Step 3 says "Show the user a draft of: the `## Agent skills` block … the contents of `docs/agents/issue-tracker.md` and `docs/agents/domain.md`. Let them edit before writing." Setup wrote straight after one question and asked the Workspace and file-choice questions in one prompt, although step 2 says "One section, one answer, then the next". Its closing message also named diagnosing-bugs, tdd, codebase-design and code-review, which are not in `agent-tools-core`.
16. **Approving the Note.** 107 item 6 says "The human approves the Note afterwards", and wayfinder's closing message names the Notes awaiting approval, but nothing names the command. `at-spec`, the human's Frontend, refuses a `research-note`, so the human needs `at-doc approve`.
17. **A lint error on TICKET-0004 without a hand edit.** The file is at r2, and its History says "r2 agent:wayfinder — updated blocked-by". The index's frontmatter also has revision 2, but the index's `written` record still has revision 1, so `lint` reports a hand edit and every write to TICKET-0004 is refused. The transcripts show no concurrent writer: the three `ticket update --blocked-by` calls for 0003, 0004 and 0005 ran one after another in one PowerShell process (08:42:35–39), and the research subagent's first call came at 08:42:51. The same sequence in a fresh Workspace lints clean. The roadmap logs in `.agent-tools/logs/` are empty.
18. **The shell in the scratch sessions.**
    - The Bash tool there is Cygwin, so `/c/...` paths failed. `cygpath -w` mapped `/c/` into the Git installation, so a `ticket resolve --body @…` call failed with exit 2 ("--body names 'C:\Program Files\Git\c\Users\…\res.json', which does not exist"), and the `&&` chain before it skipped the round-3 and closing `log`s, which the model then noticed and redid.
    - Every call ends with "claude-…-cwd: No such file or directory" and exit 1, so a real failure looks the same as a harmless one.
    - The Research Note body could not be written through a heredoc (exit 2), so the subagent assembled the file from `head`, Write and .NET `WriteAllText` before `at-doc revise`.
    - None of this is the skills' wording.
19. **Reading the store by hand.** Several sessions read ticket files with `cat`/`sed` instead of `ticket show`. This is not forbidden, since the tracker doc forbids only editing, but it bypasses the tracker doc's tool path.

## Proposed follow-ups

Proposed, not made. The human decides each in T-0046's review: what must be fixed before the migration (T-0047) becomes a new p2b Task, and the rest goes to the P2b review (T-0048).

1. Document the install of `agent-tools-core` in `architecture/README.md` (`plugins/` lines): add the marketplace through `/plugin` (user-wide), then install at project or local scope. Check whether the project scope works once the marketplace is known. Stop relying on `extraKnownMarketplaces`.
2. Amend 060's "done when" to "one sitting of sessions" through a ticket, as 108 already reads it. No skill change.
3. None for the skills. A later test or the migration's sessions should plan the steering for kinds that charting does not produce by itself.
4. Wayfinder, charting step 3: out-of-scope answers of steps 1 and 2 become Out of scope lines, not only History.
5. Wayfinder, Research tickets: the subagent's prompt sets `agent:researcher` for every call (`at-roadmap` too) and does not log, as 107 items 11 and 12 decide.
6. Research: when the skill runs as the research agent itself (a wayfinder subagent), skip "Spin up a background agent" and do the research directly.
7. Decide whose author grilling's rounds carry when wayfinder calls it: `agent:wayfinder` (the caller's) or `agent:griller`. Then make wayfinder's handover pass it explicitly.
8. One link convention for bodies in the store: relative to the file, as the generated lines and `RelativeLinks` already do. Amend the tracker doc's "Refer by name", prototype rule 6 and 107 item 7 accordingly, and check that the migration (T-0047) writes the same.
9. Tracker doc: name `--blocked-by` under "Update a ticket" and say that it replaces the whole set.
10. Wayfinder: graduating fog confirms the new ticket's kind, blockers and question with the human and logs one line on the Map, or hands the Map to grilling as 107 item 4 says.
11. Wayfinder, Ticket Types: say where a `task`'s files go (the Workspace, or a scratch directory on the human's word), as prototype rule 6 does for prototypes.
12. Wayfinder: an entry for working the Map itself without claiming a ticket (creating, graduating, withdrawing, ruling out), as 106 item 11 and 107 item 4 assume.
13. `at-roadmap release --help`: "after its Run ended or its session stopped", or no mention of a Run.
14. Grilling: facts come from the Workspace through a sub-agent; anything outside the Workspace only with the human's consent.
15. Setup: make step 3's drafts and step 2's one-section-at-a-time binding; the closing message names only the skills of `agent-tools-core`.
16. Wayfinder's closing message names `at-doc approve <NOTE> --revision n` for each Note awaiting approval; or `at-spec` covers `research-note`, to be decided.
17. A coder Task before the migration: find why `written` kept revision 1 for TICKET-0004 (the write record in `common`'s `DocumentStore` or the roadmap index), with the scratch Workspace's `.agent-tools/index/roadmap.json` as evidence, and make `lint` and the writes recover. The migration writes many Documents in a row.
18. None for the skills. Possibly a line in the tracker doc: pass `--body` files by a path relative to the Workspace.
19. None, or one line in the tracker doc: read Maps and tickets through `show` and `ticket show`.
