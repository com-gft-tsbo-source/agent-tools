# Migrating the Preflight Pins

- Run: --apply
- Tasks with preflight-pin: 40
- Migrated: 40
- Refused: 0
- Conservative cases (no Preflight Validation Record, a Preflight again): 0

## Tasks with a pending Quality check

Exempt from the check.

None.

## Files with U+FFFD

Left as they are.

- tasks/T-0099-detail-p5.md
- tasks/T-0101-run-the-quality-check-stage.md
- tasks/T-0102-add-the-human-command-at-task-quality-ch.md

## T-0073: migrated

- File: tasks/T-0073-let-a-task-wait-on-a-ticket-that-concern.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0122 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - TICKET-0117 r3 → input [glob]
  - TICKET-0127 r3 → input [glob]
  - TICKET-0128 r3 → input [glob], detailed-by
  - TICKET-0129 r3 → input [glob], detailed-by
  - ADR-0010 r4 → input [id]
  - ADR-0011 r4 → input [id]
- Normalised:
  - stage execute removed

The legacy block:

```yaml
preflight-pin:
  revision: 8
  refs:
    ADR-0010: 4
    ADR-0011: 4
    TICKET-0122: 3
    TICKET-0120: 3
    TICKET-0116: 3
    TICKET-0117: 3
    TICKET-0127: 3
    TICKET-0128: 3
    TICKET-0129: 3
  matches:
    - TICKET-0122
    - TICKET-0120
    - TICKET-0116
    - TICKET-0117
    - TICKET-0127
    - TICKET-0128
    - TICKET-0129
```

## T-0074: migrated

- File: tasks/T-0074-let-the-grilling-skill-propose-a-level-p.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0122 r3 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - TICKET-0062 r1 → input [glob]
- Normalised:
  - stage execute removed

The legacy block:

```yaml
preflight-pin:
  revision: 5
  refs:
    TICKET-0122: 3
    TICKET-0116: 3
    TICKET-0062: 1
  matches:
    - TICKET-0122
    - TICKET-0116
    - TICKET-0062
```

## T-0075: migrated

- File: tasks/T-0075-record-detailing-in-a-detail-ticket.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0122 r3 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0130 r3 → input [glob]
- Normalised:
  - stage execute removed

The legacy block:

```yaml
preflight-pin:
  revision: 5
  refs:
    TICKET-0122: 3
    TICKET-0116: 3
    TICKET-0120: 3
    TICKET-0130: 3
  matches:
    - TICKET-0122
    - TICKET-0116
    - TICKET-0120
    - TICKET-0130
```

## T-0076: migrated

- File: tasks/T-0076-migrate-the-detailing-tickets-to-the-kin.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0122 r3 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - TICKET-0126 r3 → input [glob]
  - TICKET-0127 r3 → input [glob]
  - TICKET-0135 r3 → input [glob], detailed-by
- Normalised:
  - stage execute removed

The legacy block:

```yaml
preflight-pin:
  revision: 18
  refs:
    TICKET-0122: 3
    TICKET-0116: 3
    TICKET-0126: 3
    TICKET-0127: 3
    TICKET-0135: 3
  matches:
    - TICKET-0122
    - TICKET-0116
    - TICKET-0126
    - TICKET-0127
    - TICKET-0135
```

## T-0077: migrated

- File: tasks/T-0077-p3-review.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0122 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0124 r3 → input [glob]
  - TICKET-0125 r4 → input [glob]
  - TICKET-0126 r3 → input [glob]
  - TICKET-0127 r3 → input [glob]
  - TICKET-0128 r4 → input [glob]
  - TICKET-0129 r4 → input [glob]
  - TICKET-0131 r4 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0135 r3 → input [glob]
  - TICKET-0136 r3 → input [glob]
  - MAP-0001 r4 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 5
  refs:
    TICKET-0070: 1
    TICKET-0122: 3
    TICKET-0120: 3
    TICKET-0121: 3
    TICKET-0124: 3
    TICKET-0125: 4
    TICKET-0126: 3
    TICKET-0127: 3
    TICKET-0128: 4
    TICKET-0129: 4
    TICKET-0131: 4
    TICKET-0132: 3
    TICKET-0135: 3
    TICKET-0136: 3
    MAP-0001: 4
  matches:
    - TICKET-0070
    - TICKET-0122
    - TICKET-0120
    - TICKET-0121
    - TICKET-0124
    - TICKET-0125
    - TICKET-0126
    - TICKET-0127
    - TICKET-0128
    - TICKET-0129
    - TICKET-0131
    - TICKET-0132
    - TICKET-0135
    - TICKET-0136
    - MAP-0001
