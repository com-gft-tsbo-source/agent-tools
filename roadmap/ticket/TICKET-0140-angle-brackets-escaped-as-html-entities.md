---
id: TICKET-01M907P58DDFX8K9P7WMDC19VT
handle: TICKET-0140
type: ticket
title: Angle brackets escaped as HTML entities in JSON output
status: open
revision: 1
created: 2026-12-04T09:55:37.869570400Z
updated: 2026-12-04T09:55:37.869570400Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: errand
driver: agent
---
# Angle brackets escaped as HTML entities in JSON output

## Question

at-task approve T-0079 and at-task group update p3b printed angle brackets in the description and History of their JSON output as HTML entities (&lt;next part&gt;, agent:&lt;role&gt;), while the files store < and > and at-template render prints them plainly. Where does the escaping happen (the rendering of description on read, or the JSON writer), which commands and Tools are affected, and should JSON output carry the text unescaped? Seen on 2026-12-04 after T-0079; non-blocking.

## History

- 2026-12-04T09:55:37.820161100Z r1 agent:meta ticket create content — created
