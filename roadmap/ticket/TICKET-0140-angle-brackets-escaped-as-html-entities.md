---
id: TICKET-01M907P58DDFX8K9P7WMDC19VT
handle: TICKET-0140
type: ticket
title: Angle brackets escaped as HTML entities in JSON output
status: resolved
revision: 3
created: 2026-12-04T09:55:37.869570400Z
updated: 2026-12-06T20:37:43.495544521Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: errand
driver: agent
gist: 'Not a Tool defect: GsonJsonCodec writes < and > plainly (setHtmlSafe(false)
  since P0); the entities came from the display of the 2026-12-04 session; a P5 regression
  test guards it.'
resolved: 2026-12-06T20:37:43.486089386Z
---
# Angle brackets escaped as HTML entities in JSON output

## Question

at-task approve T-0079 and at-task group update p3b printed angle brackets in the description and History of their JSON output as HTML entities (&lt;next part&gt;, agent:&lt;role&gt;), while the files store < and > and at-template render prints them plainly. Where does the escaping happen (the rendering of description on read, or the JSON writer), which commands and Tools are affected, and should JSON output carry the text unescaped? Seen on 2026-12-04 after T-0079; non-blocking.

## Resolution

Decided with the human on 2026-12-06 while detailing P5 (T-0099, its History holds the rounds), after a look at the code. Not a defect of the Tools: every Tool writes JSON through the one shared writer `GsonJsonCodec` in `common`, which turns Gson's HTML-safe escaping off (`setHtmlSafe(false)`) and has since P0; Gson would write `<`, never `&lt;`, even with it on. The only producer of `&lt;` in the Tools is the template function `html`, which runs only where a template calls it. `at-task show T-0079` and `at-task group show p3b` print `<next part>` and `agent:<role>` plainly, as did `at-task approve T-0099` on 2026-12-06. The entities came from the layer that displayed the output in the session of 2026-12-04, not from the Tools' stdout.

1. **Nothing to fix** in the Tools' JSON output.
2. **A regression test** guards it: `GsonJsonCodec` writes a string with `<`, `>` and `&` back unchanged, compact and pretty; built in P5.

## History

- 2026-12-04T09:55:37.820161100Z r1 agent:meta ticket create content — created
- 2026-12-06T20:37:42.400626932Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-06T20:37:43.488253456Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
