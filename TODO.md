# Todo

- A task that details the group it is in needs to block every task until it is approved/done
- at-task needs a find command

## Labels & Annotations

- All objects shall receive labels.
- The find command needs to work with labels.
- All objects shall receive annotations.
- The find command needs to work with annotations.
- annotations can have values. the value starts after the first `=` symbol:
   xxx -> Annotation `xxx` without value
   xxx= -> Annotation `xxx` without value
   xxx=yyy -> Annotation `xxx` with value `yyy`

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
