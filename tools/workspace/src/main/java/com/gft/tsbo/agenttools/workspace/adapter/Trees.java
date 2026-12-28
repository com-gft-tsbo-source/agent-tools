package com.gft.tsbo.agenttools.workspace.adapter;

import com.gft.tsbo.agenttools.workspace.domain.Created;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reading the plain JSON trees the called Tools answer with. */
public final class Trees {

    private Trees() {
    }

    public static Created created(Object answer) {
        var tree = (Map<?, ?>) answer;
        return new Created(text(tree, "handle"), text(tree, "type"), text(tree, "title"), text(tree, "path"));
    }

    public static List<Map<?, ?>> maps(Object value) {
        var maps = new ArrayList<Map<?, ?>>();
        if (value instanceof List<?> list) {
            list.forEach(item -> maps.add((Map<?, ?>) item));
        }
        return maps;
    }

    public static String text(Map<?, ?> tree, String key) {
        return tree.get(key) == null ? null : String.valueOf(tree.get(key));
    }
}
