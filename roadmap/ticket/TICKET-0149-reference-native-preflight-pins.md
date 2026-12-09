---
id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
handle: TICKET-0149
type: ticket
title: Reference-native Preflight Pins
status: resolved
revision: 3
created: 2026-12-09T08:59:33.864542100Z
updated: 2026-12-09T09:30:04.095453100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: amends
    handle: TICKET-0122
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: amends
    handle: TICKET-0129
  - id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
    rel: amends
    handle: TICKET-0134
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: amends
    handle: TICKET-0137
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
kind: grilling
gist: 'The Preflight Pin moves into `refs` as Pins of the Pin Context `preflight`
  (`refs[].pins.preflight: {revision}`) on `awaits` refs and on the Materialized References
  `input` (`via: [id|glob]`) and `detailed-by` that only `at-task` writes, identity
  `(rel, id)`; `preflight-pin` becomes the Preflight Validation Record `preflight-validation:
  {revision, policy: v1, run?}`, no legacy view; a separate Tool `at-migrate preflight-pins`
  (dry run, report, idempotent) converts every Task through `at-task`''s code, conservative
  where a legacy entry cannot be mapped; behaviour unchanged; the new phase P5b, before
  P6.'
resolved: 2026-12-09T09:30:04.084568900Z
---
# Reference-native Preflight Pins

## Question

The Preflight Pin keeps its observations in a Task frontmatter field of its own (`preflight-pin: {revision, refs, matches}`) beside the Document `refs`, which already carry Pins. The proposal [I0 — Consolidate Reference and Preflight Pinning](../../architecture/impact-handling/I0-reference-and-preflight-pinning.md) (with its [README](../../architecture/impact-handling/README.md); a proposal, not truth) moves them into qualified entries of `refs`, keeps a Task-level checkpoint, and migrates the existing Workspace, without changing what Preflight, readiness and scheduling do. This ticket is I0's decision gate and makes it the phase P5b between P5 and P6. Decide:

1. The exact schema of a Preflight observation in `refs`: a context-qualified observation on a ref (`refs[].pins.<context>`) or a separately qualified ref; field names; new relation kinds (e.g. `input`, `preflight-detail`) and which types may carry them.
2. Reference identity and uniqueness: which key makes two refs the same, and how parallel refs to one target (an `awaits` and a glob match, an authored pin and a Preflight observation) stay apart.
3. Provenance of generated refs: how a tool-materialized ref is told apart from a manual one, who owns it, and that it never overwrites a manual ref.
4. The Preflight Validation Record: its fields (revision, policy/schema version, Run), and what of `preflight-pin.revision` it takes over.
5. Converting legacy `preflight-pin.refs`/`matches`: keeping the union semantics of `matches`, and when the migration invalidates conservatively instead of mapping.
6. A derived read-only legacy view of `preflight-pin`, or none.
7. The migration CLI: which Tool and command, dry run, report, idempotency, recovery.
8. The order relative to P6 and [A Run on at-doc writes](TICKET-0141-a-run-on-at-doc-writes.md) (stays in P6 on the new model unless decided otherwise), and whether [Replacement characters from another clone](TICKET-0148-replacement-characters-from-another-clon.md) is done before the migration or its files are excluded.

Amends, as decided, [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), [Detailing T-0071: the Preflight Pin](TICKET-0129-detailing-t-0071-the-preflight-pin.md), [A Detail ticket naming a Task as a precondition](TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) and [A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md).

## Resolution

