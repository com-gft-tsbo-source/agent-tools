package com.gft.tsbo.agenttools.common.domain.template;

import com.gft.tsbo.agenttools.common.domain.template.Node.ActionNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BoolNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BranchNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BreakNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ChainNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.CommandNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ContinueNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.DotNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.FieldNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.IdentifierNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ListNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.NilNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.NumberNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.PipeNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.RangeNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.StringNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.TemplateNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.TextNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.VariableNode;
import com.gft.tsbo.agenttools.common.domain.template.Parser.Tree;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Walks a parse tree over data, following Go's {@code text/template/exec.go} with {@code missingkey=error}. */
final class Executor {

    /** Lower than Go's 100000: Java's default thread stack holds a few thousand nested template calls. */
    static final int MAX_DEPTH = 256;

    /** The pipeline value is absent (first command of a pipeline). */
    private static final Object MISSING = new Object();

    private static final class Var {
        final String name;
        Object value;

        Var(String name, Object value) {
            this.name = name;
            this.value = value;
        }
    }

    private static final class LoopSignal extends RuntimeException {
        private static final long serialVersionUID = 1L;

        LoopSignal() {
            super(null, null, false, false);
        }
    }

    private static final LoopSignal BREAK = new LoopSignal();
    private static final LoopSignal CONTINUE = new LoopSignal();

    private final Templates set;
    private final Tree tree;
    private final StringBuilder out;
    private final int depth;
    private final List<Var> vars = new ArrayList<>();
    private Node at;

    private Executor(Templates set, Tree tree, StringBuilder out, int depth) {
        this.set = set;
        this.tree = tree;
        this.out = out;
        this.depth = depth;
    }

    static void execute(Templates set, Tree tree, Object data, StringBuilder out, int depth) {
        var executor = new Executor(set, tree, out, depth);
        Object dot = Values.normalize(data);
        executor.vars.add(new Var("$", dot));
        executor.at = tree.root();
        executor.walk(dot, tree.root());
    }

    // --- errors

    private TemplateException error(String message) {
        int pos = at.pos();
        String text = tree.text();
        String before = text.substring(0, Math.min(pos, text.length()));
        int line = 1 + (int) before.chars().filter(c -> c == '\n').count();
        int newline = before.lastIndexOf('\n');
        int column = newline >= 0 ? pos - newline - 1 : pos;
        String context = at.toString();
        if (context.length() > 20) {
            context = context.substring(0, 20) + "...";
        }
        return new TemplateException(Phase.EXECUTE, "template: " + tree.parseName() + ":" + line + ":" + column
                + ": executing \"" + tree.name() + "\" at <" + context + ">: " + message);
    }

    // --- variables

    private void pop(int mark) {
        while (vars.size() > mark) {
            vars.remove(vars.size() - 1);
        }
    }

    private void setVar(String name, Object value) {
        for (int i = vars.size() - 1; i >= 0; i--) {
            if (vars.get(i).name.equals(name)) {
                vars.get(i).value = value;
                return;
            }
        }
        throw error("undefined variable: " + name);
    }

    private void setTopVar(int n, Object value) {
        vars.get(vars.size() - n).value = value;
    }

    private Object varValue(String name) {
        for (int i = vars.size() - 1; i >= 0; i--) {
            if (vars.get(i).name.equals(name)) {
                return vars.get(i).value;
            }
        }
        throw error("undefined variable: " + name);
    }

    // --- statements

    private void walk(Object dot, Node node) {
        at = node;
        switch (node) {
            case ActionNode action -> {
                Object value = evalPipeline(dot, action.pipe());
                if (action.pipe().decl().isEmpty()) {
                    out.append(value == null ? "<no value>" : GoFormat.value(value));
                }
            }
            case BranchNode branch -> walkBranch(dot, branch);
            case ListNode list -> list.nodes().forEach(n -> walk(dot, n));
            case RangeNode range -> walkRange(dot, range);
            case TemplateNode template -> walkTemplate(dot, template);
            case TextNode text -> out.append(text.text());
            case BreakNode b -> throw BREAK;
            case ContinueNode c -> throw CONTINUE;
            default -> throw error("unknown node: " + node);
        }
    }

