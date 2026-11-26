package com.gft.tsbo.agenttools.wayfinder.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.RelativeLinks;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.wayfinder.domain.Decisions;
import com.gft.tsbo.agenttools.wayfinder.domain.MapBody;
import com.gft.tsbo.agenttools.wayfinder.domain.TicketBody;
import com.gft.tsbo.agenttools.wayfinder.port.Adrs;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap.Entry;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap.Imported;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap.Ref;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap.Written;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * {@code at-wayfinder import --dialect frontmatter} (Detailing the roadmap import items 5 to 12, Detailing
 * at-wayfinder import): reads a map and the {@code tickets/} beside it, maps them to Maps and tickets and writes them
 * through the roadmap store's import, all or none. Links in bodies and History follow through the import; this use
 * case points dangling ADR links at the doc store and rebases the gists, which the store keeps as written.
 */
public final class ImportChart {

    private static final Pattern FILE = Pattern.compile("^(\\d+)-.*\\.md$");
    private static final Pattern LABEL = Pattern.compile("^wayfinder:(research|prototype|grilling|task)$");
    private static final Pattern ADR = Pattern.compile("^(?:ADR-)?(\\d{4})-.+");
    private static final Pattern SCHEME = Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:");
    private static final String DECISIONS = "Decisions so far";
    private static final String NOTES = "Notes";

    private final TextFiles files;
    private final DocumentCodec codec;
    private final Roadmap roadmap;
    private final Adrs adrs;
    private final Path workspace;
    private final Path workingDirectory;
    private final String now;

    /**
     * @param workspace        the Workspace root, which the roadmap store's paths are relative to
     * @param workingDirectory what the map file and every source are relative to
     * @param now              the import time, for the History entries naming the source
     */
    public ImportChart(TextFiles files, DocumentCodec codec, Roadmap roadmap, Adrs adrs, Path workspace,
            Path workingDirectory, String now) {
        this.files = files;
        this.codec = codec;
        this.roadmap = roadmap;
        this.adrs = adrs;
        this.workspace = workspace;
        this.workingDirectory = workingDirectory;
        this.now = now;
    }

    /** A file of the chart: where it is, and what is wrong with it. */
    private class Source {
        final Path path;
        final String key;
        final List<String> violations = new ArrayList<>();

        Source(Path path) {
            this.path = path;
            this.key = workingDirectory.relativize(path).toString().replace('\\', '/');
        }

        Path dir() {
            return path.getParent();
        }
    }

    private final class Ticket extends Source {
        Long id;
        String title;
        String status;
        String kind;
        String assignee;
        String gist;
        List<Long> blockedBy = List.of();
        Set<String> amendedBy = Set.of();
        String body;

        Ticket(Path path) {
            super(path);
        }

        boolean sendable() {
            return id != null && title != null && status != null && kind != null;
        }
    }

    private final class Chart {
        final Source map;
        final List<Ticket> tickets = new ArrayList<>();
        final Map<Path, Ticket> byPath = new HashMap<>();
        final List<Map<String, String>> warnings = new ArrayList<>();
        final Set<String> warned = new HashSet<>();
        String title;
        String body;
        List<Entry> history = List.of();

        Chart(Path map) {
            this.map = new Source(map);
        }

        /** The key of the chart's ticket that a link destination, relative to {@code dir}, names. */
        Optional<String> ticket(Path dir, String destination) {
            var file = destination.replaceFirst("[#?].*$", "");
            if (file.isEmpty() || SCHEME.matcher(file).find()) {
                return Optional.empty();
            }
            return Optional.ofNullable(byPath.get(dir.resolve(file).normalize())).map(t -> t.key);
        }

        void warn(Source source, String link) {
            if (warned.add(source.key + "\n" + link)) {
                warnings.add(Map.of("source", source.key, "link", link));
            }
        }
    }

