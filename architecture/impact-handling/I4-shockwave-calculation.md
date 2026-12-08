# I4 — Deterministic Shockwave calculation

**Depends on:** I1, I2; I3 is not a technical prerequisite.  
**Outcome:** A read-only, deterministic and explainable calculation of all potentially impacted Documents, for an identified content change. No automatic remediation or persisted Impact is required yet.

## Concepts and objects

| Object | Purpose |
|---|---|
| Change | One identified content transition or atomic batch, with before/after state and graph coverage. |
| Propagation Policy | Versioned mapping from relation kind, direction and relevant change category to permitted traversal. |
| Impact Graph | Projection of I2 relationships; not the scheduling graph; cycles permitted. |
| Origin | Changed Document (or explicitly supported artifact), with before/after identities and revision/hash. |
| Shockwave | Immutable calculation result, bound to change, policy and graph snapshot. |
| Reachability | Per-target shortest distance, origin provenance and relevant edges/paths. |
| Wavefront | Targets with equal minimum distance in one Shockwave. |

```mermaid
flowchart TD
    C["Change with before/after edges"] --> CALC["Shockwave calculator"]
    G["I2 graph snapshot"] --> IG["Impact projection"]
    P["Versioned propagation policy"] --> IG
    IG --> CALC
    CALC --> S["Immutable calculation result"]
    S --> W["Wavefronts"]
    S --> R["Reachability and explanation"]
```

## Proposed default propagation policy

Normalized relations are stored as declaring source -> target. `inverse` traverses from target to source; `forward` from source to target. Policy is explicit and versioned, not inferred by an LLM.

| Relation | Proposed traversal / condition |
|---|---|
| `depends-on`, `derives-from`, `implements`, `reviews`, `awaits`, `details` | Inverse: dependants, derived results, implementations, reviews and detail records. A wait edge is not automatically semantic evidence of change; treat it as a conservative candidate. |
| `input` / `inputs` (including resolved globs) | Inverse: artifact/Document -> consumer. |
| `outputs` / enrich | Forward: producing Task -> actual artifact or declared enrich target; only known realized Document IDs are candidates. |
| `group`, `part-of` | No default traversal; avoid sibling explosion. Explicit conditional inverse propagation for Group vars/default changes or Map Destination/Notes where actual applicability is known. |
| `template` / inherited configuration | Inverse for changed effective template or inherited values. |
| `supersedes`, `amends` | Explicit replacement/change semantics: seed old and new identity when the change invalidates consumers of the predecessor. Do not follow all historical versions blindly. |
| `evidence` / `sources` | Inverse for changed supported source artifacts; external URL changes not inferred automatically. |
| Set/Loop, generator/update relations | Direction according to actual generated data and consumers; include derived instances when semantics justify it. |
| Preflight materialized reference metadata / pin renewal | No standalone propagation for administrative changes; traverse the underlying semantic relationship once. Actual changed selection membership or prerequisite content is a distinct change. |
| Future Impact administrative relations | Exclude by default; otherwise Impact tracking can trigger itself. |
| Unrecognized extension | Report as unclassified; do not silently claim complete coverage. Set a conservative explicitly approved fallback or refuse a complete result. |

This table is a decision starting point. Encode built-ins centrally or in an agreed extension to relation schema metadata (`x-rels`); policies may also cover non-ref fields. Define whether origin-specific changed fields influence policy; default conservatively where unsure.

## Algorithm and reproducibility

1. Obtain a coherent graph snapshot and the change's before/after state. Include relevant removed/old edges as well as added/new edges. Preserve edge temporal provenance; the union is a conservative candidate graph, not a claim that every path existed simultaneously.
2. Apply the versioned policy to construct the directed traversal adjacency. Start multi-source BFS at the origin identity set (distance zero); handle successor identities and tombstones explicitly. Do not put unchanged upstream objects into the origin set merely because they are referenced.
3. Visit each node at its minimal distance, deduplicate by stable identity, and retain all equal-shortest predecessor edges. Preserve relevant alternate edges and origin attribution separately; do not enumerate all simple paths (exponential and unbounded on large graphs). If per-origin distance is required, compute it explicitly rather than infer it from global distance.
4. Return candidates sorted by distance, then stable ID, with typed traversal edges, direction, revisions and origin attribution. Record graph/policy fingerprint, change occurrence, calculation time, completeness and limits. Origins are shown as distance-zero context, not candidates solely by being origins.
5. Complete transitive traversal is default. Depth or count limits produce explicitly partial results and cannot support an unqualified complete assessment. Cycle tolerance is required. Do not stop because an intermediate item was semantically unaffected; that is I6 assessment, not deterministic calculation.

Illustrative result:

```yaml
change-id: C-0001
policy: default-v1
complete: true
origins:
  - document: ADR-0007
    before: 3
    after: 4
candidates:
  - target: SPEC-0003
    distance: 1
    predecessors:
      - node: ADR-0007
        relation: depends-on
        direction: inverse
  - target: T-0042
    distance: 2
    predecessors:
      - node: SPEC-0003
        relation: implements
        direction: inverse
```

Handles in examples are illustrative; persist stable Document IDs in the implementation. A real result includes snapshot/hash, edge provenance and target revisions. When a before-image is unavailable, fail or explicitly label incomplete; do not promise full removed-edge coverage from the current graph alone.

## Tools

- `common`: policy registry, projection, BFS, stable result serialization, explanation graph, no writes to candidate Documents.
- Introduce `at-impact` initially as a read-only executable using the existing OpenAPI-derived CLI pattern. Proposed commands: `calculate --change <id> --format json`, `graph --change <id>`, `explain --change <id> --target <handle>`. Exploratory `--origin` and `--depth` may be offered but must state coverage. No second standalone `at-shockwave` store or executable is required.
- `at-roadmap`, `at-task`, `at-doc`: supply data through I2 contracts; no owner bypass.

## Acceptance criteria

- Chain, diamond, directed cycle, parallel relation and disconnected-node fixtures yield correct shortest distances and stable candidate order.
- Multiple paths and origins are explainable; memory/time do not require enumeration of all simple paths (BFS O(V+E) on the projected graph, excluding optional per-origin analysis and serialization).
- Map/Group membership does not traverse all siblings by default; configured field-sensitive policies work.
- Deleted/removed reference and superseded target fixtures reach former consumers as well as new consumers.
- Unknown edges, unavailable stores, stale snapshots and truncation are explicitly reported.
- Same change, graph and policy give semantically identical results; no candidate is modified and no assessment is implied by reachability.

## Reference pins as evidence, not traversal gates

Use I2's normalized reference edges, including I0 generated input/detail relationships where policy allows. A stale pin is evidence of a version mismatch; a current pin does not imply transitive semantic validity. Do not prune an edge or candidate based on pin state or own-Run provenance. A pin-only acknowledgement must not cause another Shockwave; genuine source content changes, removed edges and changed selections still can. Deduplicate equivalent graph edges without losing distinct selection or relation provenance. Test propagation through a locally valid Task pin downstream of an unchanged Spec whose ADR was superseded.
