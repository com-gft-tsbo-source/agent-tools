#!/usr/bin/env bash
# Takes over a new upstream release: update.sh [<tag>] (default: the newest v* tag).
# Clones the manifest's URL at the tag into a temporary directory, merges each adapted skill three-way
# (base: the old pristine copy, ours: the adapted skill, theirs: the new upstream), replaces the pristine
# copies and LICENSE, updates upstream.yaml and, without conflicts, runs refresh.sh (ticket 062).
. "$(dirname "$0")/lib.sh"

url=$(manifest_get url)
old_tag=$(manifest_get tag)
tag=${1:-$(git ls-remote --tags --refs "$url" 'v*' | sed 's#.*refs/tags/##' | sort -V | tail -n 1)}
[ -n "$tag" ] || die "no release tag found at $url"
[ "$tag" != "$old_tag" ] || { echo "update: already at $tag"; exit 0; }
git -C "$ROOT" diff --quiet HEAD -- "$UPSTREAM" "$ADAPTED" "$PATCHES" \
  || die "update: commit or stash the changes under upstream/, plugins/core/skills/ and patches/ first"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
git clone --quiet --depth 1 --branch "$tag" "$url" "$work/clone" 2>/dev/null || die "update: cannot clone $url at $tag"
commit=$(git -C "$work/clone" rev-parse HEAD)

conflicts=0
conflict() { echo "conflict: $*" >&2; conflicts=$((conflicts + 1)); }

while read -r name path; do
  if [ ! -d "$work/clone/$path" ]; then conflict "$name: $path no longer exists upstream at $tag"; continue; fi
  s="$work/$name"
  copy_normalized "$UPSTREAM/$path" "$s/base"
  copy_normalized "$work/clone/$path" "$s/theirs"
  copy_normalized "$ADAPTED/$name" "$s/ours"
  : > "$s/empty"
  while read -r f; do
    b="$s/base/$f"; t="$s/theirs/$f"; o="$s/ours/$f"; target="$ADAPTED/$name/$f"
    if [ -f "$b" ] && [ -f "$t" ] && [ -f "$o" ]; then
      cmp -s "$b" "$t" && continue
      rc=0; git merge-file -p -L adapted -L "$old_tag" -L "$tag" "$o" "$b" "$t" > "$s/merged" || rc=$?
      [ "$rc" -lt 128 ] || die "update: git merge-file failed on $name/$f"
      cp "$s/merged" "$target"
      [ "$rc" -eq 0 ] || conflict "$name/$f: $rc conflict(s) marked"
    elif [ ! -f "$b" ] && [ -f "$t" ]; then
      if [ ! -f "$o" ]; then mkdir -p "$(dirname "$target")"; cp "$t" "$target"
      elif ! cmp -s "$o" "$t"; then
        rc=0; git merge-file -p -L adapted -L "(none)" -L "$tag" "$o" "$s/empty" "$t" > "$s/merged" || rc=$?
        cp "$s/merged" "$target"; conflict "$name/$f: added both upstream and in the adaptation"
      fi
    elif [ -f "$b" ] && [ ! -f "$t" ]; then
      if [ -f "$o" ] && cmp -s "$o" "$b"; then rm "$target"
      elif [ -f "$o" ]; then conflict "$name/$f: deleted upstream, changed in the adaptation"
      fi
    elif [ -f "$b" ] && [ -f "$t" ] && ! cmp -s "$b" "$t"; then
      conflict "$name/$f: changed upstream, deleted in the adaptation"
    fi
  done < <(cd "$s" && find base theirs ours -type f | sed 's#^[^/]*/##' | sort -u)
done < <(manifest_skills)

while read -r name path; do
  [ -d "$work/clone/$path" ] || continue
  rm -rf "${UPSTREAM:?}/$path"
  mkdir -p "$(dirname "$UPSTREAM/$path")"
  cp -r "$work/clone/$path" "$UPSTREAM/$path"
done < <(manifest_skills)
cp "$work/clone/LICENSE" "$UPSTREAM/LICENSE"
sed -i -e "s/^tag: .*/tag: $tag/" -e "s/^commit: .*/commit: $commit/" -e "s/^imported: .*/imported: $(date +%F)/" "$MANIFEST"

if [ "$conflicts" -gt 0 ]; then
  echo "update: $old_tag -> $tag with $conflicts conflict(s); resolve them in plugins/core/skills/, then run scripts/skills/refresh.sh" >&2
  exit 1
fi
"$(dirname "$0")/refresh.sh"
echo "update: $old_tag -> $tag; review the diff, then commit"
