---
id: 095
title: Body skeletons read through the file port
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [93]
---

## Question

Detailing T-0056 against the code. [Shared pieces for the roadmap store](093-shared-pieces-for-the-roadmap-store.md) item 4 fixes `new BodySkeletons(List<Path> dirs)`, but `doc`'s `Drafts.skeleton` reads each `<name>.body.md` through the `TextFiles` port (`common.port`), which `DocModule` passes as `context.files()`. With the directory list alone, a class in `common.usecase` would read the filesystem itself, against the Clean Architecture of every Tool, and its tests could not use a fake port. Open: how `BodySkeletons` reads its files, and who builds it for `doc`.

## Resolution

Grilled with the human on 2026-11-26. Amends [Shared pieces for the roadmap store](093-shared-pieces-for-the-roadmap-store.md) item 4. No new term, no ADR.

1. **The constructor takes the port**: `new BodySkeletons(TextFiles files, List<Path> dirs)` with `render(String name, String title)`, otherwise as 093 item 4 decides. Reading the files with `java.nio.file.Files`, or passing the port to each `render`, was rejected.
2. **`DocModule` builds it**: `DocModule.drafts` builds `new BodySkeletons(context.files(), skeletons)` from today's directory list (the Workspace's `types/`, then the installation's) and passes it to `Drafts` in place of the `List<Path> skeletons` parameter. `Drafts` keeps `skeletonName` and no longer knows the directories.
3. **Tests**: `BodySkeletonsTest` reads through `NioTextFiles` in a `@TempDir`, as the other tests in `common` do; `common` has no fake `TextFiles`, and a test needs none.
