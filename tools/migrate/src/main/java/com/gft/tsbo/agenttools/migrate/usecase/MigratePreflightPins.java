package com.gft.tsbo.agenttools.migrate.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.migrate.domain.FileText;
import com.gft.tsbo.agenttools.migrate.domain.Guard;
import com.gft.tsbo.agenttools.migrate.domain.Report;
import com.gft.tsbo.agenttools.migrate.domain.Report.Item;
import com.gft.tsbo.agenttools.migrate.domain.Report.Outcome;
import com.gft.tsbo.agenttools.migrate.domain.Verdict;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.usecase.PinMigration;
import com.gft.tsbo.agenttools.task.usecase.PinMigration.StoredTask;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * {@code at-migrate preflight-pins} (Reference-native Preflight Pins items 13 to 16, Migrating Tasks with a leftover
 * stage): every Task that still has the legacy {@code preflight-pin}, in any status, gets its Pins in the refs and a
 * Preflight Validation Record through {@code at-task}'s write. A dry run by default; {@code --apply} writes the
 * report first, as the backup, then each Task the guard and the verdicts let through, re-checks it and reindexes. A
 * Task without the field is left alone, so a second run completes an interrupted one.
 */
public final class MigratePreflightPins {

    private final PinMigration tasks;
    private final TextFiles files;
    private final LegacyStaleCheck legacy;
    private final PinMapping mapping;

    public MigratePreflightPins(PinMigration tasks, TextFiles files) {
        this.tasks = tasks;
        this.files = files;
        this.legacy = new LegacyStaleCheck(tasks);
        this.mapping = new PinMapping(tasks);
    }

    /**
     * @param report the run's report
     * @param failed whether a Task was refused (or failed its re-check), which is exit 5
     */
    public record Run(Report report, boolean failed) {
    }

    /** The plan of one Task: its report item and what its write carries. */
    private record Planned(Item item, String id, long revision, List<Object> refs, Map<String, Object> validation,
                           String message) {
    }

    /**
     * @param apply  write the Tasks
     * @param report the report file, or {@code null}; {@code --apply} needs a new one
     */
    public Run run(boolean apply, Path report) {
        if (apply && report == null) {
            throw ToolException.usage("--apply needs --report <file>: the report is the backup of the legacy field.");
        }
        if (apply && files.read(report).isPresent()) {
            throw new ToolException(Problem.rejected("The report " + report + " exists; --apply writes a new one, so "
                    + "the backup of an earlier run stays. Name another file."));
        }
        var all = tasks.tasks();
        var pending = new ArrayList<String>();
        var replacement = new ArrayList<String>();
        var plans = new ArrayList<Planned>();
        for (var t : all) {
            if (pendingQualityCheck(t.frontmatter())) {
                pending.add(t.handle());
            }
            if (FileText.hasReplacementCharacter(t.text())) {
                replacement.add(t.path());
            }
            if (t.frontmatter().containsKey(Preflight.PIN)) {
                plans.add(plan(t));
            }
        }
        var planned = new Report(apply, plans.stream().map(Planned::item).toList(), pending, replacement);
        if (report != null) {
            files.write(report, planned.markdown());
        }
        if (!apply) {
            return new Run(planned, planned.count(Outcome.REFUSED) > 0);
        }
        boolean failed = false;
        var items = new ArrayList<Item>();
        for (var p : plans) {
            if (p.item().outcome() != Outcome.PLANNED) {
                items.add(p.item());
                failed = true;
                continue;
            }
            try {
                tasks.write(p.id(), p.revision(), p.refs(), p.validation(), p.message());
            } catch (ToolException e) {
                items.add(p.item().withOutcome(Outcome.REFUSED, List.of(e.problem().detail())));
                failed = true;
                continue;
            }
            var stored = tasks.task(p.id());
            var after = verdict(stored, () -> tasks.stale(p.id()));
            // Stale or valid, as the verdicts are compared: a change of the Task itself names its revision, which
            // the write raised.
            var predicted = p.item().after();
            if (after.isChecked() != predicted.isChecked() || after.isStale() != predicted.isStale()) {
                items.add(p.item().withOutcome(Outcome.MIGRATED,
                        List.of("the re-check found " + after.text() + " after writing")));
                failed = true;
            } else {
                items.add(p.item().withOutcome(Outcome.MIGRATED, List.of()));
            }
        }
        tasks.reindex();
        var done = new Report(true, items, pending, replacement);
        files.write(report, done.markdown());
        return new Run(done, failed);
    }

    private Planned plan(StoredTask t) {
        var legacyBlock = FileText.of(t.text()).block(Preflight.PIN).map(FileText.Block::text).orElse("");
        var before = verdict(t, () -> legacy.stale(t));
        var mapped = mapping.map(t);
        String message = "moved the Preflight Pin into the refs" + (mapped.conservative().isEmpty() ? ""
                : "; no Preflight Validation Record, conservative: " + String.join("; ", mapped.conservative()));
        var preview = tasks.preview(t.id(), mapped.refs(), mapped.validation(), message);
        var after = verdict(new StoredTask(t.id(), t.handle(), t.revision(), t.path(), preview.frontmatter(),
                preview.body(), preview.text()), preview::stale);
        var checked = Guard.check(FileText.of(t.text()), FileText.of(preview.text()), t.frontmatter(),
                preview.frontmatter());
        var refused = new ArrayList<>(checked.differences());
        if (mapped.conservative().isEmpty() && before.differsFrom(after)) {
            refused.add("the verdicts differ outside a conservative case: before " + before.text() + ", after "
                    + after.text());
        }
        var item = new Item(t.handle(), t.path(), String.valueOf(t.frontmatter().get("status")), legacyBlock,
                before, after, mapped.mapped(), mapped.conservative(), checked.normalisations(), refused,
                refused.isEmpty() ? Outcome.PLANNED : Outcome.REFUSED);
        return new Planned(item, t.id(), t.revision(), mapped.refs(), mapped.validation(), message);
    }

    /** The verdict of a Task the check covers (open, with a Preflight, no pending Quality check), else why not. */
    private static Verdict verdict(StoredTask t, Supplier<List<String>> stale) {
        var fm = t.frontmatter();
        var status = TaskState.of(String.valueOf(fm.get("status")));
        if (pendingQualityCheck(fm)) {
            return Verdict.notChecked("pending Quality check");
        }
        if (status != TaskState.OPEN) {
            return Verdict.notChecked(status.text());
        }
        if (!Preflight.has(fm)) {
            return Verdict.notChecked("no Preflight");
        }
        return Verdict.checked(stale.get());
    }

    private static boolean pendingQualityCheck(Map<String, Object> fm) {
        var status = TaskStatus.of(fm);
        return status.isQualityCheck() && status.status() != TaskState.IN_PROGRESS;
    }
}
