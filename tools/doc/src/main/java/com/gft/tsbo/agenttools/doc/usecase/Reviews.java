package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.doc.port.Tasks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The reviewer's task in {@code at-review} (The review Executable): a Review Report is written for the Task under
 * review, one open report per Task (one linked to it is no longer open), and {@code submit} hands its verdict to
 * {@code at-task review submit}, approving an approving draft on the way (Faster approvals with at-review). The other
 * lifecycle commands are {@link Lifecycle}'s within {@link Scope#REVIEW}.
 */
public final class Reviews {

    static final String TYPE = "review-report";
    static final String REL = "reviews";

    /** What {@code create} takes besides the Task and the verdict; refs, evidence and fields as in {@link Drafts}. */
    public record NewReview(String task, String verdict, String title, List<String> ref,
                            List<Map<String, Object>> refs, List<Object> evidence, Map<String, Object> fields, String reopenTo) {

        public NewReview {
            ref = ref == null ? List.of() : List.copyOf(ref);
            fields = fields == null ? Map.of() : Map.copyOf(fields);
        }
    }

    private final DocumentStore store;
    private final Drafts drafts;
    private final Lifecycle lifecycle;
    private final Tasks tasks;

    public Reviews(DocumentStore store, Drafts drafts, Lifecycle lifecycle, Tasks tasks) {
        this.store = store;
        this.drafts = drafts;
        this.lifecycle = lifecycle;
        this.tasks = tasks;
    }

    /**
     * {@code {handle, id, type, title, status, revision, path}}: a draft with a {@code reviews} ref to the Task as
     * given and the verdict; the title defaults to {@code Review of <Handle>}.
     *
     * @throws ToolException rejected (exit 5) for a Task not in review, conflict (exit 4) when the Task has a Review
     *                       Report in draft or review that is not linked to it yet, the Task's
     *                       not found (exit 3), and whatever {@code create} refuses; nothing is written then
     */
    public Map<String, Object> create(NewReview review) {
        if (review.fields().containsKey("verdict")) {
            throw ToolException.usage("Give the verdict with --verdict, not as a field.");
        }
        if (review.reopenTo() != null) {
            if ("approved".equals(review.verdict())) {
                throw new ToolException(Problem.rejected("--reopen-to goes with the verdict changes-requested; only "
                        + "changes-requested sends a Task back."));
            }
            if (review.fields().containsKey("reopen-to")) {
                throw new ToolException(Problem.rejected("Give reopen-to with --reopen-to or --field reopen-to=, "
                        + "not both."));
            }
        }
        var task = inReview(review.task());
        var open = store.index().entries().stream()
                .filter(e -> TYPE.equals(e.type()) && List.of("draft", "review").contains(status(e)))
                .filter(e -> reviewed(e.frontmatter()).stream()
                        .anyMatch(id -> id.equals(task.id()) || id.equals(task.handle())))
                .toList();
        var linked = open.isEmpty() ? Set.<String>of() : tasks.linkedReports(task.handle());
        var unlinked = open.stream().filter(e -> !linked.contains(e.handle().toString())).findFirst();
        if (unlinked.isPresent()) {
            var handle = unlinked.get().handle();
            throw new ToolException(Problem.conflict(task.handle() + " already has the open Review Report " + handle
                    + " (" + status(unlinked.get()) + "); edit and revise it, or rework it from review.")
                    .with("report", handle.toString()));
        }
        var refs = new ArrayList<>(review.ref());
        refs.add(REL + "=" + review.task());
        var fields = new LinkedHashMap<>(review.fields());
        if (review.reopenTo() != null) {
            fields.put("reopen-to", review.reopenTo());
        }
        fields.put("verdict", review.verdict());
        String title = review.title() == null || review.title().isBlank() ? "Review of " + task.handle()
                : review.title();
        return drafts.create(Scope.REVIEW, new Drafts.NewDraft(TYPE, title, refs, review.refs(), review.evidence(),
                fields));
    }

