package com.coffeehub.util;

import com.coffeehub.model.PermissionItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

public final class PermissionItemUtils {

    private PermissionItemUtils() {
    }

    public static SortedSet<String> withItems(Collection<String> codes, Collection<PermissionItem> rows) {
        Map<String, List<String>> itemCodesByPermission = new HashMap<>();
        for (PermissionItem row : rows) {
            itemCodesByPermission.computeIfAbsent(row.getPermission().getCode(), code -> new ArrayList<>())
                    .add(row.getItem().getCode());
        }
        SortedSet<String> found = new TreeSet<>();
        Deque<String> waiting = new ArrayDeque<>(codes);
        while (!waiting.isEmpty()) {
            String code = waiting.pop();
            // add() is false for a code we already had, so this ends even if the data ever contains a circle.
            if (found.add(code)) {
                waiting.addAll(itemCodesByPermission.getOrDefault(code, List.of()));
            }
        }
        return found;
    }
}
