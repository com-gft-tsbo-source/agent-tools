package com.gft.tsbo.agenttools.workspace.domain;

/** The titles and texts a new Workspace is seeded with (What at-workspace init seeds). */
public final class Seeds {

    public static final String BRIEF = "Transformation Brief";
    public static final String MAP = "Architecture";
    public static final String TARGET_ADR = "Target architecture";
    public static final String PLAN = "Transformation Plan";
    public static final String GROUP_KEY = "analysis";
    public static final String GROUP = "Analysis";
    public static final String DETAIL_TASK = "Detail the analysis";

    public static final String TARGET_ADR_TEMPLATE = "author/target-adr";
    public static final String PLAN_TEMPLATE = "meta/transformation-plan";

    private Seeds() {
    }

    public static String config(TransformationKind kind) {
        return """
                # The configuration of this Workspace, the directory of one Transformation; one section per Tool, and common.
                common:
                  vars:
                    # The kind of the Transformation: migration, creation or documentation.
                    kind: %s
                """.formatted(kind.key());
    }

    public static String destination(TransformationKind kind) {
        return kind.hasTarget()
                ? "The target architecture is decided in approved ADRs, and the Transformation Plan is approved."
                : "The Transformation Plan is approved.";
    }

    public static String targetAdrQuestion(TargetArchitecture target, String brief) {
        return firstTheBrief(brief) + (target == TargetArchitecture.GIVEN
                ? "How is the target architecture the Brief gives recorded as ADRs, one per decision a later Task relies on?"
                : "Which target architecture does the Transformation aim at? Put two or three options, with what each "
                        + "costs and gains, to the human, and record the choice as ADRs.");
    }

    public static String planQuestion(TransformationKind kind, String brief) {
        return firstTheBrief(brief) + "Which Groups of Tasks lead from "
                + (kind.hasSource() ? "the existing source" : "the Brief") + " to "
                + (kind.hasTarget() ? "the target architecture" : "its documentation")
                + ", in which order, and when is each one done? The answer is a Document of the type "
                + "transformation-plan, approved by the human.";
    }

    private static String firstTheBrief(String brief) {
        return "The Transformation Brief " + brief + " is approved before this ticket is worked on; it states the "
                + "goals and the constraints.\n\n";
    }

    public static String groupDescription() {
        return "The analysis of the existing source, which the decisions about the Transformation build on. "
                + "The source is read-only: a Task of this Group writes Documents, never source code.";
    }

    /** What the template {@code meta/detail-group} will say, for {@code work-on-task}. */
    public static String detailTask(String brief, String map) {
        return """
                Derive the Tasks of the Group `%1$s` with the human, from the approved Transformation Brief (input `brief`) and an inventory of the existing source.

                1. Get an overview of the source: its parts, their sizes and languages, and how they depend on each other.
                2. Settle with the human, in this session, which analyses the Transformation needs, how the source is cut into them, and their order. Where the human is not there, ask with a Blocker.
                3. Create one Task per analysis with `at-task create` in the Group `%1$s`, each with a description that says its scope, the Brief and its sources as `inputs`, and its Documents as `outputs`.
                4. Record what was settled in one Detail ticket, `at-roadmap ticket create --map %2$s --kind detail` with `--tasks` for each of the new Tasks; claim it and resolve it.

                Change no source code and write no analysis yourself. %3$s is where the goals and constraints are found.
                """.formatted(GROUP_KEY, map, brief);
    }
}
