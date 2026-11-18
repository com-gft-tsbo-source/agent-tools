package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The first parsing pass: takes out the reserved global flags (anywhere before {@code --}) and
 * matches the leading words against the executable's commands.
 *
 * @param words     the command words given, matched or not
 * @param operation the matched operation, or empty when the words name a group, nothing, or no command
 * @param objects   {@code --format fields:} or {@code print:}, which leaves {@code format} empty
 * @param rest      the remaining tokens for the operation: positionals and operation flags
 */
public record CommandLine(boolean help, boolean version, Optional<String> workspace, Optional<String> config,
                          Optional<OutputFormat> format, Optional<ObjectFormat> objects, Verbosity verbosity,
                          List<String> words, Optional<Operation> operation, List<String> rest) {

    public enum Verbosity {
        QUIET, NORMAL, VERBOSE
    }

    public static CommandLine parse(List<String> args, List<Operation> operations) {
        boolean help = false;
        boolean version = false;
        String workspace = null;
        String config = null;
        OutputFormat format = null;
        ObjectFormat objects = null;
        var verbosity = Verbosity.NORMAL;
        var tokens = new ArrayList<String>();

        for (int i = 0; i < args.size(); i++) {
            var token = args.get(i);
            if (token.equals("--")) {
                tokens.addAll(args.subList(i, args.size()));
                break;
            }
            var name = token.contains("=") ? token.substring(0, token.indexOf('=')) : token;
            switch (name) {
                case "--help" -> help = true;
                case "--version" -> version = true;
                case "-v", "--verbose" -> verbosity = Verbosity.VERBOSE;
                case "-q", "--quiet" -> verbosity = Verbosity.QUIET;
                case "--workspace", "--config", "--format" -> {
                    String value;
                    if (token.contains("=")) {
                        value = token.substring(token.indexOf('=') + 1);
                    } else if (i + 1 < args.size()) {
                        value = args.get(++i);
                    } else {
                        throw ToolException.usage(name + " needs a value.");
                    }
                    switch (name) {
                        case "--workspace" -> workspace = value;
                        case "--config" -> config = value;
                        default -> {
                            objects = ObjectFormat.parse(value).orElse(null);
                            format = objects == null ? OutputFormat.parse(value) : null;
                        }
                    }
                }
                default -> tokens.add(token);
            }
        }

        var words = new ArrayList<String>();
        for (var token : tokens) {
            if (token.startsWith("-")) {
                break;
            }
            words.add(token);
        }
        Operation match = null;
        for (var op : operations) {
            var opWords = op.words();
            if (opWords.size() <= words.size() && words.subList(0, opWords.size()).equals(opWords)
                    && (match == null || opWords.size() > match.words().size())) {
                match = op;
            }
        }
        var consumed = match == null ? 0 : match.words().size();
        var rest = List.copyOf(tokens.subList(consumed, tokens.size()));
        return new CommandLine(help, version, Optional.ofNullable(workspace), Optional.ofNullable(config),
                Optional.ofNullable(format), Optional.ofNullable(objects), verbosity, List.copyOf(words), Optional.ofNullable(match), rest);
    }
}
