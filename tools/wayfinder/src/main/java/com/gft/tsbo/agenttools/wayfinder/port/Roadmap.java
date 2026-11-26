package com.gft.tsbo.agenttools.wayfinder.port;

import java.util.List;
import java.util.Map;

/** The roadmap store, written only by its owner: a batch of Maps and tickets with a past, all or none. */
public interface Roadmap {

    /** A Map or ticket as the import gives it; refs and History as {@link Ref} and {@link Entry}. */
    record Imported(String key, String source, String type, String handle, String title, String status,
                    Map<String, Object> fields, List<Ref> refs, String body, List<Entry> history) {
    }

    /** A ref to another Document of the batch, by its key. */
    record Ref(String rel, String key) {
    }

    /** A History entry: an instant or a date, and its text. */
    record Entry(String at, String text) {
    }

    /** What a Document became; {@code renumbered} is the wished Handle when another was taken, else empty. */
    record Written(String key, String handle, String renumbered, String path) {
    }

    /** The written Documents in the order given, or the violations by key when the store refused the batch. */
    record Batch(List<Written> written, Map<String, List<String>> violations) {
    }

    /** Checks the batch and, unless {@code dryRun}, writes it; a refused batch writes nothing. */
    Batch importBatch(boolean dryRun, List<Imported> documents);
}
