# Adaptations of prototype

Adapted from `skills/engineering/prototype` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/prototype.patch` (ticket 062, Adapted upstream skills).

Only step 6 is adapted in this phase (ticket 076 item 4, Detailing P2b; ticket 107 item 7, Detailing the setup, wayfinder and prototype adaptation); the rest of the skill stays upstream's until a later phase adapts it.

## Step 6 without git

- **No commit, no branch**: the prototype stays where rule 1 put it in the agent-tools Workspace, marked as a prototype, or in a scratch directory outside the Workspace when the user wants the Workspace untouched; the skill asks which before building it. Why: the product never uses git for its own operation, and a throwaway branch has no place in a Workspace.
- **The answer goes into the ticket's resolution**: the verdict and the question it settled, linking the prototype by its path relative to the Workspace root; without a ticket, into the final message. Why: wayfinder's prototype tickets are decisions, read from their resolution.
- **"Fold any validated decision into the real code" is dropped**: the decision lives in the resolution. Why: a prototype ticket decides; building the decision is later work.
- **Deleting the prototype is the user's call.** Why: the skill cannot know when the prototype has served its purpose.
- **`agents/openai.yaml`** stays unchanged.

## Fixes from the P2b test chart (ticket 109 item 7; ticket 112)

- **The prototype is linked by its path relative to the ticket's file**, not the Workspace root. This replaces the link in the entry "The answer goes into the ticket's resolution" above. Why: one link convention for bodies in the store, as its generated lines use; a link relative to the Workspace root breaks where the ticket is read (finding 8).
