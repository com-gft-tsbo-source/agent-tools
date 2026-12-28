package com.gft.tsbo.agenttools.workspace.usecase;

import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.domain.NewTicket;
import com.gft.tsbo.agenttools.workspace.domain.Seeds;
import com.gft.tsbo.agenttools.workspace.domain.TargetArchitecture;
import com.gft.tsbo.agenttools.workspace.domain.TransformationKind;
import com.gft.tsbo.agenttools.workspace.port.Briefs;
import com.gft.tsbo.agenttools.workspace.port.Roadmap;
import com.gft.tsbo.agenttools.workspace.port.Tasks;
import com.gft.tsbo.agenttools.workspace.port.Undo;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/** Makes a directory the Workspace of a new Transformation (What at-workspace init seeds), all or nothing. */
public final class InitWorkspace {

    /** The stores of the new Workspace. */
    public record Stores(Briefs briefs, Roadmap roadmap, Tasks tasks) {
    }

    private static final String DOCS = "docs";
    private static final String TASKS = "tasks";
    private static final String ROADMAP = "roadmap";

    private final TextFiles files;
    private final DocumentCodec codec;
    private final Undo undo;
    private final Function<Workspace, Stores> stores;

    public InitWorkspace(TextFiles files, DocumentCodec codec, Undo undo, Function<Workspace, Stores> stores) {
        this.files = files;
        this.codec = codec;
        this.undo = undo;
        this.stores = stores;
    }

    /**
     * @param outer  the Workspace the directory lies in, or {@code null}
     * @param home   the user's home directory, which discovery never takes for a Workspace
     * @param target {@code null} when not given
     */
    public Map<String, Object> init(Path directory, Path home, Workspace outer, TransformationKind kind,
            TargetArchitecture target) {
        if (target != null && !kind.hasTarget()) {
            throw ToolException.usage("--target-architecture does not go with --kind " + kind.key()
                    + ", which has no target architecture to decide.");
        }
        var workspace = new Workspace(directory);
        refuseUsed(workspace, home);

        var effective = target != null ? target
                : kind.hasTarget() ? TargetArchitecture.TO_BE_PROPOSED : TargetArchitecture.GIVEN;
        var mark = undo.mark(Stream.of(Workspace.MARKER, DOCS, TASKS, ROADMAP).map(directory::resolve).toList());
        List<Created> created;
        try {
            files.write(workspace.config(), Seeds.config(kind));
            created = seed(stores.apply(workspace), kind, effective);
        } catch (RuntimeException e) {
            var left = mark.undo();
            if (left.isEmpty()) {
                throw e;
            }
            var problem = e instanceof ToolException t ? t.problem() : Problem.internal(String.valueOf(e.getMessage()));
            throw new ToolException(problem.with("left-behind", left.stream().map(Path::toString).toList()), e);
        }

        var result = new LinkedHashMap<String, Object>();
        result.put("workspace", directory.toString());
        result.put("kind", kind.key());
        result.put("target-architecture", effective.key());
        result.put("config", workspace.relativize(workspace.config()));
        result.put("created", created);
        result.put("warnings", outer == null ? List.of() : List.of("The new Workspace lies inside the Workspace "
                + outer.root() + "; commands run in " + directory + " use the new one."));
        result.put("next-steps", nextSteps(created.getFirst()));
        return result;
    }

    private void refuseUsed(Workspace workspace, Path home) {
        var root = workspace.root();
        if (files.isDirectory(workspace.marker())) {
            throw new ToolException(Problem.rejected(root + " is a Workspace already: it has a '" + Workspace.MARKER
                    + "/' directory."));
        }
        if (root.equals(home.toAbsolutePath().normalize())) {
            throw new ToolException(Problem.rejected(root + " is the home directory, whose '" + Workspace.MARKER
                    + "/' holds the user's configuration and never marks a Workspace."));
        }
        var documents = Stream.of(files.glob(root.resolve(DOCS), "*/*.md"), files.glob(root.resolve(TASKS), "*.md"),
                        files.glob(root.resolve(ROADMAP), "*/*.md"))
                .flatMap(List::stream).filter(this::isDocument).map(workspace::relativize).toList();
        if (!documents.isEmpty()) {
            throw new ToolException(Problem.rejected(root + " holds Documents of another Workspace already: "
                    + documents.getFirst() + (documents.size() == 1 ? "." : " and " + (documents.size() - 1)
                    + " more.")).with("documents", documents));
        }
    }

    /** Whether a Tool wrote the file, unlike the Markdown a source tree brings along. */
    private boolean isDocument(Path file) {
        try {
            var frontmatter = codec.parse(files.read(file).orElse("")).frontmatter();
            return frontmatter.containsKey("handle") && frontmatter.containsKey("type");
        } catch (DocumentFormatException e) {
            return false;
        }
    }

    /** The Brief comes first. */
    private static List<Created> seed(Stores stores, TransformationKind kind, TargetArchitecture target) {
        var created = new ArrayList<Created>();
        var brief = stores.briefs().create(Seeds.BRIEF, kind, target);
        created.add(brief);
        var map = stores.roadmap().createMap(Seeds.MAP, Seeds.destination(kind));
        created.add(map);
        String targetAdr = null;
        if (kind.hasTarget()) {
            var ticket = stores.roadmap().createTicket(new NewTicket(map.handle(), Seeds.TARGET_ADR,
                    Seeds.targetAdrQuestion(target, brief.handle()), target == TargetArchitecture.GIVEN,
                    Seeds.TARGET_ADR_TEMPLATE, brief.handle(), null));
            created.add(ticket);
            targetAdr = ticket.handle();
        }
        created.add(stores.roadmap().createTicket(new NewTicket(map.handle(), Seeds.PLAN,
                Seeds.planQuestion(kind, brief.handle()), false, Seeds.PLAN_TEMPLATE, brief.handle(), targetAdr)));
        if (kind.hasSource()) {
            created.add(stores.tasks().createGroup(Seeds.GROUP_KEY, Seeds.GROUP, Seeds.groupDescription()));
            created.add(stores.tasks().createDetailTask(Seeds.GROUP_KEY, Seeds.DETAIL_TASK,
                    Seeds.detailTask(brief.handle(), map.handle()), brief.handle()));
        }
        return created;
    }

    private static List<String> nextSteps(Created brief) {
        return List.of("Fill in the Transformation Brief: the fields and the body of " + brief.path() + ".",
                "Record it with at-doc revise " + brief.handle() + ", then at-doc submit " + brief.handle()
                        + " and at-doc approve " + brief.handle() + ", each with --revision, the revision in its file.",
                "See what comes next: at-prompt-runner next.");
    }
}