    private void walkBranch(Object dot, BranchNode branch) {
        int mark = vars.size();
        try {
            Object value = evalPipeline(dot, branch.pipe());
            if (Values.truth(value)) {
                walk(branch.isWith() ? value : dot, branch.list());
            } else if (branch.elseList() != null) {
                walk(dot, branch.elseList());
            }
        } finally {
            pop(mark);
        }
    }

    private void walkRange(Object dot, RangeNode range) {
        int outer = vars.size();
        try {
            Object value = evalPipeline(dot, range.pipe());
            int mark = vars.size();
            boolean ran = false;
            try {
                switch (value) {
                    case null -> {
                    }
                    case List<?> list -> {
                        for (int i = 0; i < list.size(); i++) {
                            ran = true;
                            iterate(range, mark, (long) i, Values.normalize(list.get(i)));
                        }
                    }
                    case Map<?, ?> map -> {
                        for (var entry : GoFormat.sorted(map).entrySet()) {
                            ran = true;
                            iterate(range, mark, entry.getKey(), Values.normalize(entry.getValue()));
                        }
                    }
                    case Long count -> {
                        if (range.pipe().decl().size() > 1) {
                            at = range;
                            throw error("can't use " + count + " to iterate over more than one variable");
                        }
                        for (long i = 0; i < count; i++) {
                            ran = true;
                            iterate(range, mark, null, i);
                        }
                    }
                    default -> {
                        at = range;
                        throw error("range can't iterate over " + GoFormat.value(value));
                    }
                }
            } catch (LoopSignal signal) {
                if (signal != BREAK) {
                    throw signal;
                }
            }
            if (!ran && range.elseList() != null) {
                walk(dot, range.elseList());
            }
        } finally {
            pop(outer);
        }
    }

    private void iterate(RangeNode range, int mark, Object index, Object element) {
        PipeNode pipe = range.pipe();
        if (!pipe.decl().isEmpty()) {
            if (pipe.isAssign()) {
                setVar(pipe.decl().get(0).idents().get(0), pipe.decl().size() > 1 ? index : element);
            } else {
                setTopVar(1, element);
            }
        }
        if (pipe.decl().size() > 1) {
            if (pipe.isAssign()) {
                setVar(pipe.decl().get(1).idents().get(0), element);
            } else {
                setTopVar(2, index);
            }
        }
        try {
            walk(element, range.list());
        } catch (LoopSignal signal) {
            if (signal != CONTINUE) {
                throw signal;
            }
        } finally {
            pop(mark);
        }
    }

    private void walkTemplate(Object dot, TemplateNode node) {
        at = node;
        Tree target = set.lookup(node.name());
        if (target == null) {
            throw error("template \"" + node.name() + "\" not defined");
        }
        if (depth >= MAX_DEPTH) {
            throw error("exceeded maximum template depth (" + MAX_DEPTH + ")");
        }
        Object newDot = evalPipeline(dot, node.pipe());
        execute(set, target, newDot, out, depth + 1);
    }

    // --- expressions

    private Object evalPipeline(Object dot, PipeNode pipe) {
        if (pipe == null) {
            return null;
        }
        at = pipe;
        Object value = MISSING;
        for (CommandNode cmd : pipe.cmds()) {
            value = Values.normalize(evalCommand(dot, cmd, value));
        }
        for (VariableNode variable : pipe.decl()) {
            if (pipe.isAssign()) {
                setVar(variable.idents().get(0), value);
            } else {
                vars.add(new Var(variable.idents().get(0), value));
            }
        }
        return value;
    }

    private Object evalCommand(Object dot, CommandNode cmd, Object pipeValue) {
        Node first = cmd.args().get(0);
        switch (first) {
            case FieldNode field:
                return evalFieldChain(dot, dot, field, field.idents(), cmd.args(), pipeValue);
            case ChainNode chain:
                return evalChain(dot, chain, cmd.args(), pipeValue);
            case IdentifierNode identifier:
                return evalFunction(dot, identifier, cmd.args(), pipeValue);
            case PipeNode pipe:
                notAFunction(cmd.args(), pipeValue);
                return evalPipeline(dot, pipe);
            case VariableNode variable:
                return evalVariable(dot, variable, cmd.args(), pipeValue);
            default:
                break;
        }
        at = first;
        notAFunction(cmd.args(), pipeValue);
        return switch (first) {
            case BoolNode b -> b.value();
            case DotNode d -> dot;
            case NilNode n -> throw error("nil is not a command");
            case NumberNode n -> n.value();
            case StringNode s -> s.text();
            default -> throw error("can't evaluate command \"" + first + "\"");
        };
    }