    /**
     * {@code {source, map: {handle, path}, tickets: [{source, handle, renumbered, kind, status, path}],
     * warnings: [{source, link}]}}, tickets in id order.
     *
     * @param driver who drives the errands; required when there is one (exit 2)
     * @param title  the Map's title instead of the H1, or {@code null}
     * @throws ToolException not found (exit 3) without the map file; rejected (exit 5) with
     *                       {@code files: [{source, violations}]} when a file breaks a rule, nothing written then
     */
    public Map<String, Object> run(String mapFile, String driver, String title, boolean dryRun) {
        var mapPath = workingDirectory.resolve(mapFile).normalize();
        var mapText = files.read(mapPath).orElseThrow(() -> new ToolException(Problem.notFound("There is no map "
                + "file " + mapFile + ".")));
        var chart = new Chart(mapPath);
        readTickets(chart);
        if (driver == null && chart.tickets.stream().anyMatch(t -> "errand".equals(t.kind))) {
            throw ToolException.usage("The chart has wayfinder:task tickets; say who drives them with --driver "
                    + "agent|human.");
        }
        readMap(chart, mapText, title);
        var documents = documents(chart, driver);
        var checked = chart.title == null ? null : roadmap.importBatch(true, documents);
        refuseBroken(chart, checked);
        var written = dryRun ? checked : roadmap.importBatch(false, rebaseGists(chart, documents, checked.written()));
        refuseBroken(chart, written);
        return response(chart, written.written());
    }

    private List<Source> sources(Chart chart) {
        var all = new ArrayList<Source>();
        all.add(chart.map);
        all.addAll(chart.tickets);
        return all;
    }

    private void readTickets(Chart chart) {
        var dir = chart.map.dir().resolve("tickets");
        if (!files.isDirectory(dir)) {
            return;
        }
        var byId = new HashMap<Long, Ticket>();
        for (var path : files.list(dir).stream().filter(p -> p.getFileName().toString().endsWith(".md"))
                .filter(p -> !files.isDirectory(p)).sorted().toList()) {
            var ticket = new Ticket(path);
            chart.tickets.add(ticket);
            chart.byPath.put(path.normalize(), ticket);
            readTicket(ticket);
            if (ticket.id != null) {
                var other = byId.putIfAbsent(ticket.id, ticket);
                if (other != null) {
                    ticket.violations.add("id " + ticket.id + " is taken by " + other.key);
                }
            }
        }
        for (var ticket : chart.tickets) {
            var seen = new HashSet<Long>();
            for (var id : ticket.blockedBy) {
                if (!seen.add(id)) {
                    ticket.violations.add("blocked_by names " + id + " twice");
                } else if (id.equals(ticket.id)) {
                    ticket.violations.add("blocked_by names the ticket itself");
                } else if (!byId.containsKey(id)) {
                    ticket.violations.add("blocked_by names " + id + ", which is no ticket of the chart");
                }
            }
        }
        chart.tickets.sort(Comparator.comparing((Ticket t) -> t.id == null ? Long.MAX_VALUE : t.id)
                .thenComparing(t -> t.key));
        for (var ticket : chart.tickets) {
            ticket.amendedBy = ticket.body == null ? Set.of()
                    : TicketBody.amendedBy(ticket.body, link -> chart.ticket(ticket.dir(), link));
        }
    }

