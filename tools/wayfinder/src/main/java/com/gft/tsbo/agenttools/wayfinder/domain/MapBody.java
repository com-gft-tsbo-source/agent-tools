package com.gft.tsbo.agenttools.wayfinder.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The body of a wayfinder map: the notes above its first heading, the H1, the text before the first section, and its
 * {@code ##} sections in their order.
 *
 * @param notes    the paragraphs above the first heading (the H1, or the first section without one), each as written
 * @param title    the H1's text, {@code null} when there is none
 * @param preamble the text between the H1 and the first section, stripped
 * @param sections the sections, each with its text stripped of blank lines around it
 */
public record MapBody(List<String> notes, String title, String preamble, List<Section> sections) {

    /** The Map's sections in the order of its body skeleton. */
    public static final List<String> SECTIONS = List.of("Destination", "Notes", "Not yet specified", "Out of scope");

    private static final Pattern DATED = Pattern.compile("^\\*\\*[^*]*?(\\d{4}-\\d{2}-\\d{2})[^*]*\\*\\*");

    public record Section(String name, String text) {
    }

    /** A note with a date in its bold lead, its text without the blockquote markers. */
    public record DatedNote(String date, String text) {
    }

    public MapBody {
        notes = List.copyOf(notes);
        sections = List.copyOf(sections);
    }

    public static MapBody parse(String body) {
        var lines = Markdown.lines(body);
        var notes = new ArrayList<String>();
        var block = new ArrayList<String>();
        int i = 0;
        for (; i < lines.size() && !lines.get(i).startsWith("# ") && !lines.get(i).startsWith("## "); i++) {
            if (lines.get(i).isBlank()) {
                flush(block, notes);
            } else {
                block.add(lines.get(i));
            }
        }
        flush(block, notes);
        if (i == lines.size()) {
            return new MapBody(notes, null, "", List.of());
        }
        String title = null;
        if (lines.get(i).startsWith("# ")) {
            title = lines.get(i).substring(2).strip();
            i++;
        }
        var preamble = new ArrayList<String>();
        var sections = new ArrayList<Section>();
        String name = null;
        var text = new ArrayList<String>();
        boolean fenced = false;
        for (; i < lines.size(); i++) {
            var line = lines.get(i);
            fenced ^= Markdown.isFence(line);
            if (!fenced && line.startsWith("## ")) {
                if (name != null) {
                    sections.add(new Section(name, Markdown.strip(text)));
                }
                name = line.substring(3).strip();
                text = new ArrayList<>();
            } else {
                (name == null ? preamble : text).add(line);
            }
        }
        if (name != null) {
            sections.add(new Section(name, Markdown.strip(text)));
        }
        return new MapBody(notes, title, Markdown.strip(preamble), sections);
    }

    private static void flush(List<String> block, List<String> into) {
        if (!block.isEmpty()) {
            into.add(String.join("\n", block));
            block.clear();
        }
    }

    /** The note as a History entry when it is a blockquote whose bold lead holds a date. */
    public static Optional<DatedNote> dated(String note) {
        var lines = note.lines().toList();
        if (!lines.stream().allMatch(l -> l.startsWith(">"))) {
            return Optional.empty();
        }
        var text = String.join(" ", lines.stream().map(l -> l.replaceFirst("^>\\s?", "")).toList()).strip();
        var m = DATED.matcher(text);
        return m.find() ? Optional.of(new DatedNote(m.group(1), text)) : Optional.empty();
    }

    public Optional<Section> section(String name) {
        return sections.stream().filter(s -> s.name().equals(name)).findFirst();
    }

    public MapBody without(String name) {
        return new MapBody(notes, title, preamble, sections.stream().filter(s -> !s.name().equals(name)).toList());
    }

    /** The section replaced, or added in front of the first section following it in {@link #SECTIONS}. */
    public MapBody with(String name, String text) {
        var out = new ArrayList<>(sections);
        for (int i = 0; i < out.size(); i++) {
            if (out.get(i).name().equals(name)) {
                out.set(i, new Section(name, text));
                return new MapBody(notes, title, preamble, out);
            }
        }
        int order = SECTIONS.indexOf(name);
        int at = out.size();
        for (int i = 0; i < out.size(); i++) {
            int other = SECTIONS.indexOf(out.get(i).name());
            if (order >= 0 && other > order) {
                at = i;
                break;
            }
        }
        out.add(at, new Section(name, text));
        return new MapBody(notes, title, preamble, out);
    }

    /** The body below the notes: the H1 with {@code title}, the preamble and the sections. */
    public String format(String title) {
        var sb = new StringBuilder("# ").append(title).append("\n\n");
        if (!preamble.isEmpty()) {
            sb.append(preamble).append("\n\n");
        }
        for (var section : sections) {
            sb.append("## ").append(section.name()).append("\n\n");
            if (!section.text().isEmpty()) {
                sb.append(section.text()).append("\n\n");
            }
        }
        return sb.toString().stripTrailing() + "\n";
    }
}
