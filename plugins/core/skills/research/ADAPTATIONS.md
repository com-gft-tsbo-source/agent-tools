# Adaptations of research

Adapted from `skills/engineering/research` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/research.patch` (ticket 062, Adapted upstream skills).

## The findings become a Research Note (ticket 101, Detailing the Research Note)

- **Steps 2 and 3**: the background agent writes its findings as a Research Note through `at-doc` (`create --type research-note` with `question` and `sources`, the body filled in, `revise`, `submit`) instead of a Markdown file wherever the repo keeps notes. Why: in an agent-tools Workspace every Document is written through its Tool, so the Note is checked (at least one source, each with a `url` or `path`), carries a lifecycle the human approves, and can be referenced by a ticket's Resolution.
- **A ticket ref**: when the research decides a ticket, the agent is given its Handle and adds `--ref derives-from=<Handle>`; without one the skill runs on its own. Why: wayfinder's research tickets point to their Note, and `at-doc` checks the ref across stores.
- **The author `agent:researcher`**: set for every `at-doc` call. Why: the Tools record who wrote and submitted the Note.
- **No Workspace, no fallback**: without a Workspace or `at-doc` the agent says so and stops. Why: the adapted skills work only in a Workspace; a loose file would bypass the store.
- **`description`**: names the Research Note instead of a Markdown file in the repo. `agents/openai.yaml` stays unchanged, since its short description still fits.
