# Adaptations of domain-modeling

Adapted from `skills/engineering/domain-modeling` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/domain-modeling.patch` (ticket 062, Adapted upstream skills).

## The glossary is `CONTEXT.md` (ticket 062 item 4, ticket 104, Detailing the domain-modeling adaptation)

- **`CONTEXT.md` and `CONTEXT-MAP.md`** replace `GLOSSARY.md` and `GLOSSARY-MAP.md` in `SKILL.md`, `GLOSSARY-FORMAT.md` and the `description`; the map's example heading is "Context Map". Why: agent-tools Workspaces keep their glossary in `CONTEXT.md`, and the other adapted skills read it there.
- **`GLOSSARY-FORMAT.md` keeps its filename**, only its content changes. Why: the patches are written without rename detection, so a renamed file would be a delete and an add, and every upstream change to it a conflict in `scripts/skills/update.sh`; unrenamed, it merges three-way.
- **"Workspace root" instead of "repo root"**. Why: the glossary lives with the Workspace the skill works in.

## ADRs are written through `at-doc` (ticket 062 items 3 and 8, ticket 104)

- **One store**: all ADRs are Documents of the Workspace's doc store, named by Handle; upstream's per-context `docs/adr/` directories are dropped, and a context-specific ADR names its context in its title or Context paragraph. Why: a Workspace has one doc store; a context in it is an open question (ticket 105, Contexts in the doc store).
- **The steps**: `at-doc create --type adr`, the body filled along its skeleton, `revise`, `submit`, the Handle reported; approving is the human's. `ADR-FORMAT.md` gets a section "Writing one" and drops "Numbering", the Status frontmatter and the lazy creation of `docs/adr/`. Why: `at-doc` numbers ADRs, creates the directory and keeps the status as the Document's lifecycle; hand-written ADRs would bypass the store.
- **The body** follows the skeleton `at-doc` creates (title, context, decision, why, then `## Considered Options` and `## Consequences`, which may stay empty). Why: the skeleton is the store's; upstream's "a single paragraph is enough" still holds.
- **Refs**: `--ref derives-from=<Handle>` for the ticket or Task that drives the decision, `--ref depends-on=<ADR Handle>` for ADRs it builds on. Why: the store checks refs and draws them, so a decision can be traced to where it came from.
- **Changing a decision**: a new subsection "Cross-reference with ADRs" in `SKILL.md`; an approved ADR is never edited, the skill names the contradiction and asks the human to run `supersede`, then fills in the new draft. Why: `supersede` is not an Agent Command, and an approved ADR is frozen.

## Workspace only, with an author (ticket 062 item 3, ticket 104)

- **A section "Workspace"** in `SKILL.md`: `at-doc` from the `PATH` or the Workspace's `dist/bin`; the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:modeler`; without a Workspace or `at-doc` the whole skill says so and stops. Why: the adapted skills work only in a Workspace, and without an author set the Tools would record the ADR as written by a human.
- **`description`**: names the Workspace, `CONTEXT.md` and `at-doc`. `agents/openai.yaml` stays unchanged, since its short description still fits.
- **No calls to other skills**: domain-modeling calls none, so there is nothing to qualify (ticket 076 item 4).
