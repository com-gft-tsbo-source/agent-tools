---
id: TICKET-01MB7245P520BY2SS5VRVNA02W
handle: TICKET-0222
type: ticket
title: Building Legacy Source on a copy
status: resolved
revision: 5
created: 2026-12-31T22:04:30.281391810Z
updated: 2026-12-31T22:46:05.582412953Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: Consent per Workspace and machine for every command that can run project code,
  not only a build, the network apart; a new Tool `at-toolchain` runs declared commands
  in a copy, through a configurable wrapper, never the program or its tests
resolved: 2026-12-31T22:46:05.576347944Z
---
# Building Legacy Source on a copy

## Question

Under which rules may Tailoring build the Legacy Source to learn from the build's products?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- A real build needs the human's explicit consent per Workspace, also under the Interaction Mode `automatic`. Detecting tools needs none.
- A build works on a copy; Legacy Source stays unchanged.
- The program and its tests are never run.

Reopened by the Research Note [What a Legacy Toolchain reveals about the sources](../../docs/research-note/NOTE-0001-what-a-legacy-toolchain-reveals-about-th.md): that analysing without a build is allowed without consent. It does not separate safe from unsafe: `make -n`, a CMake configure and every Gradle command that loads the project run project code without building, while compiling one C file with checked options does not.

Open:

- **What needs consent**: proposed is every command that can run project code, instead of only a build. The Note sorts the commands into five classes; which of them need the consent, and who checks the options the third class depends on?
- **Consent**: how does the human give it, where is it recorded, what exactly does it cover, and how is it withdrawn?
- **The copy**: where is it, is it kept, and how do its paths lead back to those of Legacy Source?
- **Network and isolation**: may the build download dependencies, and what keeps it from reaching the rest of the machine? What is a rule for the Agent, and what does a Tool enforce?
- **Partial success**: legacy code often builds only in part. What is used then, and when does the Agent give up?

Related: [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md), [What a Legacy Toolchain reveals about the sources](TICKET-0220-what-a-legacy-toolchain-reveals-about-th.md), [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md).

## Resolution

Grilled with the human on 2026-12-31 in two rounds, which the History holds. Rests on the Research Note [What a Legacy Toolchain reveals about the sources](../../docs/research-note/NOTE-0001-what-a-legacy-toolchain-reveals-about-th.md). It replaces the rule of the Map's round 1 that analysing without a build needs no consent. New terms: Toolchain Command, Toolchain Copy, Toolchain Consent. Built in P9b, whose phase file [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md) writes.

**What needs consent**

1. **The line is whether a command can run code of the project**, not whether it builds. By the classes of the Note:

   | Class | Example | Consent |
   |---|---|---|
   | runs no project code | `nm`, `javap`, `tsc` | no |
   | only if a project file names a plug-in | `gcc`, `clang`, `mypy` | no, once that has been checked |
   | by default, can be switched off | `javac`, `npm ci` | no with the switch-off option, else yes |
   | always, also as a dry run | `make -n`, `cmake`, Gradle | yes |
   | a build | `bear -- make` | yes |

   A command without a class counts as one that runs project code.
2. **One Toolchain Consent per Workspace**: code of this project may run in the Toolchain Copy. It names no single commands, since once a build may run, the project's scripts decide what happens. Every command that is run is recorded.
3. **The network is a second permission**, off by default. With it, downloading is a step of its own, and the build then runs offline where the build tool supports that.
4. **The program and its tests are never run.** Many builds run tests by default, so the declared command switches them off (such as `-DskipTests`), and the shipped guidance names the option per build tool. Where that is impossible, the Agent takes a narrower target or asks. Programs a build makes and runs for itself, such as code generators, belong to the build. No Tool can detect tests: this is a rule, checked by the human who approves the Tailoring.

**The consent**

5. **Giving it** is a command only the human may run, refused to Agents like `approve`, with the network as an option. It is withdrawn at any time, from the next command on. It has no expiry date but lapses when the wrapper (item 10) is changed or removed. Like other human commands it prevents mistakes, not deception.
6. **The record** is a file of its own in `.agent-tools/`, not the config, which is usually shared: who, when, network or not, the wrapper and the machine. It is valid only on that machine. Given and withdrawn consents stay in it as history.
7. **When it is asked for**: Tailoring first does everything that needs no consent, then asks once through a Blocker, in every Interaction Mode: what the build would add, what it would run, whether it needs the network, whether a wrapper is set. A no is recorded, Tailoring goes on without a build, and nobody asks again. A consent given beforehand saves the question.

