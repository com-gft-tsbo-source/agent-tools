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
 * {@code at-wayfinder import} (Detailing the roadmap import items 5 to 12, Detailing at-wayfinder import, Detailing
 * the scratch import): reads a map and the tickets beside it in one {@link Dialect}, maps them to Maps and tickets and
 * writes them through the roadmap store's import, all or none. Links in bodies and History follow through the import;
 * this use case points dangling ADR links at the doc store and rebases the gists and reasons, which the store keeps
 * as written.
 */
public final class ImportChart {

    private static final Pattern ADR = Pattern.compile("^(?:ADR-)?(\\d{4})-.+");
    private static final Pattern SCHEME = Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:");
    private static final String DECISIONS = "Decisions so far";
    private static final String NOTES = "Notes";
    private static final String OUT_OF_SCOPE = "Out of scope";

    private final TextFiles files;
    private final DocumentCodec codec;
    private final Dialect dialect;
    private final Roadmap roadmap;
    private final Adrs adrs;
    private final Path workspace;
    private final Path workingDirectory;
    private final String now;

    /**
     * @param workspace        the Workspace root, which the roadmap store's paths are relative to
     * @param workingDirectory what the map file is relative to
     * @param now              the import time, for the History entries naming the source
     */
    public ImportChart(TextFiles files, DocumentCodec codec, Dialect dialect, Roadmap roadmap, Adrs adrs,
            Path workspace, Path workingDirectory, String now) {
        this.files = files;
        this.codec = codec;
        this.dialect = dialect;
        this.roadmap = roadmap;
        this.adrs = adrs;
        this.workspace = workspace;
        this.workingDirectory = workingDirectory;
        this.now = now;
    }

    /**
     * A file of the chart: where it is, and what is wrong with it. Its key, which every response, message and History
     * line names it by, is relative to the Workspace root when the file lies in it, else absolute, so a stored History
     * line does not depend on where the caller stood.
     */
    private class Source {
        final Path path;
        final String key;
        final List<String> violations = new ArrayList<>();

        Source(Path path) {
            this.path = path;
            var file = path.toAbsolutePath().normalize();
            var root = workspace.toAbsolutePath().normalize();
            this.key = (file.startsWith(root) ? root.relativize(file) : file).toString().replace('\\', '/');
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
        String remark;
        String gist;
        String reason;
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
            throw ToolException.usage("The chart has task tickets; say who drives them with --driver agent|human.");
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
        var dir = chart.map.dir().resolve(dialect.tickets());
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
                    ticket.violations.add(dialect.number() + " " + ticket.id + " is taken by " + other.key);
                }
            }
        }
        var blockedBy = dialect.blockedBy();
        for (var ticket : chart.tickets) {
            var seen = new HashSet<Long>();
            for (var id : ticket.blockedBy) {
                if (!seen.add(id)) {
                    ticket.violations.add(blockedBy + " names " + id + " twice");
                } else if (id.equals(ticket.id)) {
                    ticket.violations.add(blockedBy + " names the ticket itself");
                } else if (!byId.containsKey(id)) {
                    ticket.violations.add(blockedBy + " names " + id + ", which is no ticket of the chart");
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
        var read = dialect.ticket(ticket.path.getFileName().toString(), read(ticket.path));
        ticket.violations.addAll(read.violations());
        ticket.id = read.number();
        ticket.title = read.title();
        ticket.status = read.status();
        ticket.kind = read.kind();
        ticket.remark = read.remark();
        ticket.blockedBy = read.blockedBy();
        ticket.body = read.body();
    }

    private void readMap(Chart chart, String text, String title) {
        Document document;
        try {
            document = codec.parse(text.replace("\r\n", "\n"));
        } catch (DocumentFormatException e) {
            chart.map.violations.add(e.getMessage());
            return;
        }
        chart.map.violations.addAll(dialect.map(document.frontmatter()));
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
                ticket.violations.add("is resolved but has no line in the map's Decisions so far");
            } else if (gist != null && !"resolved".equals(ticket.status)) {
                ticket.violations.add("has a line in the map's Decisions so far but is not resolved");
            } else if (decisions.twice().contains(ticket.key)) {
                ticket.violations.add("has more than one line in the map's Decisions so far");
            }
            ticket.gist = gist == null ? null : adrLinks(chart, chart.map, gist);
        }
        if (dialect.rulesOut()) {
            body = reasons(chart, body);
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

    /**
     * Each ruled-out ticket's {@code reason}: its line in the map's Out of scope, shaped like a Decisions line
     * (Detailing the scratch import item 12). The body without the ticket lines, which the roadmap store generates
     * from the reasons; the section's other lines stay as written (Ruled-out lines in the scratch import).
     */
    private MapBody reasons(Chart chart, MapBody body) {
        var section = body.section(OUT_OF_SCOPE).map(MapBody.Section::text);
        var lines = Decisions.parse(section.orElse(""), link -> chart.ticket(chart.map.dir(), link));
        for (var ticket : chart.tickets) {
            var reason = lines.gists().get(ticket.key);
            if ("out-of-scope".equals(ticket.status) && reason == null) {
                ticket.violations.add("is out of scope but has no line in the map's Out of scope");
            } else if (reason != null && !"out-of-scope".equals(ticket.status)) {
                ticket.violations.add("has a line in the map's Out of scope but is not out of scope");
            } else if (lines.twice().contains(ticket.key)) {
                ticket.violations.add("has more than one line in the map's Out of scope");
            }
            ticket.reason = reason == null ? null : adrLinks(chart, chart.map, reason);
        }
        return section.isEmpty() ? body : body.with(OUT_OF_SCOPE,
                Decisions.without(section.get(), link -> chart.ticket(chart.map.dir(), link)));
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
            if (ticket.reason != null) {
                fields.put("reason", ticket.reason);
            }
            var imported = "imported from " + ticket.key + (ticket.remark == null ? "" : ", " + ticket.remark);
            out.add(new Imported(ticket.key, ticket.key, "ticket", "TICKET-%04d".formatted(ticket.id), ticket.title,
                    ticket.status, fields, refs, adrLinks(chart, ticket, TicketBody.withTitle(ticket.body,
                    ticket.title)), List.of(new Entry(now, imported))));
        }
        return out;
    }

    /**
     * The gists and reasons rebased from the map to the Map's new file, links to the chart's files following them;
     * the store keeps them as written, and the Map's show lists them from there.
     */
    private List<Imported> rebaseGists(Chart chart, List<Imported> documents, List<Written> written) {
        var sources = new HashMap<String, Path>();
        sources(chart).forEach(s -> sources.put(s.key, s.path));
        var moved = new HashMap<Path, Path>();
        var paths = new HashMap<String, Path>();
        for (var w : written) {
            var path = workspace.resolve(w.path()).normalize();
            paths.put(w.key(), path);
            moved.put(sources.get(w.key()), path);
        }
        var mapDir = paths.get(chart.map.key).getParent();
        return documents.stream().map(d -> {
            var fields = new LinkedHashMap<>(d.fields());
            for (var field : List.of("gist", "reason")) {
                if (fields.get(field) instanceof String text) {
                    fields.put(field, RelativeLinks.relocate(text, chart.map.dir(), mapDir, moved));
                }
            }
            return new Imported(d.key(), d.source(), d.type(), d.handle(), d.title(), d.status(), fields, d.refs(),
                    d.body(), d.history());
        }).toList();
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
