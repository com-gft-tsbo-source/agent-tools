---
id: 056
title: Specialised Executables for Agents
labels: [wayfinder:research]
status: open
assignee: Thomas Brunko
blocked_by: [54]
---

## Question

[Expressive Executables for humans](054-expressive-executables-for-humans.md) gives Agents the generic `at-doc` and keeps the Frontends (`at-spec`, `at-review`, …) for humans, without Agent Commands. Should Frontends carry Agent Commands after all, so Agents use the expressive set too?

For: commands named after the context explain themselves; a Frontend's refusal names the right Executable, so an Agent corrects itself; Frontend-only conveniences (`at-review submit` linking in one step) save Agents a step. Against: more Executables and commands to learn, a larger `--help` and Prompt surface, the same operation under several names.

Decide after research and experiments, once the prompt-runner records real Runs (P3). Measures to compare one generic `at-doc` with Frontends for the same Prompts:

- refusals for a wrong Executable or type (exit 2) per Run;
- commands an Agent tries that its Prompt does not list;
- tokens and turns per Task of the same kind, and failed Runs;
- whether Agents skip Frontend-only checks or conveniences on the generic path (e.g. linking a Review Report in two steps).

Whatever is decided keeps every check that matters a type rule ([Expressive Executables for humans](054-expressive-executables-for-humans.md), item 4), so both paths stay consistent.