```

## T-0078: migrated

- File: tasks/T-0078-close-p3.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0118 r3 → input [glob]
  - REVIEW-0079 r3 → input [id]

The legacy block:

```yaml
preflight-pin:
  revision: 5
  refs:
    REVIEW-0079: 3
    TICKET-0070: 1
    TICKET-0118: 3
  matches:
    - TICKET-0070
    - TICKET-0118
```

## T-0079: migrated

- File: tasks/T-0079-detail-p3b.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0061 r4 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - PLAN-0001 r4 → input [id]

The legacy block:

```yaml
preflight-pin:
  revision: 6
  refs:
    PLAN-0001: 4
    TICKET-0061: 4
    TICKET-0120: 3
    TICKET-0116: 3
  matches:
    - TICKET-0061
    - TICKET-0120
    - TICKET-0116
```

## T-0082: migrated

- File: tasks/T-0082-keep-status-and-stage-consistent-through.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0132 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0127 r3 → input [glob]
  - TICKET-0128 r4 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 5
  refs:
    TICKET-0132: 3
    TICKET-0033: 1
    TICKET-0120: 3
    TICKET-0121: 3
    TICKET-0127: 3
    TICKET-0128: 4
  matches:
    - TICKET-0132
    - TICKET-0033
    - TICKET-0120
    - TICKET-0121
    - TICKET-0127
    - TICKET-0128
```

## T-0083: migrated

- File: tasks/T-0083-let-ticket-update-migrate-a-resolved-det.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0116 r3 → input [glob]
  - TICKET-0126 r3 → input [glob]
  - TICKET-0135 r3 → input [glob], detailed-by
- Normalised:
  - stage execute removed

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0116: 3
    TICKET-0126: 3
    TICKET-0135: 3
  matches:
    - TICKET-0116
    - TICKET-0126
    - TICKET-0135
```

## T-0084: migrated

- File: tasks/T-0084-check-the-detail-rules-on-import-batch-a.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - REVIEW-0079 r3 → input [glob]
  - TICKET-0126 r3 → input [glob]
  - TICKET-0132 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    REVIEW-0079: 3
    TICKET-0126: 3
    TICKET-0132: 3
  matches:
    - REVIEW-0079
    - TICKET-0126
    - TICKET-0132
```

## T-0085: migrated

- File: tasks/T-0085-fix-the-approve-hint-and-the-help-on-dra.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - REVIEW-0079 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0131 r4 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 3
  refs:
    REVIEW-0079: 3
    TICKET-0120: 3
    TICKET-0121: 3
    TICKET-0080: 1
    TICKET-0131: 4
  matches:
    - REVIEW-0079
    - TICKET-0120
    - TICKET-0121
    - TICKET-0080
    - TICKET-0131
```

## T-0086: migrated

- File: tasks/T-0086-bring-readme-context-md-and-the-tracker.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - REVIEW-0079 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0116 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0122 r3 → input [glob]
  - TICKET-0123 r3 → input [glob]
  - TICKET-0124 r3 → input [glob]
  - TICKET-0125 r4 → input [glob]
  - TICKET-0126 r3 → input [glob]
  - TICKET-0127 r3 → input [glob]
  - TICKET-0128 r4 → input [glob]
  - TICKET-0129 r4 → input [glob]
  - TICKET-0130 r3 → input [glob]
  - TICKET-0131 r4 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0135 r3 → input [glob]
  - ADR-0010 r4 → input [id]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    ADR-0010: 4
    REVIEW-0079: 3
    TICKET-0080: 1
    TICKET-0116: 3
    TICKET-0120: 3
    TICKET-0121: 3
    TICKET-0122: 3
    TICKET-0123: 3
    TICKET-0124: 3
    TICKET-0125: 4
    TICKET-0126: 3
    TICKET-0127: 3
    TICKET-0128: 4
    TICKET-0129: 4
    TICKET-0130: 3
    TICKET-0131: 4
    TICKET-0132: 3
    TICKET-0135: 3
  matches:
    - REVIEW-0079
    - TICKET-0080
    - TICKET-0116
    - TICKET-0120
    - TICKET-0121
    - TICKET-0122
    - TICKET-0123
    - TICKET-0124
    - TICKET-0125
    - TICKET-0126
    - TICKET-0127
    - TICKET-0128
    - TICKET-0129
    - TICKET-0130
    - TICKET-0131
    - TICKET-0132
    - TICKET-0135
```

