#!/usr/bin/env bash
# Checks that every patch is current and that pristine copy + patch = adapted skill, and that
# THIRD-PARTY-NOTICES.md is current. Exit 1 on any mismatch. Run by the pre-commit hook (ticket 062).
. "$(dirname "$0")/lib.sh"

failures=0
fail() { echo "check: $*" >&2; failures=$((failures + 1)); }

while read -r name path; do
  if [ ! -d "$ADAPTED/$name" ]; then fail "missing adapted skill: plugins/core/skills/$name"; continue; fi
  if [ ! -f "$PATCHES/$name.patch" ]; then fail "missing patches/$name.patch: run scripts/skills/refresh.sh"; continue; fi
  work=$(mktemp -d)
  copy_normalized "$UPSTREAM/$path" "$work/a"
  copy_normalized "$ADAPTED/$name" "$work/b"
  sed 's/\r$//' "$PATCHES/$name.patch" > "$work/committed.patch"
  skill_patch "$work" > "$work/expected.patch"
  if ! cmp -s "$work/committed.patch" "$work/expected.patch"; then
    # Once more from fresh copies: right after files are written, Windows may briefly hold them locked.
    rm -rf "$work/a" "$work/b"
    copy_normalized "$UPSTREAM/$path" "$work/a"
    copy_normalized "$ADAPTED/$name" "$work/b"
    skill_patch "$work" > "$work/expected.patch"
  fi
  if ! cmp -s "$work/committed.patch" "$work/expected.patch"; then
    fail "patches/$name.patch is stale: run scripts/skills/refresh.sh"
  else
    cp -r "$work/a" "$work/applied"
    if [ -s "$work/committed.patch" ] && ! (cd "$work/applied" && git apply --whitespace=nowarn -p1 "$work/committed.patch"); then
      fail "patches/$name.patch does not apply to upstream/matt-pocock-skills/$path"
    elif ! git diff --no-index --quiet "$work/applied" "$work/b"; then
      fail "upstream/matt-pocock-skills/$path + patches/$name.patch differs from plugins/core/skills/$name"
    fi
  fi
  rm -rf "$work"
done < <(manifest_skills)

if ! cmp -s <(notices) <(sed 's/\r$//' "$NOTICES" 2>/dev/null); then
  fail "plugins/core/THIRD-PARTY-NOTICES.md is stale: run scripts/skills/refresh.sh"
fi

[ "$failures" -eq 0 ] || exit 1
echo "check: $(manifest_skills | wc -l | tr -d ' ') skills consistent with upstream $(manifest_get tag)"