Grilled with the human on 2026-12-09 in four rounds (History). Input: the proposal [I0 — Consolidate Reference and Preflight Pinning](../../architecture/impact-handling/I0-reference-and-preflight-pinning.md) with its recheck against `70cad40`, a proposal, not truth. Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (items 5 and 9: where the Pin is kept), [Detailing P3](TICKET-0122-detailing-p3.md) (item 4: the field `preflight-pin`), [Detailing T-0071: the Preflight Pin](TICKET-0129-detailing-t-0071-the-preflight-pin.md), [A Detail ticket naming a Task as a precondition](TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) and [A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (the Pin's `refs`), and [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) (item 1: a ref carries Pins of other contexts too). [Detailing pins in common](TICKET-0085-detailing-pins-in-common.md), [The Preflight in P3](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md), [Detailing the History line](TICKET-0125-detailing-the-history-line.md), [Task status and Stage as one value](TICKET-0132-task-status-and-stage-as-one-value.md), [Detailing P5](TICKET-0143-detailing-p5.md) and [Detailing the Quality-check Stage](TICKET-0145-detailing-the-quality-check-stage.md) use the Preflight Pin only by name and behaviour and stay. New terms in `CONTEXT.md`: Pin Context, Materialized Reference, Preflight Validation Record; Pin and Preflight Pin amended. No ADR: a contained schema refactoring without a change of behaviour.

**Phase and order**

1. **P5b** (`architecture/roadmap/phase-5b-reference-native-preflight-pins.md`) comes after P5 and before P6, as P2b did; nothing is renumbered. P5b is I0 only. `T-0110 Detail P6` waits until P5b is done, since P6 builds on the new model. [A Run on at-doc writes](TICKET-0141-a-run-on-at-doc-writes.md), [Answered Blockers and Dialogue Decisions in the Task Prompts](TICKET-0146-answered-blockers-in-the-task-prompts.md) and [A Loop and its Group's defaults](TICKET-0147-a-loop-and-its-group-s-defaults.md) stay in P6; 0141 is decided there on the new model.
2. **No change of behaviour**: P5b is a persistence and contract refactoring. What makes a Pin stale, `next`, `start`, `finish`, the Quality check's exemption, `preflight: none`, the invalidation by a Group update, the own-Run exception and its restriction to tickets, and the finish-time observation race stay as they are. A correctness defect found during P5b becomes a ticket of its own, not a silent fix.
3. **Replacement characters**: the migration does not wait for [Replacement characters from another clone](TICKET-0148-replacement-characters-from-another-clon.md) and excludes no file: it changes a Task only in the fields it owns, the body and every other frontmatter field stay byte-identical, so U+FFFD is neither spread nor repaired; its report lists the files that contain one. The errand stays a prerequisite of detailing P6.
4. **Acceptance**: I0's criterion 8 ("Human accepts I0 before I1 starts") is P5b's usual phase review and close per [Reviewing a phase](TICKET-0070-reviewing-a-phase.md); the review records the implementation baseline, test results, compatibility limits and the remaining TOCTOU and Run-provenance gaps.
5. **The rest of the proposal** (I1–I7) goes onto the Map as one fog patch, "Impact handling (proposal I1–I7)", charted after P5b is accepted.

**The schema**

6. **Pins in refs**: a Preflight observation is a Pin on a ref, `refs[].pins.preflight: {revision: <n>}`, not a separately qualified ref. `pins` is a map keyed by Pin Context; P5b knows only `preflight`. The ordinary Pin stays `refs[].revision`, unchanged. The value stays a revision watermark of the target, as today, not a content revision.
7. **Relation kinds**: the existing `awaits` ref carries the Pin of an awaited ticket. Two new Task rels: `input` for a target matched by an `id` input or an input glob (targets: every type of `at-doc` and `at-roadmap` except `task`), and `detailed-by` for a Detail ticket that names the Task in `tasks` (targets: `ticket`), the mirror of that field, which stays the authority; it is no wait. `depends-on` stays unpinned.
8. **Identity**: a ref is identified by `(rel, id)`, the id canonical. A Task has at most one ref per `(rel, id)`, checked by `validate` and `lint`. A target that is awaited and matched has two refs, each with its own Pin; two selections that hit one target share one `input` ref. Uniqueness of the id alone was rejected: it would make the Tool re-rel a manual `awaits` ref into an `input` one. Other Document types get no new rule.
9. **Materialized References**: `input` and `detailed-by` are tool-owned rels, written only by `at-task` at the Preflight's `finish` and refused by `update`, `refine` and `at-doc`; so a generated ref never overwrites a manual one, and the rel is its provenance (no `provenance` block). An `input` ref carries `via: [id | glob]` (both where both hit it), so the set of glob matches stays computable for today's union check without per-input names. On a manual `awaits` ref only `pins.preflight` is tool-owned; a ref that stays when `awaits` is replaced keeps its Pin.
10. **Preflight Validation Record**: the Tool field `preflight-validation: {revision, policy, run?}` replaces `preflight-pin`. `revision` is the Task revision the Preflight checked; `policy` names the comparison rules, `v1` being today's (content revision for `at-doc` targets; revision and a `content` History line without one of the Task's own Runs for `at-roadmap` targets); `run` is the Preflight Run where `finish` had one. The comparison mode follows from the target's owner under `policy` and is not stored per Pin.
11. **`common`**: validates `pins.<context>` syntactically only (a known context, an integer from 1 to the target's revision), never stamps or renews such a Pin; the rule that a target without a content revision takes an ordinary Pin only on `reviews`, and the stale-Pin reporting of writes and `lint`, stay on `revision`. Preflight staleness stays `at-task`'s. Every Tool preserves `pins` on its writes.
12. **No legacy view**: no derived `preflight-pin`; `show`, `list` and the Stage selection of `at-task` and its tests move to the new form, and `openapi.yaml` describes it.

**The migration**

13. **`at-migrate preflight-pins`**: a separate Tool module `tools/migrate`, exposed as `at-migrate`, with its own `openapi.yaml` and derived CLI; a human command. It depends on the `task` module and writes every Task through `at-task`'s code (revision check, History), never through files of its own; it holds the legacy reader and the old stale check. A dry run by default, `--apply` writes; `--report <file>` is written before the first write and holds each Task's legacy block verbatim, so it is the backup. Each Task is written atomically; an interrupted run is completed by running it again; idempotent (a Task without `preflight-pin` is skipped). `--apply` re-checks every migrated Task and reindexes. The Tool is dropped in a later phase once no Workspace needs it.
14. **Coverage**: every Task with `preflight-pin`, in any status, done ones included, so the field leaves the schema. Afterwards only `at-migrate` reads it: `lint` reports a remaining one as an error and `next` and `start` refuse such a Task (exit 5), both naming `at-migrate preflight-pins`. The migration leaves `quality-check` blocks, `stage`, `status`, the body and every other field byte-identical.
15. **Mapping**: `revision` becomes `preflight-validation: {revision, policy: v1}`, without `run`. Each Handle in `matches` becomes an `input` ref with `via: [glob]` and the Pin `refs[<Handle>]`; membership comes only from the legacy `matches` and is never recomputed. Each other Handle in `refs` is classified by the Task's current declarations: an `id` input (`input`, `via: [id]`, or `[id, glob]`), an `awaits` ref (its Pin), a Detail ticket naming the Task (`detailed-by`); one target may yield several refs with the same Pin. Handles resolve to canonical ids. A Handle that does not resolve or fits no class is a conservative case: the Task keeps its faithful entries, gets no `preflight-validation` and a report line, and so counts as having no Pin and takes a Preflight again. No Pin is ever raised to a current revision.
16. **The migration's own write and verification**: its History line has the new operation `migrate` of class `lifecycle`, so its revision raise changes no precondition and hides no earlier stale History; `preflight-validation.revision` keeps the old value. The report gives each Task's stale or valid verdict before (legacy path) and after (new path) on the same Workspace state, the conservative cases, the Tasks with a pending Quality Check (exempt from the check) and the files with U+FFFD; `--apply` fails a Task whose verdicts differ outside a documented conservative case.

**Parked**: adapting every Tool that uses refs to this scheme (the ordinary Pin under `pins`, the remaining relation fields such as a Detail ticket's `tasks` or `blocked-by` as refs) is not P5b: the first would reopen item 6 for uniformity alone, the second is the proposal's Relationship Graph (I2). It goes into the fog patch of item 5.

## History

- 2026-12-09T08:59:33.795304800Z r1 agent:meta ticket create content — created
- 2026-12-09T08:59:38.794664700Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-09T09:01:51.774914900Z agent:meta log lifecycle — Round 1: Q1 Order [decision] — P5b after P5, before P6; T-0110 Detail P6 waits for P5b; TICKET-0141, -0146, -0147 stay in P6, 0141 decided on the new model; Q2 TICKET-0148 [decision] — no dependency: the migration changes only fields it owns, body and other frontmatter byte-identical, dry-run report lists files with U+FFFD; the errand stays a prerequisite of detailing P6; Q3 Reach [decision] — P5b is I0 only; I1–I7 one fog patch on the Map pointing to architecture/impact-handling/README.md; Q4 Acceptance [decision] — criterion 8 is the usual phase review and close of P5b; Q5 No behaviour change [decision] — finish-time race, own-Run exception and its tickets-only scope stay; a correctness defect found becomes its own ticket
- 2026-12-09T09:19:24.156383100Z agent:meta log lifecycle — Round 2: Q1 Where the observation sits [decision] — refs[].pins.preflight: {revision}, a map keyed by Pin Context, only preflight in P5b; ordinary Pin stays refs[].revision; value stays a revision watermark; Q2 Relation kinds [decision] — pin on the existing awaits ref; new tool-owned Task rels input (targets every at-doc and at-roadmap type except task) and detailed-by (ticket of kind detail, mirror of its tasks, no wait); depends-on unpinned; Q3 Identity [decision] — (rel, id) with canonical id, at most one ref per (rel, id) in a Task, checked by validate/lint; id-only uniqueness rejected (would make the Tool re-rel a manual awaits ref); no new rule for other types; Q4 Provenance [decision] — input and detailed-by written only by at-task at Preflight finish, refused by update, refine and at-doc; input carries via: [id|glob]; no provenance block; on awaits only pins.preflight is tool-owned and survives an awaits replacement; Q5 Validation Record [decision] — preflight-validation: {revision, policy, run?} replaces preflight-pin, policy v1 = today's rules, comparison mode derived from the target's owner, a Tool field; Q6 common [decision] — pins.<context> validated syntactically only, never stamped or renewed; ordinary Pin rules and stale reporting stay on revision; Q7 Legacy view [decision] — none
- 2026-12-09T09:25:53.719568900Z agent:meta log lifecycle — Round 3: Q1 Migration CLI [decision] — separate Tool module tools/migrate, at-migrate preflight-pins (human command, own openapi.yaml), depends on the task module and writes every Task through at-task's usecase (revision check, History operation migrate, class lifecycle), holds the legacy reader and old stale check; dry run by default, --apply, --report <file> before the first write (the report is the backup), idempotent, re-run completes an interrupted run, re-check and reindex; dropped in a later phase; Q2 Coverage [decision] — every Task with preflight-pin in any status; afterwards only at-migrate reads it, lint error and next/start exit 5 name at-migrate preflight-pins; quality-check, stage, status, body and other frontmatter byte-identical; Q3 Mapping [decision] — revision to preflight-validation {revision, policy: v1}, matches to input via glob, other refs classified by current declarations (id input, awaits, Detail ticket), unresolvable or unclassifiable entries: faithful entries kept, no preflight-validation, report line, never a pin raised to current; Q4 Own write and verification [decision] — migrate History line lifecycle, validation revision kept; report per Task before/after verdicts, conservative cases, pending Quality Checks, U+FFFD files; --apply fails a Task with differing verdicts outside a documented conservative case; Q5 Terms [decision] — Pin amended with Pin Context (Reference Pin under Avoid), Pin Context, Materialized Reference, Preflight Validation Record new, Preflight Pin redefined
- 2026-12-09T09:29:01.063767200Z agent:meta log lifecycle — Round 4: Q1 Amends [decision] — TICKET-0120 (items 5, 9), TICKET-0122 (item 4), TICKET-0129, TICKET-0134, TICKET-0137, TICKET-0083 (item 1); not 0085, 0121, 0125, 0132, 0143, 0145; Q2 ADR [decision] — none, the ticket is the source of truth; Q3 Shared understanding — confirmed; Parked: adapting all Tools that use refs (the ordinary Pin under pins, the remaining relation fields such as tasks and blocked-by as refs) goes into the fog line Impact handling (proposal I1–I7)
- 2026-12-09T09:29:02.344492000Z agent:meta log lifecycle — Closing: shared understanding confirmed by the human after four rounds; Parked: normalizing the remaining relation fields (tasks, blocked-by, …) into refs and a uniform Pin Context for the ordinary Pin, into the Map's fog Impact handling (proposal I1–I7)
- 2026-12-09T09:30:04.088448900Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
