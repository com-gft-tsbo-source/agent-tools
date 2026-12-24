---
id: TICKET-01MAKSQWN80NKN03170Z6MB2ZY
handle: TICKET-0162
type: ticket
title: LauncherArgumentsTest under a non-UTF-8 locale
status: open
revision: 1
created: 2026-12-24T10:32:25.004613549Z
updated: 2026-12-24T10:32:25.004613549Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: errand
driver: agent
---
# LauncherArgumentsTest under a non-UTF-8 locale

## Question

mvn verify fails in assembly's LauncherArgumentsTest (anArrowACheckMarkAndCjkTextComeBackIntactThroughAtTaskLog) when the build runs under LC_ALL=C on Linux: the arrow, check mark and CJK text come back as '?'. Under LC_ALL=C.UTF-8 it passes. bin/launcher.sh already runs the JVM under C.UTF-8, so the loss is likely on the test's side: the surefire JVM, under the C locale, encodes the arguments it passes to bash in ASCII. Make the test independent of the build's locale (e.g. run the launcher process with a UTF-8 locale or pass the arguments through a file), or document the requirement. Found in T-0124.

## History

- 2026-12-24T10:32:24.958969547Z r1 agent:coder ticket create content — created