    private void notAFunction(List<Node> args, Object pipeValue) {
        if (args.size() > 1 || pipeValue != MISSING) {
            throw error("can't give argument to non-function " + args.get(0));
        }
    }

    private Object evalChain(Object dot, ChainNode chain, List<Node> args, Object pipeValue) {
        if (chain.node() instanceof NilNode) {
            throw error("indirection through explicit nil in " + chain);
        }
        Object receiver = evalArg(dot, chain.node());
        return evalFieldChain(dot, receiver, chain, chain.fields(), args, pipeValue);
    }

    private Object evalVariable(Object dot, VariableNode variable, List<Node> args, Object pipeValue) {
        at = variable;
        Object value = varValue(variable.idents().get(0));
        if (variable.idents().size() == 1) {
            notAFunction(args, pipeValue);
            return value;
        }
        var idents = variable.idents();
        return evalFieldChain(dot, value, variable, idents.subList(1, idents.size()), args, pipeValue);
    }

    private Object evalFieldChain(Object dot, Object receiver, Node node, List<String> idents, List<Node> args,
            Object pipeValue) {
        at = node;
        Object current = receiver;
        int n = idents.size();
        for (int i = 0; i < n - 1; i++) {
            current = evalField(idents.get(i), List.of(node), MISSING, current);
        }
        return evalField(idents.get(n - 1), args, pipeValue, current);
    }

    private Object evalField(String name, List<Node> args, Object pipeValue, Object receiver) {
        boolean hasArgs = args.size() > 1 || pipeValue != MISSING;
        if (receiver == null) {
            throw error("nil pointer evaluating interface {}." + name);
        }
        if (receiver instanceof Map<?, ?> map) {
            if (hasArgs) {
                throw error(name + " is not a method but has arguments");
            }
            if (!map.containsKey(name)) {
                throw error("map has no entry for key \"" + name + "\"");
            }
            return Values.normalize(map.get(name));
        }
        throw error("can't evaluate field " + name + " in type " + Values.typeName(receiver));
    }

    private Object evalFunction(Object dot, IdentifierNode node, List<Node> args, Object pipeValue) {
        at = node;
        String name = node.name();
        TemplateFunction function = set.function(name);
        if (function == null) {
            throw error("\"" + name + "\" is not a defined function");
        }
        List<Node> argNodes = args.subList(1, args.size());
        int count = argNodes.size() + (pipeValue == MISSING ? 0 : 1);
        String arityError = function.arityError(name, count);
        if (arityError != null) {
            throw error(arityError);
        }
        if (function == Functions.AND || function == Functions.OR) {
            boolean isOr = function == Functions.OR;
            Object value = null;
            for (Node arg : argNodes) {
                value = evalArg(dot, arg);
                if (Values.truth(value) == isOr) {
                    return value;
                }
            }
            return pipeValue == MISSING ? value : pipeValue;
        }
        var values = new ArrayList<Object>();
        for (Node arg : argNodes) {
            values.add(evalArg(dot, arg));
        }
        if (pipeValue != MISSING) {
            values.add(pipeValue);
        }
        at = node;
        try {
            return Values.normalize(function.body().apply(values));
        } catch (TemplateException e) {
            throw e;
        } catch (RuntimeException e) {
            throw error("error calling " + name + ": " + e.getMessage());
        }
    }

    private Object evalArg(Object dot, Node node) {
        at = node;
        return switch (node) {
            case DotNode d -> dot;
            case NilNode n -> null;
            case FieldNode field -> evalFieldChain(dot, dot, field, field.idents(), List.of(field), MISSING);
            case VariableNode variable -> evalVariable(dot, variable, List.of(variable), MISSING);
            case PipeNode pipe -> evalPipeline(dot, pipe);
            case IdentifierNode identifier -> evalFunction(dot, identifier, List.of(identifier), MISSING);
            case ChainNode chain -> evalChain(dot, chain, List.of(chain), MISSING);
            case BoolNode b -> b.value();
            case NumberNode n -> n.value();
            case StringNode s -> s.text();
            default -> throw error("can't handle " + node + " as argument");
        };
    }
}
