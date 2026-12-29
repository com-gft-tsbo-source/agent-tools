# Adaptations of grilling

Adapted from `skills/productivity/grilling` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/grilling.patch` (ticket 062, Adapted upstream skills).

This is the first part of the adaptation (ticket 076 item 4, Detailing P2b; ticket 106, Detailing the grilling adaptation). Recording a Task's dialogue with `at-task dialogue` follows in a later phase (ticket 057, Planned dialogues with the human).

## Upstream's text stays as it is

- **The new sections come after upstream's text**, which is left unchanged apart from the `description`. Why: `scripts/skills/update.sh` merges upstream changes three-way; appended sections keep those merges free of conflicts.
- **No Workspace wording, glossary or calls to change**: upstream grilling names no tracker, no glossary and no other skill, so "Workspace-only wording", "`CONTEXT.md` as the glossary" and "calls fully qualified" (ticket 062 item 4) find nothing to change. "The user" stays as well. Why: a change without a cause would only cost merges.
- **`agents/openai.yaml`** stays unchanged, since its short description still fits.

## Agents invoke it with a subject (ticket 106 items 1, 2, 8)

- **`description`**: besides the user's 'grill' phrases, an agent invokes the skill whenever it needs the human's decisions on a subject in a Workspace (a roadmap ticket or Map, detailing or structuring Tasks and Groups); it names `at-roadmap log`. Why: HITL work on tickets, Maps and Tasks is done through this skill, so agents must reach for it themselves.
- **A section "Starting a session"**: the caller passes the subject's Handle, the purpose, the Run and the frame; the skill reads the subject and the frame first, takes what they decide as settled and asks once for anything essential that is missing. Without a Handle it grills anywhere; with one, it needs a Workspace and the Tool owning the subject, or it says so and stops. Why: a session that knows what it works on neither asks again what is decided nor records into the wrong place.

## Rounds on a ticket or Map are recorded (ticket 106 items 3 to 7)

- **A section "Recording"**: one `at-roadmap log` entry per answered round (`Round N: Q1 <title> — <answer>; …`, with deferred questions and parked points), a closing entry on the confirmed shared understanding, and the History read before the first round so a broken-off session resumes. Each entry is one line, since `log` joins the lines of a message. Why: `log` renews the claimed ticket's Lease (ticket 059 item 13, The roadmap contract), so a long session keeps its claim, and the History carries the decisions across a break.
- **Only tickets and Maps**: Tasks, Groups and Sets are grilled without recording, which the skill says at the start. Why: a Task's dialogue belongs in its `## Dialogue` section through `at-task dialogue` (ticket 057 item 5), not in its History.
- **No claims**: the skill never claims, resolves or releases; an unclaimed ticket is still logged; a refusal (exit 5) ends the recording. `--run` only when the caller names one. Why: claiming and resolving are the caller's (wayfinder) or the human's; the skill records the conversation only.
- **Author**: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:griller`. Why: without an author set, the Tools would record the entries as written by a human.

## Remarks outside the subject (ticket 106 item 9)

- **A section "Outside the subject"**: such a remark is named and the user takes it in, parks it (logged, repeated in the closing entry and the final summary, for the caller) or drops it; one contradicting an approved decision is named with that decision and parked. The skill creates no ticket or Task. Why: the session stays on its subject without losing what came up, and turning a parked point into a ticket, fog or a Task is the caller's decision.

## Fixes from the P2b test chart (ticket 109 items 3, 10; ticket 112)

- **The caller's author comes first**: "Starting a session" lists the author among what the caller may pass, and Recording uses it before the session's `AGENT_TOOLS_COMMON_AUTHOR` and `agent:griller`. This replaces the entry "Author" above. Why: grilling counted wayfinder's own `agent:wayfinder` prefix as "the session's" author, a case its wording did not decide (finding 7).
- **Facts come from the Workspace**: upstream's "a fact from the environment (filesystem, tools, etc.)" becomes a fact from the Workspace; looking outside it (other projects, the user's home, installed toolchains) needs the user's consent. This is the one upstream sentence changed besides the `description`, against the entry "The new sections come after upstream's text" above. Why: grilling gathered facts itself, ran toolchains' `--version`, listed `~/Projects` and cited the user's unrelated projects in a question (finding 14).

## Levels per question (ticket 116 item 9, An uninterrupted Task List; settled in the Preflight of T-0074)

- **A section "Levels"**: a session with a subject proposes a level for each question, Task, detail or decision as ticket 116 item 3 defines them, in brackets after the recommended answer (`➡️ … [detail]`); the user confirms or corrects it. A session without a Handle proposes none. Why: Detailing and deciding are told apart in the session itself, so a Detailing's decisions land in the Task, a Detail ticket or a decision ticket without a second pass; without a subject there is no Task List to measure a level against.
- **Upstream's format block stays as it is**: the new section asks for the bracket instead of changing upstream's `➡️ <your recommended answer>` line. Why: as in "Upstream's text stays as it is" above, an appended rule keeps `update.sh`'s three-way merges free of conflicts.
- **Recorded rounds carry the level**: Recording's log entry reads `Q1 <title> [<level>] — <answer>`. Why: a resumed session knows where each settled decision belongs.
- **A section "Handing over"**: the closing summary groups the decisions by level, with the Task, the affected Tasks' Handles or the amended tickets, then the parked points, and names the caller's rule: at most one Detail ticket (all affected Tasks in `tasks`) and at most one decision ticket (`grilling`) per session, split only when the user asks. The skill still creates no ticket. Why: every caller (the Detail step, the Preflight, wayfinder) reads the rule where the decisions come from; wayfinder's own text stays unchanged, since its sessions on a ticket or Map are nearly all at decision level.

## A Task's decisions are recorded by the caller (ticket 193, Clarifications in a grilling session, with ticket 192)

- **Recording, who records**: the caller records each decision of a session on a Task as a Clarification, as soon as the user has settled it; the skill says so at the start. Groups and Sets stay unrecorded. This replaces "Only tickets and Maps" above for Tasks. Why: a Task now keeps its decisions as question, answer and reason in its section `## Clarifications`, and a broken-off session loses none; who decided and what was proposed is the caller's record, as claims and tickets are.
- **Recording, a Task's earlier Clarifications**: they are read before the first round, but not taken as settled for a point the session asks: a differing earlier decision is presented as an additional option. Points the session does not raise are not asked again; the skill names them so that the user can reopen any. Why: the user wants to see what was decided before where the recommendation has changed, without answering every point anew.
