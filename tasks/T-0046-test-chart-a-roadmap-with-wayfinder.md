---
id: T-01M841Q0G48G586BTY092HY2CY
handle: T-0046
type: task
title: Test-chart a Roadmap with wayfinder
status: done
revision: 5
created: 2026-11-23T11:12:30.229042000Z
updated: 2026-11-27T10:26:41.321694200Z
author: agent:meta
refs:
  - id: T-01M841PYFVEQ939C1F1S5ZVH9H
    rel: depends-on
    handle: T-0045
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: tracker
    glob: architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: detailing
    glob: architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md
  - name: this
    glob: architecture/roadmap/tickets/108-detailing-the-wayfinder-test-chart.md
  - name: tracker-doc
    glob: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - name: skills
    glob: plugins/core/skills/*/SKILL.md
  - name: example
    glob: architecture/roadmap/reviews/phase-2-review.md
outputs:
  - path: architecture/roadmap/reviews/p2b-test-chart.md
rework: 0
attempts: 0
blockers: []
---
Meet the 'done when' of [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`) as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 8 (input `decision`) and [Detailing the wayfinder test chart](architecture/roadmap/tickets/108-detailing-the-wayfinder-test-chart.md) (input `this`) decide: the human charts a small test Roadmap with the adapted wayfinder in a scratch Workspace and works one ticket of each kind through it; you prepare the Workspace and write the report. This repository's Roadmap is not touched, and you change no skill and no tracker doc.

**Prepare** (108 items 3-5, 7): create `C:\Users\tsbo\Projects\p2b-test-chart`, outside this repository and no git repository, holding only:

- `.claude/settings.json` with `extraKnownMarketplaces` naming this repository's directory as the source of the marketplace `agent-tools` and `enabledPlugins` with `agent-tools-core@agent-tools` (project scope; nothing at user scope);
- `start-session.ps1`, which puts this repository's `dist/bin` first on the `PATH` and starts `claude`; it sets no `AGENT_TOOLS_COMMON_AUTHOR`, so the skills' default authors are exercised.

Then tell the human what to run and wait (`at-task log`, no blocker: the human is present).

**The sitting** (108 items 2, 5, 6, 11, 12): one sitting of several Claude Code sessions, each started with `start-session.ps1`, because wayfinder resolves at most one ticket per session (research excepted):

1. `/agent-tools-core:wayfinder` before setup: it must tell the human to run setup and stop.
2. `/agent-tools-core:setup-matt-pocock-skills`: it creates `.agent-tools/`, `docs/agents/issue-tracker.md` and the `## Agent skills` block.
3. Charting on the topic "a small CLI that keeps a personal reading list". Charting finds the tickets; among them must be one of each kind (`research`, `prototype`, `grilling`, `errand`), one to rule out and one to withdraw; the human steers when charting misses one.
4. One session each for the research ticket (answered with a Research Note), the prototype, the grilling and the errand ticket; one `rule-out` and one `ticket withdraw` along the way.
5. The human approves the Research Note in the scratch Workspace; a rejection is a finding.

`release --outcome aborted`, the stop codes 14, 10 and 11 and the closing message's list of Notes awaiting approval are recorded when they occur, not provoked. When a skill blocks, the human gets past it with a direct instruction and you record it as a finding; use `at-task blocker add` only when no workaround reaches all four kinds (108 item 10).

**Sources** (108 item 8): the scratch store (`at-roadmap show`, `frontier`, `graph`, the History; `at-doc show` of the Note), the Claude Code transcripts of the scratch sessions (`*.jsonl` under `~/.claude/projects/`, in the directory named after the scratch Workspace's path), and the human's remarks, which you ask for once the sessions are done.

**The report** (108 item 9): write `architecture/roadmap/reviews/p2b-test-chart.md` as plain Markdown in the manner of `phase-2-review.md` (input `example`), with three sections: **Run** (the sessions in order, their steps, the Handles, notable Tool calls, and the paths that did not occur), **Did not fit** (numbered findings, each naming the skill or the tracker doc, quoting the sentence and saying what happened; among them the wording of 060's "one wayfinder session" against wayfinder's one-ticket rule) and **Proposed follow-ups** (one per finding, proposed, not made). Quote what the report relies on (`show`, `frontier`, `graph` output, Handles), since the human deletes the scratch Workspace after the review. The human decides each finding in this Task's review; creating Tasks from them is not part of this Task.

## History

- 2026-11-23T11:12:30.207066400Z agent:meta — created
- 2026-11-26T16:56:02.534123200Z r2 agent:meta — updated description, inputs, outputs
- 2026-11-27T07:43:04.113194300Z r3 agent:author [open → in-progress] — started
- 2026-11-27T07:43:20.315989300Z agent:author — Prepared C:\Users\tsbo\Projects\p2b-test-chart: .claude/settings.json (agent-tools-core at project scope from the local marketplace) and start-session.ps1 (dist/bin first on the PATH, no author); waiting for the human's sitting
- 2026-11-27T07:51:46.625551100Z agent:author — start-session.ps1 refused by the execution policy; added start-session.cmd doing the same
- 2026-11-27T08:12:53.946856100Z agent:author — Finding: extraKnownMarketplaces in the scratch Workspace's .claude/settings.json did not register the agent-tools marketplace (Claude Code 2.1.302); workaround: /plugin marketplace add plus install --scope project
- 2026-11-27T08:30:29.556725000Z agent:author — Plugin installed by the human through /plugin: marketplace added user-wide, agent-tools-core installed for this folder only (written to .claude/settings.local.json); skills visible after restart
- 2026-11-27T08:32:50.458144000Z agent:author — Step 1: wayfinder before setup told the human to run setup and stopped (107 item 9 met)
- 2026-11-27T08:35:44.639945700Z agent:author — Step 2: setup created .agent-tools/ (empty), docs/agents/issue-tracker.md, docs/agents/domain.md and the Agent skills block in CLAUDE.md, after asking the human to confirm both; at-roadmap list in the scratch Workspace answers with 0 Documents
- 2026-11-27T08:53:12.371729900Z agent:author — Step 3: charting made MAP-0001 with research TICKET-0001 (resolved, NOTE-0001 in review), grilling 0002-0004, prototype 0005; no errand, rule-out or withdraw yet; lint error on TICKET-0004 (index recorded revision 1, file r2), likely a race with the research subagent
- 2026-11-27T09:59:16.228187800Z agent:author — Steps 4-5 done: TICKET-0002 grilling, 0006 errand, 0005 prototype resolved; 0007 ruled out; 0003 claimed in error and released (aborted); 0008 created and withdrawn; NOTE-0001 approved by the human. Reading the 9 transcripts next
- 2026-11-27T10:05:46.736410900Z agent:author — Wrote architecture/roadmap/reviews/p2b-test-chart.md: Run (preparation, 9 sessions, final state, paths not occurred), 19 findings, 19 proposed follow-ups
- 2026-11-27T10:05:50.052650700Z r4 agent:author [in-progress → in-review] — finished: Ran the wayfinder test chart with the human in C:\Users\tsbo\Projects\p2b-test-chart (one ticket of each kind, a rule-out, a withdraw, the Note approved) and filed the report with 19 findings to decide; reviewers should also look at finding 17 (lint error on TICKET-0004 without a hand edit, evidence in the scratch Workspace's index, so keep it until decided) and at the launcher change from start-session.ps1 to start-session.cmd.; waiting for review
- 2026-11-27T10:26:41.321694200Z r5 human:tsbo [in-review → done] — approved in REVIEW-0058
