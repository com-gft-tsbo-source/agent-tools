package com.gft.tsbo.agenttools.migrate.domain;

import java.util.List;

/**
 * The report of {@code at-migrate preflight-pins} (Reference-native Preflight Pins items 13 and 16, Migrating Tasks
 * with a leftover stage items 1 to 3): per Task its legacy block verbatim, so the report is the backup, its verdicts
 * before and after, the mapping, the conservative cases, the normalisation and why it was refused; the Tasks with a
 * pending Quality check and the files with U+FFFD.
 *
 * @param apply                whether the run writes
 * @param tasks                the Tasks with the legacy field, by Handle
 * @param pendingQualityChecks the Tasks with a pending Quality check, exempt from the check
 * @param replacementFiles     the Task files holding U+FFFD
 */
public record Report(boolean apply, List<Item> tasks, List<String> pendingQualityChecks,
                     List<String> replacementFiles) {

    /** What happened to a Task. */
    public enum Outcome {
        PLANNED("would be migrated"), MIGRATED("migrated"), REFUSED("refused");

        private final String text;

        Outcome(String text) {
            this.text = text;
        }

        public String text() {
            return text;
        }
    }

    /**
     * One Task with the legacy field.
     *
     * @param legacy the block {@code preflight-pin} as it is in the file
     */
    public record Item(String handle, String path, String status, String legacy, Verdict before, Verdict after,
                       List<String> mapped, List<String> conservative, List<String> normalisations,
                       List<String> refused, Outcome outcome) {

        public Item {
            mapped = List.copyOf(mapped);
            conservative = List.copyOf(conservative);
            normalisations = List.copyOf(normalisations);
            refused = List.copyOf(refused);
        }

        public Item withOutcome(Outcome outcome, List<String> refused) {
            return new Item(handle, path, status, legacy, before, after, mapped, conservative, normalisations,
                    refused, outcome);
        }
    }

    public Report {
        tasks = List.copyOf(tasks);
        pendingQualityChecks = List.copyOf(pendingQualityChecks);
        replacementFiles = List.copyOf(replacementFiles);
    }

    public long count(Outcome outcome) {
        return tasks.stream().filter(t -> t.outcome() == outcome).count();
    }

    public long conservative() {
        return tasks.stream().filter(t -> !t.conservative().isEmpty()).count();
    }

    /** The report as Markdown. */
    public String markdown() {
        var sb = new StringBuilder("# Migrating the Preflight Pins\n\n");
        sb.append("- Run: ").append(apply ? "--apply" : "dry run").append('\n');
        sb.append("- Tasks with preflight-pin: ").append(tasks.size()).append('\n');
        sb.append("- ").append(apply ? "Migrated" : "To be migrated").append(": ")
                .append(count(apply ? Outcome.MIGRATED : Outcome.PLANNED)).append('\n');
        sb.append("- Refused: ").append(count(Outcome.REFUSED)).append('\n');
        sb.append("- Conservative cases (no Preflight Validation Record, a Preflight again): ").append(conservative())
                .append('\n');
        sb.append("\n## Tasks with a pending Quality check\n\nExempt from the check.\n\n");
        list(sb, pendingQualityChecks);
        sb.append("\n## Files with U+FFFD\n\nLeft as they are.\n\n");
        list(sb, replacementFiles);
        for (var t : tasks) {
            sb.append("\n## ").append(t.handle()).append(": ").append(t.outcome().text()).append("\n\n");
            sb.append("- File: ").append(t.path()).append('\n');
            sb.append("- Status: ").append(t.status()).append('\n');
            sb.append("- Before (legacy): ").append(t.before().text()).append('\n');
            sb.append("- After (new): ").append(t.after().text()).append('\n');
            lines(sb, "Mapped", t.mapped());
            lines(sb, "Conservative", t.conservative());
            lines(sb, "Normalised", t.normalisations());
            lines(sb, "Refused", t.refused());
            sb.append("\nThe legacy block:\n\n```yaml\n").append(t.legacy());
            if (!t.legacy().endsWith("\n")) {
                sb.append('\n');
            }
            sb.append("```\n");
        }
        return sb.toString();
    }

    private static void list(StringBuilder sb, List<String> items) {
        if (items.isEmpty()) {
            sb.append("None.\n");
        }
        items.forEach(i -> sb.append("- ").append(i).append('\n'));
    }

    private static void lines(StringBuilder sb, String label, List<String> items) {
        if (items.isEmpty()) {
            return;
        }
        sb.append("- ").append(label).append(":\n");
        items.forEach(i -> sb.append("  - ").append(i).append('\n'));
    }
}
