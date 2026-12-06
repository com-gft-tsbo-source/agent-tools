package com.gft.tsbo.agenttools.task.domain;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * A Task's {@code status} and Stage as one value, the only writer of the two frontmatter fields (Task status and
 * Stage as one value items 1 and 2). The Stage is implied by the status and stored only where the status leaves it
 * open: {@code draft} is the Preflight when the Task has one, otherwise no Stage; {@code open} is Execute, or the
 * Quality check with {@code stage: quality-check} stored (Stages and Dialogues in the one value item 1);
 * {@code awaiting-approval}, {@code in-review}, {@code done} and {@code cancelled} have none; {@code in-progress}
 * stores it, Execute without one.
 *
 * @param stage {@link Preflight#STAGE}, {@link Preflight#EXECUTE}, {@link QualityCheck#STAGE}, or {@code null} where
 *              the status has none
 */
public record TaskStatus(TaskState status, String stage) {

    public static final String FIELD = "stage";

    public TaskStatus {
        Objects.requireNonNull(status);
    }

    /**
     * The value a Task's frontmatter holds under the rule: the status as given, the Stage derived from it, a stored
     * {@code stage} counting only on {@code in-progress} and, as the Quality check, on {@code open} (item 3).
     */
    public static TaskStatus of(Map<String, Object> fm) {
        var status = TaskState.of(String.valueOf(fm.get("status")));
        Object stored = fm.get(FIELD);
        return switch (status) {
            case DRAFT -> toDraft(Preflight.has(fm));
            case OPEN -> QualityCheck.STAGE.equals(stored) ? qualityCheck() : reopen();
            case IN_PROGRESS -> new TaskStatus(status, Preflight.STAGE.equals(stored) ? Preflight.STAGE
                    : QualityCheck.STAGE.equals(stored) ? QualityCheck.STAGE : Preflight.EXECUTE);
            default -> new TaskStatus(status, null);
        };
    }

    /** A new Task: a draft when asked for or when it has a Preflight, otherwise open. */
    public static TaskStatus created(boolean draft, boolean preflight) {
        return draft || preflight ? toDraft(preflight) : reopen();
    }

    /** Into {@code draft}, which is the Preflight's entry status when the Task has one. */
    public static TaskStatus toDraft(boolean preflight) {
        return new TaskStatus(TaskState.DRAFT, preflight ? Preflight.STAGE : null);
    }

    /** Back to {@code open}, the entry status of Execute. */
    public static TaskStatus reopen() {
        return new TaskStatus(TaskState.OPEN, Preflight.EXECUTE);
    }

    /** A pending Quality check: {@code open} with {@code stage: quality-check}, its entry status. */
    public static TaskStatus qualityCheck() {
        return new TaskStatus(TaskState.OPEN, QualityCheck.STAGE);
    }

    /** Whether this is the Quality check, pending or running. */
    public boolean isQualityCheck() {
        return QualityCheck.STAGE.equals(stage);
    }

    /** An Update Task is done once {@code next} has updated its Set, without a Run. */
    public static TaskStatus done() {
        return new TaskStatus(TaskState.DONE, null);
    }

    public static TaskStatus cancel() {
        return new TaskStatus(TaskState.CANCELLED, null);
    }

    /**
     * A start claims the Task for the Stage its status is the entry of: the Preflight from a draft, the Quality check
     * from a pending one, else Execute.
     */
    public TaskStatus start() {
        if (status == TaskState.DRAFT && Preflight.STAGE.equals(stage) || status == TaskState.OPEN) {
            return new TaskStatus(TaskState.IN_PROGRESS, stage);
        }
        throw illegal("start");
    }

    /** A Run that ends without finishing returns to the entry status of its Stage. */
    public TaskStatus back() {
        if (status != TaskState.IN_PROGRESS) {
            throw illegal("back");
        }
        return Preflight.STAGE.equals(stage) ? toDraft(true) : isQualityCheck() ? qualityCheck() : reopen();
    }

    /** The human's {@code approve} releases a draft or confirms a Task awaiting approval. */
    public TaskStatus approve() {
        if (status != TaskState.DRAFT && status != TaskState.AWAITING_APPROVAL) {
            throw illegal("approve");
        }
        return reopen();
    }

    /** The end of a Preflight Run: awaiting the human's approval, or open for Execute. */
    public TaskStatus endPreflight(boolean approval) {
        if (status != TaskState.IN_PROGRESS || !Preflight.STAGE.equals(stage)) {
            throw illegal("end the Preflight");
        }
        return approval ? new TaskStatus(TaskState.AWAITING_APPROVAL, null) : reopen();
    }

    /** The end of an Execute Run: to a due Quality check, in review, or done. */
    public TaskStatus finish(boolean qualityCheck, boolean review) {
        if (status != TaskState.IN_PROGRESS || !Preflight.EXECUTE.equals(stage)) {
            throw illegal("finish");
        }
        return qualityCheck ? qualityCheck() : new TaskStatus(review ? TaskState.IN_REVIEW : TaskState.DONE, null);
    }

    /**
     * The end of a Quality-check Run with notes only: in review, or done. Errors go back to Execute or, under a
     * Preflight with {@code always: true}, to {@code draft}, as rework does.
     */
    public TaskStatus passQualityCheck(boolean review) {
        if (status != TaskState.IN_PROGRESS || !isQualityCheck()) {
            throw illegal("end the Quality check");
        }
        return new TaskStatus(review ? TaskState.IN_REVIEW : TaskState.DONE, null);
    }

    /** A review requested for a done Task, or an open one whose last Run failed its output checks. */
    public TaskStatus review() {
        if (status != TaskState.DONE && status != TaskState.OPEN) {
            throw illegal("go to review");
        }
        return new TaskStatus(TaskState.IN_REVIEW, null);
    }

    /** A review approves the Task. */
    public TaskStatus accept() {
        if (status != TaskState.IN_REVIEW) {
            throw illegal("accept");
        }
        return new TaskStatus(TaskState.DONE, null);
    }

    /**
     * Writes the value: {@code status}, and {@code stage} only on {@code in-progress} and for a pending Quality
     * check, removed otherwise.
     */
    public void write(Map<String, Object> fm) {
        fm.put("status", status.text());
        if (stored()) {
            fm.put(FIELD, stage);
        } else {
            fm.remove(FIELD);
        }
    }

    /** Writes the value {@code move} gives from the one {@code fm} holds. */
    public static void move(Map<String, Object> fm, UnaryOperator<TaskStatus> move) {
        move.apply(of(fm)).write(fm);
    }

    /** Moves the Task {@code fm} holds into {@code draft}. */
    public static void writeDraft(Map<String, Object> fm) {
        toDraft(Preflight.has(fm)).write(fm);
    }

    /**
     * The final pass of every write of a Task: what the edit left in {@code fm} is brought under the rule, the
     * frontmatter {@code before} the edit telling what the common Lease wrote, which knows no Stage. A claim
     * ({@code in-progress} from another status) starts the Stage its old status is the entry of; a release
     * ({@code open} from {@code in-progress} with the Preflight still stored, which no move leaves on {@code open})
     * goes back to the entry status of the Stage; anything else is read as it is and written back, which repairs a file
     * off the rule (item 3).
     */
    public static void settle(Map<String, Object> before, Map<String, Object> fm) {
        var was = of(before);
        var status = TaskState.of(String.valueOf(fm.get("status")));
        TaskStatus now;
        if (status == TaskState.IN_PROGRESS && was.status() != TaskState.IN_PROGRESS) {
            now = was.start();
        } else if (status == TaskState.OPEN && was.status() == TaskState.IN_PROGRESS
                && Preflight.STAGE.equals(fm.get(FIELD))) {
            now = was.back();
        } else {
            now = of(fm);
        }
        now.write(fm);
    }

    /**
     * What {@code lint} warns about: a stored {@code stage} outside {@code in-progress} and a pending Quality check,
     * worded by whether the status implies it, carries none or implies another; or none on {@code in-progress}.
     */
    public static Optional<String> offRule(Map<String, Object> fm) {
        var value = of(fm);
        Object stored = fm.get(FIELD);
        if (value.status() == TaskState.OPEN && value.isQualityCheck()) {
            return Optional.empty();
        }
        if (value.status() == TaskState.IN_PROGRESS) {
            return stored == null ? Optional.of("is in-progress without a stage; it is read as execute, and the next "
                    + "write adds it.") : Optional.empty();
        }
        if (stored == null) {
            return Optional.empty();
        }
        var status = value.status().text();
        String why;
        if (value.stage() == null) {
            why = "which its status " + status + " does not carry";
        } else if (value.stage().equals(stored)) {
            why = "which its status " + status + " implies";
        } else {
            why = "but its status " + status + " implies " + value.stage();
        }
        return Optional.of("stores stage " + stored + ", " + why + "; the next write removes it.");
    }

    /** Whether the status leaves the Stage open, so that {@code stage} is stored. */
    private boolean stored() {
        return status == TaskState.IN_PROGRESS || status == TaskState.OPEN && isQualityCheck();
    }

    private IllegalStateException illegal(String move) {
        return new IllegalStateException("A Task that is " + status.text() + (stage == null ? "" : " (stage " + stage
                + ")") + " cannot " + move + ".");
    }
}
