# Todo

- Approving a task should require just one command.
- A task that details the group it is in needs to block every task until it is approved/done

## Output

This is just a reminder on small changes that I would like to have:

- The output of `at-doc list --format md` and `at-doc find --format md ...`
  Columns: handle, revision, type/kind, status/state, title, refs, labels
- The output of `at-review list --format md` and `at-review find --format md ...`
  Columns: handle, revision, type/kind, status/state, title, refs, labels
- The output of `at-spec list --format md` and `at-spec find --format md ...`
  Columns: handle, revision, type/kind, status/state, title, refs, labels
- The output of `at-task list --format md` and `at-task find --format md ...`
  Columns: group, handle, revision, type/kind, status/state, title, role, refs, labels
- The output of `at-doc list --format md` and `at-doc find --format md ...`
  Columns: handle, revision, type, status, title, role, refs, labels
- The output of `at-roadmap list --format md` and `at-roadmap find --format md ...`
  Columns: handle, revision, type/kind, status, title, refs, labels

The 'type/kind' output should be one column, text centered on th `/`-symbol

The 'status/state' output should be one column, text centered on th `/`-symbol

A column 'refs' should contain the handles of ref-objects:
- The handle as `H-NNNN` for all depends that are relevant (i.e. tasks that are not done)
- The handle as `(H-NNNN)` for all depends that are no more relevant (i.e. tasks that are done)
- Only put user-relevant objects here (i.e. the `depends-on` of tasks)

## Agents

I'd like a more detailed agent configuration for the 'role'. Agents can be specified as '<type 1>/<type 2>/<type 3>/...'.
- This corresponds to a path on disc: `agents/<type 1>/<type 2>/<type 3>/...`
- For every directoy that exists, we look for a template 'role.tmpl.md'. If it exists, it will be rendered and consitutes a set of agent instructions.
- The templates are loaded in directory order: `agents/<type 1>/role.tmpl.md' first, then `agents/<type 1>/<type 2>/role.tmpl.md' ...
- A non-existent '<type x>' directory or 'role.tmpl.md' will be silently ignored.

Purpose is to have generic and also highly specific agents:

- An agent 'coder' reads its role from `agent/coder/role.tmpl.md` and is a generic coding agent.
- An agent 'coder/c' reads its role from `agent/coder/role.tmpl.md` and `agent/coder/c/role.tmpl.md`. This would be an agent to write C code.

The roles shoud be composabler. I.e. an agent to code microservices in C would be 'coder/c:coder/microservices':

- Reads its role from `agent/coder/role.tmpl.md` and `agent/coder/c/role.tmpl.md`.
- Additionally reads a role from `agent/coder/microservices/role.tmpl.md`.

-rwxr-xr-x 1 GFT+tsbo 4096 707 Dec  1 14:27 ./dist/bin/at-doc
-rwxr-xr-x 1 GFT+tsbo 4096 713 Dec  1 14:27 ./dist/bin/at-review
-rwxr-xr-x 1 GFT+tsbo 4096 715 Dec  1 14:27 ./dist/bin/at-roadmap
-rwxr-xr-x 1 GFT+tsbo 4096 709 Dec  1 14:27 ./dist/bin/at-spec
-rwxr-xr-x 1 GFT+tsbo 4096 709 Dec  1 14:27 ./dist/bin/at-task
-rwxr-xr-x 1 GFT+tsbo 4096 717 Dec  1 14:27 ./dist/bin/at-template
-rwxr-xr-x 1 GFT+tsbo 4096 719 Dec  1 14:27 ./dist/bin/at-wayfinder
