# Todo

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
