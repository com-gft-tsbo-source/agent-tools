# Todo

- Approving a task should require just one command.

## Output

This is just a reminder on small changes that I would like to have:

- The output of `at-task list --format md` and `at-task find --format md ...`
  Columns: group, handle, revision, type/kind, status/state, title, role, depends-on, labels
- The output of `at-doc list --format md` and `at-doc find --format md ...`
  Columns: handle, revision, type, status, title, role, depends-on, labels
- The output of `at-roadmap list --format md` and `at-roadmap find --format md ...`
  Columns: handle, revision, type/kind, status, title

The 'type/kind' output should be one column, merging type and kind to this rule:

- If 'kind' is unique accross all 'types' just print 'kind'
- If 'kind' is not unique accross all 'types', print 'kind(type)' for only the duplicate types.

The 'status/state' output should be one column, merging type and kind to this rule:

- If 'state' is unique accross all 'types' just print 'state'
- If 'state' is not unique accross all 'status', print 'state(status)' for only the duplicate types.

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