## T-0087: migrated

- File: tasks/T-0087-supersede-the-transformation-plan-for-th.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0138 r3 → input [glob]
  - TICKET-0069 r1 → input [glob]
  - PLAN-0001 r4 → input [id]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    PLAN-0001: 4
    TICKET-0139: 3
    TICKET-0138: 3
    TICKET-0069: 1
  matches:
    - TICKET-0139
    - TICKET-0138
    - TICKET-0069
```

## T-0088: migrated

- File: tasks/T-0088-skip-hand-edited-tickets-when-releasing.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0138 r3 → input [glob]
  - TICKET-0119 r3 → input [glob]
  - TICKET-0110 r2 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0138: 3
    TICKET-0119: 3
    TICKET-0110: 2
  matches:
    - TICKET-0139
    - TICKET-0138
    - TICKET-0119
    - TICKET-0110
```

## T-0089: migrated

- File: tasks/T-0089-give-at-task-lint-counts-and-name-glob-w.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
  matches:
    - TICKET-0139
```

## T-0090: migrated

- File: tasks/T-0090-add-and-remove-one-input-with-refine-and.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0133 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0133: 3
  matches:
    - TICKET-0139
    - TICKET-0133
```

## T-0091: migrated

- File: tasks/T-0091-extend-the-preflight-pin-by-detail-ticke.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0134 r3 → input [glob]
  - TICKET-0137 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0129 r4 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0134: 3
    TICKET-0137: 3
    TICKET-0120: 3
    TICKET-0129: 4
  matches:
    - TICKET-0139
    - TICKET-0134
    - TICKET-0137
    - TICKET-0120
    - TICKET-0129
```

## T-0092: migrated

- File: tasks/T-0092-add-a-reopen-to-flag-to-review-submit-an.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0080 r1 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0080: 1
  matches:
    - TICKET-0139
    - TICKET-0080
```

## T-0093: migrated

- File: tasks/T-0093-cite-no-tickets-in-help-texts-and-only-d.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0138 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 3
  refs:
    TICKET-0139: 3
    TICKET-0138: 3
  matches:
    - TICKET-0139
    - TICKET-0138
```

## T-0094: migrated

- File: tasks/T-0094-warn-on-dependencies-into-the-backlog.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0094 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0094: 3
  matches:
    - TICKET-0139
    - TICKET-0094
```

## T-0095: migrated

- File: tasks/T-0095-record-a-research-note-s-sources-after-c.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0102 r3 → input [glob]
  - TICKET-0101 r1 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0102: 3
    TICKET-0101: 1
  matches:
    - TICKET-0139
    - TICKET-0102
    - TICKET-0101
```

## T-0096: migrated

- File: tasks/T-0096-render-a-prompt-for-a-ticket.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0061 r4 → input [glob]
  - TICKET-0120 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0139: 3
    TICKET-0061: 4
    TICKET-0120: 3
  matches:
    - TICKET-0139
    - TICKET-0061
    - TICKET-0120
```

## T-0097: migrated

- File: tasks/T-0097-p4-review.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0073 r1 → input [glob]
  - TICKET-0139 r3 → input [glob], detailed-by
  - TICKET-0138 r3 → input [glob]
  - TICKET-0061 r4 → input [glob]
  - TICKET-0094 r3 → input [glob]
  - TICKET-0102 r3 → input [glob]
  - TICKET-0119 r3 → input [glob]
  - TICKET-0133 r3 → input [glob]
  - TICKET-0134 r3 → input [glob]
  - TICKET-0137 r3 → input [glob]
  - MAP-0001 r5 → input [glob]
  - PLAN-0002 r3 → input [id]

The legacy block:

```yaml
preflight-pin:
  revision: 8
  refs:
    PLAN-0002: 3
    TICKET-0070: 1
    TICKET-0073: 1
    TICKET-0139: 3
    TICKET-0138: 3
    TICKET-0061: 4
    TICKET-0094: 3
    TICKET-0102: 3
    TICKET-0119: 3
    TICKET-0133: 3
    TICKET-0134: 3
    TICKET-0137: 3
    MAP-0001: 5
  matches:
    - TICKET-0070
    - TICKET-0073
    - TICKET-0139
    - TICKET-0138
    - TICKET-0061
    - TICKET-0094
    - TICKET-0102
    - TICKET-0119
    - TICKET-0133
    - TICKET-0134
    - TICKET-0137
    - MAP-0001
```