    /**
     * {@code {report, task}}: moves a draft out of draft and links it to the Task it reviews through
     * {@code at-task review submit}, passing the report's revision after that write; a report in review or approved
     * is only linked. A draft whose verdict is {@code approved} when {@code submit} runs is approved as by
     * {@code approve}, any other draft submitted to review (Faster approvals with at-review). Before anything is
     * written, the {@code reviews} Pin must be the Task's revision (Pinning what a ref was read at). Not atomic: when
     * the link fails, the report stays in review or approved and a second {@code submit} links it.
     *
     * @throws ToolException usage (exit 2) for another type, rejected (exit 5) for a superseded report, one without
     *                       exactly one {@code reviews} ref or without a Pin on it, or a Task not in review,
     *                       conflict (exit 4) on a stale revision or a Pin unequal to the Task's revision (nothing
     *                       written in these cases), and {@code at-task}'s refusal with its exit code
     */
    public Map<String, Object> submit(String idOrHandle, long revision) {
        var stored = Writes.writable(store, Scope.REVIEW, idOrHandle, "submit");
        var handle = stored.entry().handle().toString();
        var status = status(stored.entry());
        if ("superseded".equals(status)) {
            var successor = successor(store.index(), stored.entry());
            throw new ToolException(Problem.rejected(handle + " is superseded; its verdict has been replaced. "
                    + successor.map(s -> "Submit its successor " + s.handle() + " instead.")
                            .orElse("Submit its successor instead.")));
        }
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        var reviewed = reviewed(stored.document().frontmatter());
        if (reviewed.size() != 1) {
            throw new ToolException(Problem.rejected(handle + " has " + reviewed.size() + " 'reviews' references; "
                    + "a Review Report reviews one Task. Fix it in the file and revise it."));
        }
        var task = reviewed.get(0);
        checkPin(stored, status, inReview(task));
        Map<String, Object> report;
        long linked;
        if ("draft".equals(status)) {
            report = "approved".equals(stored.document().frontmatter().get("verdict"))
                    ? lifecycle.approve(Scope.REVIEW, handle, revision)
                    : lifecycle.submit(Scope.REVIEW, handle, revision);
            linked = store.read(handle).revision();
        } else if ("review".equals(status) || "approved".equals(status)) {
            report = view(stored);
            linked = stored.revision();
        } else {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; submit starts from draft, review "
                    + "or approved."));
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("report", report);
        result.put("task", tasks.submitReview(task, handle, linked));
        return result;
    }

    /**
     * The report's {@code reviews} Pin must be the Task's revision, as {@code at-task review submit} checks again; no
     * Pin is rejected (exit 5), another revision a conflict (exit 4). Only {@code at-task} lists the History since the
     * Pin, so the message points to {@code at-task show} (Detailing the review submit Pin check); the hint to renew
     * it follows the report's status (Renewing a stale review Pin).
     */
    private static void checkPin(DocumentStore.Stored stored, String status, Tasks.Task task) {
        var handle = stored.entry().handle().toString();
        var pin = refs(stored.document().frontmatter()).stream()
                .filter(r -> REL.equals(r.get("rel")))
                .findFirst().flatMap(Pins::pinOf);
        String renew = renewal(handle, status, stored.revision(), task.revision());
        if (pin.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " has no Pin on its reviews ref to " + task.handle()
                    + "; " + renew).with("revision", stored.revision()));
        }
        if (pin.get() != task.revision()) {
            throw new ToolException(Problem.conflict(handle + " is pinned at " + task.handle() + " revision "
                    + pin.get() + ", which is now at " + task.revision() + "; read what changed with at-task show "
                    + task.handle() + ", " + renew).with("pinned", pin.get()).with("current", task.revision()));
        }
    }

    /** How to renew the Pin of a report in its status: only a draft can be revised. */
    private static String renewal(String handle, String status, long revision, long current) {
        String pin = "\"revision: " + current + "\"";
        return switch (status) {
            case "draft" -> "add " + pin + " to its reviews ref, then: at-review revise " + handle + " --revision "
                    + revision;
            case "review" -> "send it back to draft with at-review rework " + handle + " --revision " + revision
                    + ", add " + pin + " to its reviews ref, then: at-review revise " + handle;
            default -> "start a successor with at-review supersede " + handle + " --revision " + revision
                    + " and renew the Pin (" + pin + ") there";
        };
    }

    private static List<Map<?, ?>> refs(Map<String, Object> frontmatter) {
        var out = new ArrayList<Map<?, ?>>();
        if (frontmatter.get("refs") instanceof List<?> refs) {
            for (var ref : refs) {
                if (ref instanceof Map<?, ?> m) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    /**
     * The Tasks the {@code reviews} refs in a Review Report's frontmatter name: by the {@code handle} a ref carries,
     * else by its {@code id} as stored.
     */
    static List<String> reviewed(Map<String, Object> frontmatter) {
        var ids = new ArrayList<String>();
        if (frontmatter.get("refs") instanceof List<?> refs) {
            for (var ref : refs) {
                if (ref instanceof Map<?, ?> m && REL.equals(m.get("rel")) && m.get("id") instanceof String id) {
                    ids.add(m.get("handle") instanceof String handle ? handle : id);
                }
            }
        }
        return ids;
    }

    /** @throws ToolException rejected (exit 5) unless {@code at-task} has the Task in review */
    private Tasks.Task inReview(String ref) {
        var task = tasks.show(ref);
        if (!task.inReview()) {
            throw new ToolException(Problem.rejected(task.handle() + " is " + task.state() + ", not in-review; "
                    + "only a Task under review gets a Review Report. Nothing was written."));
        }
        return task;
    }

    /** The first Document after {@code entry} in its {@code supersedes} chain that is not superseded itself. */
    private static Optional<Entry> successor(DocumentIndex index, Entry entry) {
        var seen = new HashSet<Object>();
        var next = Writes.successors(index, entry);
        while (!next.isEmpty()) {
            var successor = next.get(0);
            if (!seen.add(successor.id())) {
                break;
            }
            if (!"superseded".equals(status(successor))) {
                return Optional.of(successor);
            }
            next = Writes.successors(index, successor);
        }
        return Optional.empty();
    }

    private static String status(Entry entry) {
        return String.valueOf(entry.frontmatter().get("status"));
    }

    private static Map<String, Object> view(DocumentStore.Stored stored) {
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", stored.entry().handle().toString());
        view.put("id", stored.entry().id().toString());
        view.put("type", stored.entry().type());
        view.put("status", stored.document().frontmatter().get("status"));
        view.put("revision", stored.revision());
        view.put("path", stored.entry().path());
        return view;
    }
}
