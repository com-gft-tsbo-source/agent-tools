---
handle: ADR-0001
type: adr
title: Two identities per Document — internal Document ID and Handle
status: approved
created: 2026-11-05
author: human:Thomas Brunko
refs: []
---

# Two identities per Document: internal Document ID and Handle

Every Document is identified internally by a typed ULID (`SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0NA`), and the Tools' core works with nothing else. On top of that, each Document gets a short Handle (`SPEC-0007`). Humans **and Agents** only ever see and type the Handle, and the Tools translate it to the Document ID at the adapter boundary (CLI input, rendered Prompts). We chose ULIDs so that creating an identity never needs a central counter. That keeps identities safe under Parallel Mode and lets Workspaces be merged. Handles exist because LLMs reliably mistype or invent long random IDs, while short sequential names survive being copied through a Prompt.

## Considered Options

- **Handles only** (`SPEC-0007` as the identity): readable, but the counter becomes the identity. Concurrent writers and merged Workspaces can then produce collisions that change identity.
- **Path as identity**: renaming or moving a file would break every Reference.
- **ULID/UUID everywhere, including Prompts**: Agents would have to copy 26–36 random characters exactly. Copying errors would silently create broken References.

## Consequences

- Handles still need a per-Workspace counter, but it only affects display. A Handle is never changed or reused, and may be renumbered only when Workspaces are merged.
- Every Tool boundary (CLI, later HTTP/MCP, the template Tool) must translate Handles to Document IDs. Frontmatter written by hand with Handles is normalised on the next Tool write.
- Details: [Document identity and types](../roadmap/tickets/006-document-identity-and-types.md).