    private void readTicket(Ticket ticket) {
        Document document;
        try {
            document = codec.parse(read(ticket.path));
        } catch (DocumentFormatException e) {
            ticket.violations.add(e.getMessage());
            return;
        }
        var fm = document.frontmatter();
        ticket.id = number(ticket, "id", fm.get("id"));
        if (fm.get("id") == null) {
            ticket.violations.add("has no id");
        }
        var name = FILE.matcher(ticket.path.getFileName().toString());
        if (!name.matches()) {
            ticket.violations.add("the file name is not NNN-slug.md");
        } else if (ticket.id != null && Long.parseLong(name.group(1)) != ticket.id) {
            ticket.violations.add("the file name says " + Long.parseLong(name.group(1)) + ", its id " + ticket.id);
        }
        if (fm.get("title") instanceof String t && !t.isBlank()) {
            ticket.title = t.strip();
        } else {
            ticket.violations.add("has no title");
        }
        boolean resolution = TicketBody.hasResolution(document.body());
        var status = fm.get("status");
        if (status == null) {
            ticket.violations.add("has no status");
        } else if ("closed".equals(status)) {
            ticket.status = "resolved";
            if (!resolution) {
                ticket.violations.add("is closed without a ## Resolution");
            }
        } else if ("open".equals(status)) {
            ticket.status = "open";
            if (resolution) {
                ticket.violations.add("is open but has a ## Resolution");
            }
        } else {
            ticket.violations.add("status " + status + " is neither open nor closed");
        }
        labels(ticket, fm.get("labels"));
        if (fm.get("assignee") instanceof String a && !a.isBlank()) {
            ticket.assignee = a.strip();
        } else if (fm.get("assignee") != null) {
            ticket.assignee = String.valueOf(fm.get("assignee"));
        }
        if (fm.get("blocked_by") instanceof List<?> list) {
            var ids = new ArrayList<Long>();
            list.forEach(v -> Optional.ofNullable(number(ticket, "blocked_by", v)).ifPresent(ids::add));
            ticket.blockedBy = ids;
        } else if (fm.get("blocked_by") != null) {
            ticket.violations.add("blocked_by is no list of ids");
        }
        ticket.body = document.body();
    }

    private static void labels(Ticket ticket, Object labels) {
        var list = labels instanceof List<?> l ? l : labels == null ? List.of() : List.of(labels);
        for (var label : list) {
            var m = LABEL.matcher(String.valueOf(label));
            if (m.matches() && ticket.kind == null) {
                ticket.kind = "task".equals(m.group(1)) ? "errand" : m.group(1);
            } else {
                ticket.violations.add("label " + label + " is unknown; a ticket has one wayfinder:<research|"
                        + "prototype|grilling|task>");
            }
        }
        if (ticket.kind == null && list.isEmpty()) {
            ticket.violations.add("has no wayfinder:<research|prototype|grilling|task> label");
        }
    }

    private static Long number(Source source, String field, Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        if (value instanceof String s && s.strip().matches("\\d+")) {
            return Long.parseLong(s.strip());
        }
        if (value != null) {
            source.violations.add(field + " " + value + " is no number");
        }
        return null;
    }

    private void readMap(Chart chart, String text, String title) {
        Document document;
        try {
            document = codec.parse(text.replace("\r\n", "\n"));
        } catch (DocumentFormatException e) {
            chart.map.violations.add(e.getMessage());
            return;
        }
        var fm = document.frontmatter();
        if (!List.of("wayfinder:map").equals(fm.get("labels"))) {
            chart.map.violations.add("its labels are " + fm.get("labels") + ", not [wayfinder:map]");
        }
        if ("closed".equals(fm.get("status"))) {
            chart.map.violations.add("is closed; a Map is imported active");
        } else if (!"open".equals(fm.get("status"))) {
            chart.map.violations.add("status " + fm.get("status") + " is not open");
        }
        var body = MapBody.parse(document.body());
        chart.title = title != null ? title : body.title();
        if (chart.title == null) {
            chart.map.violations.add("has no H1, and no --title was given");
            return;
        }
        var dated = new ArrayList<MapBody.DatedNote>();
        var notes = new ArrayList<String>();
        body.section(NOTES).map(MapBody.Section::text).filter(s -> !s.isEmpty()).ifPresent(notes::add);
        for (var note : body.notes()) {
            MapBody.dated(note).ifPresentOrElse(dated::add, () -> notes.add(note));
        }
        var decisions = Decisions.parse(body.section(DECISIONS).map(MapBody.Section::text).orElse(""),
                link -> chart.ticket(chart.map.dir(), link));
        if (!decisions.leftover().isEmpty()) {
            notes.add(decisions.leftover());
        }
        for (var ticket : chart.tickets) {
            var gist = decisions.gists().get(ticket.key);
            if ("resolved".equals(ticket.status) && gist == null) {
                ticket.violations.add("is closed but has no line in the map's Decisions so far");
            } else if (gist != null && !"resolved".equals(ticket.status)) {
                ticket.violations.add("has a line in the map's Decisions so far but is not closed");
            } else if (decisions.twice().contains(ticket.key)) {
                ticket.violations.add("has more than one line in the map's Decisions so far");
            }
            ticket.gist = gist == null ? null : adrLinks(chart, chart.map, gist);
        }
        body = body.without(DECISIONS).with(NOTES, String.join("\n\n", notes));
        for (var section : MapBody.SECTIONS) {
            if (body.section(section).isEmpty()) {
                body = body.with(section, "");
            }
        }
        chart.body = adrLinks(chart, chart.map, body.format(chart.title));
        var history = new ArrayList<Entry>();
        dated.stream().sorted(Comparator.comparing(MapBody.DatedNote::date))
                .forEach(n -> history.add(new Entry(n.date(), adrLinks(chart, chart.map, n.text()))));
        history.add(new Entry(now, "imported from " + chart.map.key));
        chart.history = history;
    }