## T-0098: migrated

- File: tasks/T-0098-close-p4.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0139 r3 → detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0070: 1
    TICKET-0139: 3
  matches:
    - TICKET-0070
```

## T-0099: migrated

- File: tasks/T-0099-detail-p5.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0116 r3 → input [glob]
  - TICKET-0138 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0057 r1 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0139 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0116: 3
    TICKET-0138: 3
    TICKET-0033: 1
    TICKET-0080: 1
    TICKET-0132: 3
    TICKET-0057: 1
    TICKET-0121: 3
    TICKET-0120: 3
    TICKET-0139: 3
  matches:
    - TICKET-0116
    - TICKET-0138
    - TICKET-0033
    - TICKET-0080
    - TICKET-0132
    - TICKET-0057
    - TICKET-0121
    - TICKET-0120
    - TICKET-0139
```

## T-0100: migrated

- File: tasks/T-0100-add-the-quality-check-block-and-always.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0144 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0033: 1
    TICKET-0132: 3
    TICKET-0121: 3
    TICKET-0144: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0033
    - TICKET-0132
    - TICKET-0121
    - TICKET-0144
```

## T-0101: migrated

- File: tasks/T-0101-run-the-quality-check-stage.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0019 r1 → input [glob]
  - TICKET-0145 r3 → input [glob], detailed-by
  - TICKET-0144 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0033: 1
    TICKET-0132: 3
    TICKET-0121: 3
    TICKET-0019: 1
    TICKET-0145: 3
    TICKET-0144: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0033
    - TICKET-0132
    - TICKET-0121
    - TICKET-0019
    - TICKET-0145
    - TICKET-0144
```

## T-0102: migrated

- File: tasks/T-0102-add-the-human-command-at-task-quality-ch.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0019 r1 → input [glob]
  - TICKET-0144 r3 → input [glob], detailed-by
  - TICKET-0145 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0033: 1
    TICKET-0132: 3
    TICKET-0121: 3
    TICKET-0019: 1
    TICKET-0144: 3
    TICKET-0145: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0033
    - TICKET-0132
    - TICKET-0121
    - TICKET-0019
    - TICKET-0144
    - TICKET-0145
```

## T-0103: migrated

- File: tasks/T-0103-add-consult-levels.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0057 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0080: 1
    TICKET-0057: 1
    TICKET-0132: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0080
    - TICKET-0057
    - TICKET-0132
```

## T-0104: migrated

- File: tasks/T-0104-add-consult-and-dialogue.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0057 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0080: 1
    TICKET-0057: 1
    TICKET-0132: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0080
    - TICKET-0057
    - TICKET-0132
```

## T-0105: migrated

- File: tasks/T-0105-add-resume-and-list-the-waiting-human.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0057 r1 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0080: 1
    TICKET-0057: 1
    TICKET-0132: 3
    TICKET-0120: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0080
    - TICKET-0057
    - TICKET-0132
    - TICKET-0120
```

## T-0106: migrated

- File: tasks/T-0106-make-the-blocker-answer-optional.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0080 r1 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0080: 1
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0080
```

## T-0107: migrated

- File: tasks/T-0107-guard-plain-angle-brackets-in-json-outpu.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0140 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 3
  refs:
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0140: 3
  matches:
    - TICKET-0143
    - TICKET-0142
    - TICKET-0140
```

## T-0108: migrated

- File: tasks/T-0108-p5-review.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0073 r1 → input [glob]
  - TICKET-0143 r3 → input [glob], detailed-by
  - TICKET-0142 r3 → input [glob]
  - TICKET-0019 r1 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0057 r1 → input [glob]
  - TICKET-0080 r1 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0132 r3 → input [glob]
  - TICKET-0140 r3 → input [glob]
  - MAP-0001 r5 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 8
  refs:
    TICKET-0070: 1
    TICKET-0073: 1
    TICKET-0143: 3
    TICKET-0142: 3
    TICKET-0019: 1
    TICKET-0033: 1
    TICKET-0057: 1
    TICKET-0080: 1
    TICKET-0120: 3
    TICKET-0121: 3
    TICKET-0132: 3
    TICKET-0140: 3
    MAP-0001: 5
  matches:
    - TICKET-0070
    - TICKET-0073
    - TICKET-0143
    - TICKET-0142
    - TICKET-0019
    - TICKET-0033
    - TICKET-0057
    - TICKET-0080
    - TICKET-0120
    - TICKET-0121
    - TICKET-0132
    - TICKET-0140
    - MAP-0001