**Running the commands**

8. **A new Tool `toolchain`**, executable `at-toolchain`, makes the Toolchain Copy, runs the Toolchain Commands and holds the consent. `facts` only reads sources and stores Facts. Each Toolchain Command is declared with its class; the Tool refuses one whose consent is missing. The Agent proposes the class, the human sees it when approving the Tailoring. In an interactive session, where an Agent can reach the shell directly, this is a rule.
9. **The Toolchain Copy** is in a configurable directory of the Workspace that `scan` leaves out. All Toolchain Commands work there, the harmless ones too, since many write files. It keeps the directory structure of Legacy Source, so a path leads back by exchanging the prefix. It is kept, and can be deleted and made again at any time.
10. **No sandbox of the framework's own.** A wrapper can be configured that every Toolchain Command runs through, such as a container or a VM. The request for consent says whether one is set and recommends one if not. Only such a wrapper truly enforces the ban on the network and protects the rest of the machine.
11. **The environment**: a command gets a small basic set of variables (such as `PATH`, home directory, language) and those named in the config. It has a time limit, after which it and everything it started is stopped.
12. **Partial success**: what was built is used, the rest is recorded as not covered. In the copy the Agent may add options, configuration and stand-ins for missing files, but not change original source files, whose Facts would no longer match Legacy Source. It stops after three attempts in a row without an additional file and reports what is missing; the regex Extractors cover the rest.

**Left open**: how the output gets into the Fact Base, and how paths of generated files are treated ([Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md)). The names of the commands and fields are settled when P9b is detailed.

## History

- 2026-12-31T22:04:30.220426368Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:51.105922079Z r2 agent:wayfinder ticket update content {question} — updated
- 2026-12-31T22:24:52.711021517Z r3 agent:wayfinder ticket update content {question} — updated
- 2026-12-31T22:42:23.370444274Z r4 agent:wayfinder [open → claimed] claim lifecycle — claimed
- 2026-12-31T22:44:14.337659233Z agent:wayfinder log lifecycle — Round 1: Q1 What needs consent [decision] — by the Note's classes: none for commands that run no project code; none for those that do only when a project file names a plug-in, once checked; none for those with a switch-off option, when it is set; consent for those that always do and for a build; an unclassified command counts as running project code; Q2 What a consent covers [decision] — one per Workspace, that code of this project may run in the copy, every command run is recorded; Q3 Network [decision] — a second, separate permission, off by default, downloading a step of its own, the build then offline where supported; Q4 Who enforces it [decision] — a Tool runs the toolchain commands, each declared with its class, and refuses without the consent, the human sees the classes when approving the Tailoring, in an interactive session it is a rule; Q5 Isolation [decision] — no sandbox of its own, a configurable wrapper for every toolchain command, the request for consent says whether one is set; Q6 The copy [decision] — made by a Tool in a configurable directory of the Workspace that scan leaves out, all toolchain commands work there, same directory structure, kept and recreatable; Q7 Partial success [decision] — use what was built, record the rest as not covered, options, configuration and stand-ins may be added, original sources not changed, stop after three attempts in a row without an additional file
- 2026-12-31T22:46:02.194385723Z agent:wayfinder log lifecycle — Round 2: Q8 Which Tool [decision] — a new Tool toolchain, executable at-toolchain; Q9 Giving and withdrawing [decision] — a human-only command, network an option of it, withdrawn at any time from the next command on, no expiry, lapses when the wrapper changes; Q10 Where recorded [decision] — a file of its own in .agent-tools/, valid only on the machine it names, history kept; Q11 When asked [decision] — once through a Blocker after everything that needs no consent, a no is recorded and Tailoring goes on without a build, no question when given beforehand; Q12 Tests inside a build [decision] — switched off in the declared command, else a narrower target or a question, programs a build makes and runs for itself are allowed, a rule and not enforced; Q13 Environment [decision] — a small basic set and the variables named in the config, a time limit per command; Q14 Names [decision] — Toolchain Command, Toolchain Copy, Toolchain Consent
- 2026-12-31T22:46:03.368758142Z agent:wayfinder log lifecycle — Closing: shared understanding confirmed by the human after two rounds; parked: none
- 2026-12-31T22:46:05.577311112Z r5 agent:wayfinder [claimed → resolved] ticket resolve content — resolved