    private List<Imported> documents(Chart chart, String driver) {
        var out = new ArrayList<Imported>();
        if (chart.title == null) {
            return out;
        }
        out.add(new Imported(chart.map.key, chart.map.key, "map", null, chart.title, "active", Map.of(), List.of(),
                chart.body, chart.history));
        var sent = new HashMap<Long, Ticket>();
        chart.tickets.stream().filter(Ticket::sendable).forEach(t -> sent.putIfAbsent(t.id, t));
        var amends = new HashMap<String, List<Ref>>();
        for (var ticket : chart.tickets) {
            for (var key : ticket.amendedBy) {
                amends.computeIfAbsent(key, k -> new ArrayList<>()).add(new Ref("amends", ticket.key));
            }
        }
        var keys = new HashSet<String>();
        sent.values().forEach(t -> keys.add(t.key));
        for (var ticket : chart.tickets) {
            if (sent.get(ticket.id) != ticket) {
                continue;
            }
            var refs = new ArrayList<Ref>();
            refs.add(new Ref("part-of", chart.map.key));
            new LinkedHashSet<>(ticket.blockedBy).stream().map(sent::get).filter(t -> t != null && t != ticket)
                    .forEach(t -> refs.add(new Ref("depends-on", t.key)));
            amends.getOrDefault(ticket.key, List.of()).stream().filter(r -> keys.contains(r.key())).forEach(refs::add);
            var fields = new LinkedHashMap<String, Object>();
            fields.put("kind", ticket.kind);
            if ("errand".equals(ticket.kind)) {
                fields.put("driver", driver);
            }
            if (ticket.gist != null) {
                fields.put("gist", ticket.gist);
            }
            var imported = "imported from " + ticket.key + (ticket.assignee == null ? ""
                    : ", assignee: " + ticket.assignee);
            out.add(new Imported(ticket.key, ticket.key, "ticket", "TICKET-%04d".formatted(ticket.id), ticket.title,
                    ticket.status, fields, refs, adrLinks(chart, ticket, TicketBody.withTitle(ticket.body,
                    ticket.title)), List.of(new Entry(now, imported))));
        }
        return out;
    }

    /**
     * The gists rebased from the map to the Map's new file, links to the chart's files following them; the store
     * keeps a gist as written, and the Map's Decisions so far shows it from there.
     */
    private List<Imported> rebaseGists(Chart chart, List<Imported> documents, List<Written> written) {
        var moved = new HashMap<Path, Path>();
        var paths = new HashMap<String, Path>();
        for (var w : written) {
            var path = workspace.resolve(w.path()).normalize();
            paths.put(w.key(), path);
            moved.put(workingDirectory.resolve(w.key()).normalize(), path);
        }
        var mapDir = paths.get(chart.map.key).getParent();
        return documents.stream().map(d -> d.fields().get("gist") instanceof String gist
                ? new Imported(d.key(), d.source(), d.type(), d.handle(), d.title(), d.status(),
                        withGist(d.fields(), RelativeLinks.relocate(gist, chart.map.dir(), mapDir, moved)),
                        d.refs(), d.body(), d.history())
                : d).toList();
    }

