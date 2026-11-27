---
id: TICKET-01M8EGSPYN4A94R6JEHBCRYW99
handle: TICKET-0108
type: ticket
title: Detailing the wayfinder test chart
status: resolved
revision: 1
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-11-27T12:48:31.701850900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFT9J2BDBPT2S64PNG
    rel: depends-on
    handle: TICKET-0060
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYNEZQYWBKRSCV12WPX
    rel: depends-on
    handle: TICKET-0107
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0046: one sitting of several Claude Code sessions in a scratch Workspace
  outside the repository, one per ticket; plugin at project scope, a launcher puts
  `dist/bin` on the `PATH`; setup is part of the test; a reading-list CLI as the topic;
  the report draws on the store, the transcripts and the human''s remarks, its findings
  decided in T-0046''s review.'
resolved: 2026-11-27T12:48:31.631499800Z
---
# Detailing the wayfinder test chart

## Question

Detailing T-0046, which meets the "done when" of [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) as [Detailing P2b](TICKET-0076-detailing-p2b.md) item 8 decides. Open: who runs the wayfinder session, given that an Agent of this repository works in this Workspace and wayfinder and setup carry `disable-model-invocation: true`; how "one wayfinder session" fits the skill's rule "never resolve more than one ticket per session" ([Detailing the setup, wayfinder and prototype adaptation](TICKET-0107-detailing-the-setup-wayfinder-and-protot.md) keeps it); how the plugin is installed from the local marketplace and how the sessions find `at-roadmap` and `at-doc`, which are not on the `PATH`; whether setup is part of the test; the topic; where the scratch Workspace lives and how long; what the report draws on, its form and where its follow-ups go; what happens when a skill blocks; which paths the test forces; the inputs.

## Resolution

> Amended by [Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md): item 3: `extraKnownMarketplaces` did not register the marketplace; `agent-tools-core` is installed through `/plugin` (marketplace user-wide, plugin at local scope), as `architecture/README.md` documents.

Grilled with the human on 2026-11-26. Details [Detailing P2b](TICKET-0076-detailing-p2b.md) item 8 and amends it and [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md): "one wayfinder session" is one sitting with the human of several Claude Code sessions. No new term, no ADR.

1. **Two places**: T-0046's Agent (`agent:author`) works in this repository: it starts the Task, prepares the scratch Workspace, tells the human what to run, records with `at-task log` and waits while the human runs the wayfinder sessions there (no blocker, the human is present). Afterwards it reads the scratch store and the sessions' transcripts and writes the report.
2. **One sitting, several sessions**: the skill's rule stands: one charting session, then one session per ticket (research, prototype, grilling, errand). 060's "one wayfinder session" is read as one sitting of about four to six Claude Code sessions; the conflict of wording is a finding of the report, 060's text is not changed beyond this note.
3. **Plugin at project scope**: the Agent writes `.claude/settings.json` into the scratch Workspace with `extraKnownMarketplaces` (this repository's directory as the source) and `enabledPlugins` (`agent-tools-core@agent-tools`). Nothing is installed at user scope; this repository's sessions stay unchanged.
4. **A launcher**: the Agent writes `start-session.ps1` into the scratch Workspace; it puts this repository's `dist/bin` first on the `PATH` and starts `claude`. It sets no `AGENT_TOOLS_COMMON_AUTHOR`, so the skills' defaults (`agent:wayfinder`, `agent:researcher`, `agent:griller`) are exercised.
5. **Setup is part of the test**: the scratch Workspace starts empty, apart from items 3 and 4. The human first calls `/agent-tools-core:wayfinder`, which must tell them to run setup and stop (107 item 9); then runs `/agent-tools-core:setup-matt-pocock-skills`, which creates `.agent-tools/`, `docs/agents/issue-tracker.md` and the `## Agent skills` block.
6. **The topic** is fixed, its tickets are not: "a small CLI that keeps a personal reading list". Charting finds the tickets; the description names only which must appear: one of each kind (`research` answered with a Research Note, `prototype`, `grilling`, `errand`), one ruled out, one withdrawn. The human steers when charting misses one (possible tickets: which open book-metadata API and on what terms; the reading states and their transitions; what counts as finished or abandoned; a sample data file; syncing with commercial services ruled out; a duplicate withdrawn).
7. **The scratch Workspace** is `C:\Users\tsbo\Projects\p2b-test-chart`, outside this repository and no git repository. The human deletes it after T-0046's review is approved, not the Agent. The report quotes what it relies on (`show`, `frontier`, `graph` output, Handles), so nothing depends on the directory.
8. **Sources of the report**: the scratch store (`at-roadmap show`, `graph`, the History, `at-doc show` of the Note), the Claude Code transcripts of the scratch sessions (`~/.claude/projects/` under the scratch Workspace's encoded path, `*.jsonl`), and the human's remarks, asked for once the sessions are done. The transcripts show where the skills' wording led the model astray, which the store cannot show.
9. **The report** `architecture/roadmap/reviews/p2b-test-chart.md` is plain Markdown in the manner of `phase-2-review.md`: **Run** (sessions in order, steps, Handles, notable Tool calls), **Did not fit** (numbered findings: skill or tracker doc, the quoted sentence, what happened) and **Proposed follow-ups** (one per finding; nothing changed). The human decides each finding in T-0046's review: those to fix before the migration become new p2b Tasks on which T-0047 depends, the rest go to the P2b review (T-0048). Creating those Tasks is a separate Detail step, not T-0046.
10. **When a skill blocks**: the human gets past it with a direct instruction, the Agent records it as a finding and the test goes on. T-0046 changes no skill and no tracker doc; `at-task blocker add` only when no workaround reaches all four kinds.
11. **Forced paths**: deliberate are the stop before setup (item 5), one `rule-out` and one `ticket withdraw`. `release --outcome aborted`, the stop codes 14, 10 and 11 and the closing message's list of Notes awaiting approval are recorded when they occur, not provoked (T-0045's dry run checked them mechanically); the report names the paths that did not occur.
12. **The Research Note is approved** by the human in the scratch Workspace before the report is written; a rejection is a finding.
13. **Inputs of T-0046**: `decision` (076), `tracker` (060), `phase`, `detailing` (107), `this` (108), `tracker-doc` (`plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md`), `skills` (`plugins/core/skills/*/SKILL.md`), `example` (`architecture/roadmap/reviews/phase-2-review.md`). The transcripts lie outside this repository and are named in the description only. The single output stays the report.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/108-detailing-the-wayfinder-test-chart.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.631499800Z r1 agent:author — imported
