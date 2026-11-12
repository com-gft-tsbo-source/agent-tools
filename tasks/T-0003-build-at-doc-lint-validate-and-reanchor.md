---
id: T-01M75EDAYBT38V6RZFWDBQE0NS
handle: T-0003
type: task
title: Build lint, validate, schema and reanchor
status: done
revision: 11
created: 2026-11-11T13:57:57.341074200Z
updated: 2026-11-12T14:18:38.235700500Z
author: agent:meta
refs:
  - id: T-01M75EDAEBMPR34DPKV7KMWMKQ
    rel: depends-on
group: p2
role: coder
rework: 1
attempts: 0
blockers: []
template: work-on-task
outputs:
  - glob: tools/doc/**
review: human
inputs:
  - name: review
    min-status: draft
    id: REVIEW-01M780TQV4Q00FJSG8K97FPW63
---
at-doc validate (effective schema only, also for files outside the store), lint (all checks incl. stale-evidence and Finding Kinds, severity per issue, exit 5 on errors), schema <type>; at-spec lint for its own types; reanchor in both Executables for drafts of their own types. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:57.319711100Z agent:meta — created
- 2026-11-12T09:19:55.618590400Z agent:meta — updated title, description
- 2026-11-12T11:27:07.565274300Z agent:meta — updated template
- 2026-11-12T11:28:10.618644500Z agent:meta — updated outputs
- 2026-11-12T12:24:48.549650800Z agent:coder — updated review
- 2026-11-12T13:27:06.492684700Z agent:coder — started
- 2026-11-12T13:27:07.017031900Z agent:coder — Decided with the human: x-cli-rest (an array query parameter takes the positionals after the path parameters) for lint [<Handle>...] and validate <file|Handle>...; refs to types outside the doc store (task, group, ...) are shape-checked only, not resolved.
- 2026-11-12T13:37:18.613348Z agent:coder — x-cli-rest in common (Parameter, Flag, OperationArguments, HelpWriter, ContractChecks); DocumentStore.lint gains Finding Kinds, unknown ref prefixes, evidence at another Tool's Document; skipped files are structured. at-doc lint/validate/schema/reanchor and at-spec lint/reanchor built test-first; doc and common tests green.
- 2026-11-12T13:43:50.425680800Z agent:coder — finished: at-doc lint/validate/schema/reanchor and at-spec lint/reanchor built test-first; x-cli-rest in common; decisions recorded in 'Checking Documents'; mvn verify green.; waiting for review
- 2026-11-12T14:04:52.339719600Z human:Thomas Brunko — changes requested in REVIEW-0005
- 2026-11-12T14:04:57.716805300Z agent:coder — started
- 2026-11-12T14:04:58.220251300Z agent:coder — Rework per REVIEW-0005: schema without a type prints all types; agreed with the human: schema finding --kind <name> narrows items to the kind, schema finding lists the kinds with description, items allowed and key pattern.
- 2026-11-12T14:08:34.167094100Z agent:coder — finished: Rework per REVIEW-0005: schema [<type>...] prints all types without one, finding lists its kinds (name, description, items, key), --kind narrows items to the kind's item schema; FindingKinds.Kind keeps description and item tree; recorded in 'Checking Documents'; mvn verify green.; waiting for review
- 2026-11-12T14:18:38.235700500Z human:Thomas Brunko — approved in REVIEW-0006
