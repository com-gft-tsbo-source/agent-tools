---
id: TICKET-01MB6945R0K5RS180A8PC3Q0GH
handle: TICKET-0209
type: ticket
title: Project Kinds as directories
status: resolved
revision: 3
created: 2026-12-31T14:47:35.939015392Z
updated: 2026-12-31T14:48:44.275779589Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: amends
    handle: TICKET-0008
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
  - id: TICKET-01M8EGSPY12T1RV7Y4Z3GGV95S
    rel: amends
    handle: TICKET-0010
  - id: TICKET-01M8EGSPY4YSJGA2K3X5VXA5BH
    rel: amends
    handle: TICKET-0014
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: amends
    handle: TICKET-0061
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: amends
    handle: TICKET-0156
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: amends
    handle: TICKET-0170
kind: grilling
gist: '`common.vars.kind` takes every kind that has a Seed File in `kinds/<kind>/`
  or the Workspace''s `.agent-tools/kinds/<kind>/`, where the kind''s prompts are
  too; no Tool knows a kind by name; the config is the only source of the kind, `kinds`
  leaves the template frontmatter, the search path gets `kind:`, `init --new-kind`
  writes dummy files; built in P8c.'
resolved: 2026-12-31T14:48:44.270101389Z
---
# Project Kinds as directories

## Question

`at-workspace init` accepts exactly the kinds `migration`, `creation` and `documentation` ([Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md)), and Java knows them: an enum decides what `init` seeds ([What at-workspace init seeds](TICKET-0170-what-at-workspace-init-seeds.md)), a list which `kinds` a Prompt Template may name, and the schema of the Brief which `kind` it may have.

The human wants `common.vars.kind` in `config.yaml` to take any kind, with everything specific to one kind in a directory of that kind, so that a user can add a kind of their own outside this repository by adding such a directory. The Tools shall be universal; the three kinds stay the ones developed here. What does a kind consist of, where are its files, which source of the kind counts, and how does `init` work without knowing any kind?

## Resolution

Decided with the human on 2026-12-31. Built in [P8c](../../architecture/roadmap/phase-8c-project-kinds.md). **Only the files in a kind's directory depend on the kind**; no Tool knows a kind by name. The kinds developed here stay `migration`, `creation` and `documentation`.

**Files**

1. **One directory per kind**, with the same structure in both places: `kinds/<kind>/` in the installation for the shipped kinds, `.agent-tools/kinds/<kind>/` in the Workspace for the user's own. It holds the Seed File `seed.yaml` and `prompts/` with the Prompt Templates and `_partials/` of that kind, nothing else. Prompt Templates for every kind stay in `prompts/`.
2. **The same kind in both places**: the Workspace's version wins file by file. A user can change one prompt of `migration` and keep the rest.
3. **No further content per kind**: Document Types and body skeletons are the same for every kind; a Workspace extends them in `.agent-tools/types/` as before. The skeleton of the Brief gets a neutral wording where it names the documentation Transformation.

**Which kind applies**

4. **Valid kinds**: a kind is valid when a directory of exactly that name has a Seed File, in one of the two places. The Tools compare the value with the names that exist, so there is no list and no pattern of allowed names. A name that starts with `_` is never a kind.
5. **An unknown kind** is an error that lists the kinds found, in `init` and in every command that looks up a Prompt Template. A config without a kind is no error: the lookup then skips the kind's directories.
6. **The config is the only source**: the Tools take the kind from `common.vars.kind`. A `vars.kind` from anywhere else (Brief, Group, Task, iteration, the overrides of a command) is refused. This is an exception to the precedence of `vars.*` in [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md) item 6. The field `kind` of the Brief becomes optional free text that no Tool reads, and `init` no longer writes it; it stays in the schema because approved Briefs have it.
7. **`kinds` leaves the frontmatter of Prompt Templates**, with the fixed list in Java and the warning of `render`; the refusal by `at-task create` that [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md) item 3 names was never built and is dropped. The place says which kinds a template serves: `prompts/` every kind, `kinds/<kind>/prompts/` that one. A template for two of the three kinds goes into `prompts/`.
8. **Template Search Path**: a new entry `kind:` stands for the kind's `prompts/`, the Workspace's first, then the installation's. The default becomes `prompts/{role}/`, `prompts/`, `kind:`, `builtin:`. A Workspace that configures `template.search-path`, this repository included, adds `kind:` itself.

**The Seed File and `at-workspace init`**

