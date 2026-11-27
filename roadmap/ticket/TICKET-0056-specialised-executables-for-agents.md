---
id: TICKET-01M8EGSPYF03FRAYB94Y5SJGK8
handle: TICKET-0056
type: ticket
title: Specialised Executables for Agents
status: open
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCSMXNK9659EFV1JZS
    rel: depends-on
    handle: TICKET-0054
kind: research
---
# Specialised Executables for Agents

## Question

[Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) gives Agents the generic `at-doc` and keeps the Frontends (`at-spec`, `at-review`, …) for humans, without Agent Commands. Should Frontends carry Agent Commands after all, so Agents use the expressive set too?

For: commands named after the context explain themselves; a Frontend's refusal names the right Executable, so an Agent corrects itself; Frontend-only conveniences (`at-review submit` linking in one step) save Agents a step. Against: more Executables and commands to learn, a larger `--help` and Prompt surface, the same operation under several names.

Decide after research and experiments, once the prompt-runner records real Runs (P3). Measures to compare one generic `at-doc` with Frontends for the same Prompts:

- refusals for a wrong Executable or type (exit 2) per Run;
- commands an Agent tries that its Prompt does not list;
- tokens and turns per Task of the same kind, and failed Runs;
- whether Agents skip Frontend-only checks or conveniences on the generic path (e.g. linking a Review Report in two steps).

Whatever is decided keeps every check that matters a type rule ([Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md), item 4), so both paths stay consistent.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/056-specialised-executables-for-agents.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.615025600Z r1 agent:author — imported