```

## T-0109: migrated

- File: tasks/T-0109-close-p5.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0070 r1 → input [glob]
  - TICKET-0073 r1 → input [glob]
  - TICKET-0143 r3 → input [glob], detailed-by

The legacy block:

```yaml
preflight-pin:
  revision: 11
  refs:
    TICKET-0070: 1
    TICKET-0073: 1
    TICKET-0143: 3
  matches:
    - TICKET-0070
    - TICKET-0073
    - TICKET-0143
```

## T-0111: migrated

- File: tasks/T-0111-refuse-removing-the-block-of-a-pending-q.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0143 r3 → input [glob]
  - TICKET-0144 r3 → input [glob]
  - TICKET-0145 r3 → input [glob]
  - TICKET-0142 r3 → input [glob]
  - TICKET-0033 r1 → input [glob]
  - TICKET-0121 r3 → input [glob]
  - TICKET-0132 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0143: 3
    TICKET-0144: 3
    TICKET-0145: 3
    TICKET-0142: 3
    TICKET-0033: 1
    TICKET-0121: 3
    TICKET-0132: 3
  matches:
    - TICKET-0143
    - TICKET-0144
    - TICKET-0145
    - TICKET-0142
    - TICKET-0033
    - TICKET-0121
    - TICKET-0132
```

## T-0112: migrated

- File: tasks/T-0112-detail-p5b.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0116 r3 → input [glob]
  - TICKET-0149 r3 → input [glob]
  - TICKET-0143 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0129 r4 → input [glob]
  - TICKET-0134 r3 → input [glob]
  - TICKET-0137 r3 → input [glob]
  - TICKET-0083 r1 → input [glob]
  - TICKET-0085 r1 → input [glob]
  - TICKET-0070 r1 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0116: 3
    TICKET-0149: 3
    TICKET-0143: 3
    TICKET-0120: 3
    TICKET-0129: 4
    TICKET-0134: 3
    TICKET-0137: 3
    TICKET-0083: 1
    TICKET-0085: 1
    TICKET-0070: 1
  matches:
    - TICKET-0116
    - TICKET-0149
    - TICKET-0143
    - TICKET-0120
    - TICKET-0129
    - TICKET-0134
    - TICKET-0137
    - TICKET-0083
    - TICKET-0085
    - TICKET-0070
```

## T-0113: migrated

- File: tasks/T-0113-p5b-baseline.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0151 r3 → input [glob], detailed-by
  - TICKET-0149 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 3
  refs:
    TICKET-0151: 3
    TICKET-0149: 3
  matches:
    - TICKET-0151
    - TICKET-0149
```

## T-0114: migrated

- File: tasks/T-0114-pins-in-refs-schema-and-common.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0151 r3 → input [glob], detailed-by
  - TICKET-0149 r3 → input [glob]
  - TICKET-0150 r3 → input [glob]
  - TICKET-0083 r1 → input [glob]
  - TICKET-0085 r1 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0151: 3
    TICKET-0149: 3
    TICKET-0150: 3
    TICKET-0083: 1
    TICKET-0085: 1
  matches:
    - TICKET-0151
    - TICKET-0149
    - TICKET-0150
    - TICKET-0083
    - TICKET-0085
```

## T-0115: migrated

- File: tasks/T-0115-keep-the-preflight-pin-in-refs.md
- Status: done
- Before (legacy): not checked (done)
- After (new): not checked (done)
- Mapped:
  - TICKET-0151 r3 → input [glob], detailed-by
  - TICKET-0149 r3 → input [glob]
  - TICKET-0150 r3 → input [glob]
  - TICKET-0120 r3 → input [glob]
  - TICKET-0129 r4 → input [glob]
  - TICKET-0134 r3 → input [glob]
  - TICKET-0137 r3 → input [glob]
  - TICKET-0153 r3 → input [glob]

The legacy block:

```yaml
preflight-pin:
  revision: 4
  refs:
    TICKET-0151: 3
    TICKET-0149: 3
    TICKET-0150: 3
    TICKET-0120: 3
    TICKET-0129: 4
    TICKET-0134: 3
    TICKET-0137: 3
    TICKET-0153: 3
  matches:
    - TICKET-0151
    - TICKET-0149
    - TICKET-0150
    - TICKET-0120
    - TICKET-0129
    - TICKET-0134
    - TICKET-0137
    - TICKET-0153
```
