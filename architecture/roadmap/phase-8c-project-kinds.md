# P8c — Project Kinds

**Goal**: a Transformation can have any Project Kind. Everything specific to a kind is in the kind's directory, a user adds a kind of their own without touching this repository, and no Tool knows a kind by name.

Inserted between P8b and P9 as P2b and P5b were, nothing renumbered. It needs nothing of P8 and P8b, and comes before P9, which writes the first Prompt Templates of a kind and puts them straight into its directory. The rules are in [Project Kinds as directories](../../roadmap/ticket/TICKET-0209-project-kinds-as-directories.md), whose items are named below.

**Deliverables**:
- **The directories of the kinds** (items 1 to 5): `kinds/migration/`, `kinds/creation/` and `kinds/documentation/`, shipped in `dist/kinds/`; the lookup over the installation and `.agent-tools/kinds/` in `common`, with the error for an unknown kind.
- **The config as the only source of the kind** (item 6): `vars.kind` from anywhere else refused, the Brief's `kind` optional and unread.
- **Prompt Templates by kind** (items 7 and 8): the entry `kind:` of the Template Search Path in every Tool that looks up templates, `at-template which` and `lint` included; `kinds` removed from the frontmatter, the shipped templates and Java; `kind:` in this repository's `template.search-path`.
- **`at-workspace init` from the Seed File** (items 9 to 12): the format of `seed.yaml`, the three shipped Seed Files, no `TransformationKind` in Java, `init` in a directory whose `.agent-tools/` has no `config.yaml`.
- **`init --new-kind`** (items 13 and 14): `kinds/_template/` with its dummy files.
- The contracts, `README.md` and the Tools' help, without a list of kinds.

**Done when**:
- `init` for each of the three kinds creates what it did before, apart from the Brief's `kind`, shown by its existing tests.
- A test goes the way of a user: `init --kind <new> --new-kind`, a changed Seed File and a Prompt Template of its own, `init --kind <new>`, and `at-template render` takes the kind's template.
- An unknown kind stops `init`, `at-template render` and `at-task create` with the list of the kinds found.
- A search over the main sources of `tools/` finds no kind by name.

**To add detail**:
- The exact fields and the schema of `seed.yaml`, and what its templates can name.
- What the Tools do in a directory whose `.agent-tools/` has kinds but no `config.yaml` yet: Workspace discovery takes it for a Workspace.
- Whether `kind:` takes a subdirectory such as `kind:{role}/`, as `builtin:` does.
- Which Prompt Templates get a dummy file: their names come from P9.

**Next**: [P9](phase-9-prompts-and-running-agents.md).
