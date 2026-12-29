---
name: grilling
description: Grill the user relentlessly about a plan, decision, or idea. Use when the user wants to stress-test their thinking, or uses any 'grill' trigger phrases, and whenever an agent needs the human's decisions on a subject in an agent-tools Workspace (a roadmap ticket or Map, detailing or structuring Tasks and Groups); rounds on a ticket or Map are recorded with at-roadmap log.
---

Interview the user relentlessly until you reach a shared understanding. Map this as a **design tree**: every decision branches into the decisions that hang off it.

Work the tree in **rounds**. The **frontier** is every decision whose prerequisites are already settled: the questions you can ask _now_ without guessing at answers you haven't heard yet. Ask the whole frontier in one round: number each question and give your recommended answer. Then wait for the user's answers before the next round.

Format a round like so:

```
❓ **Q1** - **<question title>**: <question body, might be multiple paragraphs, including multiple choices>

➡️ <your recommended answer>

---

❓ **Q2** - **<question title>**: <question body, might be multiple paragraphs, including multiple choices>

➡️ <your recommended answer>
```

Word each question so "yes" accepts your recommended answer.

Each round the user answers reshapes the tree: settled decisions push the frontier outward and unblock questions that depended on them. Recompute the frontier and ask the next round. A question whose answer depends on another question still open in this round belongs to a _later_ round, not this one.

Finding _facts_ is your job, never the user's. When a frontier question needs a fact from the Workspace, dispatch a sub-agent with a fresh context window to find it; don't ask the user for anything you could look up yourself. Look outside the Workspace (other projects, the user's home, installed toolchains) only with the user's consent. Don't block on it: a running exploration is an unsettled prerequisite, so only the questions downstream of it wait for the sub-agent to report; ask the rest of the frontier now. The _decisions_ are the user's: put each to them and wait.

The session is done when the frontier is empty: every branch of the design tree visited, nothing left silently assumed. Do not act on it until the user confirms you have reached a shared understanding.

## Starting a session

Read this before the first round.

The caller (the user, or an agent that needs the human's decisions) passes:

- the **subject**: the Handle of what the session works on, a ticket, Map, Task, Group or Set; none only for a free-standing idea;
- the **purpose**: what the session is for, such as detail, structure, build the roadmap, work the ticket;
- the **Run**, if the caller has one;
- the **author**, if the caller hands over its own (wayfinder does);
- the **frame**: the inputs that already decide things, such as the phase file, tickets and ADRs.

Before the first round, read the subject (`at-roadmap ticket show` or `at-roadmap show` for a ticket or Map; `at-task show`, `at-task group show` or `at-task list` for a Task, Group or Set) and the frame, and take what they decide as settled. If something essential is missing, such as the purpose of a given Handle, ask for it once, before the first round.

Without a Handle, grill anywhere. With a Handle, the session needs an agent-tools Workspace (a directory with `.agent-tools/`) and the Tool that owns the subject, called from the `PATH` or the Workspace's `dist/bin`; if either is missing, say so and stop.

## Levels

A session with a subject proposes a level for each question; a session without a Handle proposes none. The level says where the decision belongs:

- **Task**: it concerns one Task only and goes into that Task;
- **detail**: it concerns several Tasks of the current Task List and goes into a Detail ticket those Tasks name as an input;
- **decision**: it changes a decision, fills a gap in one or reaches beyond the current Task List (later phases, architecture) and goes into a decision ticket.

Add the level in brackets after your recommended answer, `➡️ <your recommended answer> [detail]`, likewise `[Task]` or `[decision]`. The user confirms the level with the answer or corrects it; a corrected level counts like a corrected answer.

## Recording

A ticket or a Map keeps the session in its History, so a broken-off session can resume from it. A Task's decisions are recorded by the caller, each as a Clarification (`at-task log --decided-by … --session grilling --question …`) as soon as the user has settled it and before the next round; you record nothing in the Task as part of this skill. Groups and Sets are grilled without recording. Say at the start which of these applies.

- **Resume**: before the first round, read the History. Take the decisions recorded there as settled and continue from the frontier they leave. A round that was asked but not answered is asked again.
- **A Task's earlier Clarifications**: before the first round, read the `decisions` of `at-task show`. Do not ask them all again: only a point this session raises anyway, because its reason or an input changed or a finding touches it. Ask such a point as an open one, and where the earlier decision differs from your recommendation, present it as an additional option, naming its `C<n>`. Say at the start which Clarifications you read and do not ask about, so that the user can reopen any of them. For the caller's record, the earlier decision chosen over a different recommendation is one the user chose against the proposal.
- **One entry per round**, as soon as the user has answered: `at-roadmap log <Handle> --message "Round N: Q1 <title> [<level>] — <answer>; Q2 <title> — deferred; Parked: <point>"`, with the confirmed level after each answered question's title. Each entry is a single line; `log` joins the lines of a message.
- **A closing entry** when the user confirms the shared understanding, repeating the parked points.
- Pass `--run <Run>` only when the caller named a Run.
- Set `AGENT_TOOLS_COMMON_AUTHOR` for every call to the author the caller handed over; without one, keep the session's; if none is set, use `agent:griller`.
- Never claim, resolve or release the ticket: that is the caller's or the user's. An unclaimed ticket is still logged. If `log` refuses with exit 5 (a frozen ticket, a reached Map), say so and record nothing more.

## Outside the subject

When the user raises something beyond the subject or outside its frame, name it as such and let the user choose:

- **take it in**: it belongs to this subject after all and becomes a branch of the tree;
- **park it**: record it in the round's entry as `Parked: …`, repeat it in the closing entry and in your final summary, and leave it to the caller, who may turn it into an open ticket, fog on the Map or a Task;
- **drop it**.

A remark that contradicts an approved decision (a closed ticket, an approved ADR) is named together with that decision and parked: changing it goes through a new ticket. Create no ticket or Task yourself.

## Handing over

Once the user confirms the shared understanding, end with a summary for the caller, the decisions grouped by their confirmed level:

- **Task**: each decision with the Task it goes into;
- **detail**: each decision with the Handles of the Tasks it affects;
- **decision**: each decision with the tickets it amends or fills a gap in;
- then the **parked points**.

Create no ticket yourself: the caller (the Detail step, the Preflight, wayfinder) records them. It creates at most one Detail ticket per session, naming all affected Tasks in its `tasks`, and at most one decision ticket (kind `grilling`), split only when the user asks for it.
