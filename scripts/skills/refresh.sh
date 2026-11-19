#!/usr/bin/env bash
# Regenerates patches/<name>.patch from the pristine copy and the adapted skill, and THIRD-PARTY-NOTICES.md.
# The adapted skill in plugins/core/skills/ is the source of truth (ticket 062).
. "$(dirname "$0")/lib.sh"

mkdir -p "$PATCHES"
manifest_skills | while read -r name path; do
  [ -d "$ADAPTED/$name" ] || die "missing adapted skill: plugins/core/skills/$name"
  work=$(mktemp -d)
  copy_normalized "$UPSTREAM/$path" "$work/a"
  copy_normalized "$ADAPTED/$name" "$work/b"
  skill_patch "$work" > "$PATCHES/$name.patch"
  rm -rf "$work"
  echo "patches/$name.patch: $(grep -c '^diff --git' "$PATCHES/$name.patch" || true) file(s) changed"
done
notices > "$NOTICES"