    private static Map<String, Object> withGist(Map<String, Object> fields, String gist) {
        var out = new LinkedHashMap<>(fields);
        out.put("gist", gist);
        return out;
    }

    /**
     * Each dangling link into a directory {@code adr} whose file starts with {@code NNNN-} or {@code ADR-NNNN-}
     * pointed at the ADR {@code ADR-NNNN} of the doc store; without that ADR it stays and is a warning.
     */
    private String adrLinks(Chart chart, Source source, String text) {
        return RelativeLinks.rewrite(text, destination -> {
            int cut = destination.replaceFirst("[#?].*$", "").length();
            var file = destination.substring(0, cut);
            if (file.isEmpty() || file.startsWith("/") || file.startsWith("<") || SCHEME.matcher(file).find()) {
                return destination;
            }
            var target = source.dir().resolve(file).normalize();
            var name = ADR.matcher(target.getFileName().toString());
            if (target.getParent() == null || !"adr".equals(target.getParent().getFileName().toString())
                    || !name.matches() || files.read(target).isPresent()) {
                return destination;
            }
            var adr = adrs.path("ADR-" + name.group(1));
            if (adr.isEmpty()) {
                chart.warn(source, destination);
                return destination;
            }
            return source.dir().relativize(workspace.resolve(adr.get()).normalize()).toString().replace('\\', '/')
                    + destination.substring(cut);
        });
    }

    private String read(Path path) {
        return files.read(path).orElse("").replace("\r\n", "\n");
    }

    /**
     * Refuses the chart when a file breaks a rule; the store's violations of a {@code batch} count for the files
     * without violations of their own, which they may only repeat.
     */
    private void refuseBroken(Chart chart, Roadmap.Batch batch) {
        if (batch != null) {
            for (var source : sources(chart)) {
                if (source.violations.isEmpty()) {
                    source.violations.addAll(batch.violations().getOrDefault(source.key, List.of()));
                }
            }
        }
        var views = new ArrayList<Object>();
        var lines = new ArrayList<String>();
        for (var source : sources(chart)) {
            if (!source.violations.isEmpty()) {
                var view = new LinkedHashMap<String, Object>();
                view.put("source", source.key);
                view.put("violations", List.copyOf(source.violations));
                views.add(view);
                lines.add(source.key + ": " + String.join("; ", source.violations));
            }
        }
        if (!views.isEmpty()) {
            throw new ToolException(Problem.rejected(views.size() + " files break the rules: "
                    + String.join(" | ", lines) + ". Nothing was written.").with("files", views));
        }
    }

    private Map<String, Object> response(Chart chart, List<Written> written) {
        var byKey = new HashMap<String, Written>();
        written.forEach(w -> byKey.put(w.key(), w));
        var out = new LinkedHashMap<String, Object>();
        out.put("source", chart.map.key);
        var map = byKey.get(chart.map.key);
        var mapView = new LinkedHashMap<String, Object>();
        mapView.put("handle", map.handle());
        mapView.put("path", map.path());
        out.put("map", mapView);
        var tickets = new ArrayList<Object>();
        for (var ticket : chart.tickets) {
            var w = byKey.get(ticket.key);
            var view = new LinkedHashMap<String, Object>();
            view.put("source", ticket.key);
            view.put("handle", w.handle());
            view.put("renumbered", w.renumbered());
            view.put("kind", ticket.kind);
            view.put("status", ticket.status);
            view.put("path", w.path());
            tickets.add(view);
        }
        out.put("tickets", tickets);
        out.put("warnings", chart.warnings);
        return out;
    }
}