9. **`seed.yaml`** has a description of the kind, whether the kind has a target architecture to decide, the Destination of the Map, the tickets, and the Groups with their first Tasks. Tickets, Groups and Tasks have the fields of `at-roadmap ticket create`, `at-task group create` and `at-task create`; texts are Go templates, which can name the new Brief and Map. `init` always creates the Brief and the Map itself.
10. **The three shipped Seed Files** give exactly what [What at-workspace init seeds](TICKET-0170-what-at-workspace-init-seeds.md) items 1 to 4 decide, apart from the Brief's `kind` (item 6); that content now lives in them and no longer in Java. The existing tests of `init` show it.
11. **`--target-architecture`** stays, since it fills a field every Brief has. `init` refuses it when the Seed File says that there is nothing to decide; the templates of the Seed File can use its value.
12. **An existing `.agent-tools/`** no longer stops `init` as long as it has no `config.yaml`, so that the user's kind can be there first. Every other refusal stays.
13. **`init --kind <kind> --new-kind`** only fills `.agent-tools/kinds/<kind>/` with dummy files and names the next steps; it writes no config and no Document. It adds missing files and overwrites none. After the user has filled them in, `init --kind <kind>` sets up the Workspace. The error for an unknown kind (item 5) names the flag; without it `init` never starts a new kind, so a typo does not either.
14. **The dummy files** are shipped as files in `kinds/_template/`, which `init` copies. Each describes its own role. `seed.yaml` works as it is: a commented, minimal seed with the Brief, the Map and the ticket "Transformation Plan". A Prompt Template ends in `.example` and is ignored until the user removes the suffix, since it would otherwise replace the shipped one; it says when it is used and which data it gets.

**Out of scope**: sharing kinds between Workspaces through the home directory, packaging them for others, Document Types per kind.

**Terms** in `CONTEXT.md`: Project Kind, Seed File. "Project" alone stays a word to avoid for a Transformation.

**Plan**: a Group `p8c`, "P8c - Project Kinds", between `p8b` and `p9`, since P9 writes the first Prompt Templates of a kind; it needs nothing of P8 and P8b. The human supersedes the Transformation Plan for it.

## History

- 2026-12-31T14:47:35.882406538Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T14:48:21.085514431Z r2 agent:wayfinder [open → claimed] claim lifecycle — claimed
- 2026-12-31T14:48:22.193691142Z agent:wayfinder log lifecycle — Round 1: Q1 Map [decision] — a ticket on MAP-0001, no second Map; Q2 End point [decision] — a settled design and a Group of its own before P9, no code in this effort; Q3 Java without kinds [decision] — a seed file per kind, which init carries out; Q4 Valid kinds [decision] — every value whose seed file exists (the human's own choice); Q5 User kinds [decision] — in the Workspace under .agent-tools/, the config being authoritative (the human's own choice); sharing through the home directory out of scope
- 2026-12-31T14:48:23.304197119Z agent:wayfinder log lifecycle — Round 2: Q6 Layout [decision] — one directory per kind, kinds/<kind>/ and .agent-tools/kinds/<kind>/; Q7 Same name twice [decision] — the user's wins file by file; Q8 init [decision] — accepts .agent-tools/ without config.yaml; Q9 Unknown kind [decision] — an error listing the known ones; Q10 Kind outside the config [decision] — vars.kind refused, the Brief's kind optional and unread; Q11 kinds in templates [decision] — removed; added by the human: init fills a new kind with dummy files that describe their role
- 2026-12-31T14:48:24.434086164Z agent:wayfinder log lifecycle — Round 3: Q12 Dummy files [decision] — init --new-kind only copies them, a second init sets up; Q13 Their form [decision] — a working seed.yaml, prompts as .example, from kinds/_template/; Q14 seed.yaml [decision]; Q15 --target-architecture [decision] — stays, allowed by the seed; Q16 Search order [decision] — entry kind: before builtin:; Q17 [decision] — seed file and prompts only; Q18 Terms [decision] — Project Kind (the human's own choice) and Seed File; Q19 Plan [decision] — Group p8c between P8b and P9; Q20 [decision] — one ticket
- 2026-12-31T14:48:25.559589476Z agent:wayfinder log lifecycle — Shared understanding confirmed by the human, with the summary of all rounds; parked: nothing
- 2026-12-31T14:48:44.270875242Z r3 agent:wayfinder [claimed → resolved] ticket resolve content — resolved
