package com.coffeehub.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Null-safe helpers for {@link List}, {@link Set} and {@link Map}. Results keep the input order.
 *
 * <p>Careful when importing: Spring has its own {@code org.springframework.util.CollectionUtils}. This class is
 * {@code com.coffeehub.util.CollectionUtils}.
 *
 * <pre>{@code
 * List<Long> ids = CollectionUtils.map(branches, Branch::getId);
 * Map<Long, Branch> branchesById = CollectionUtils.indexBy(branches, Branch::getId);
 * Set<Long> toAdd = CollectionUtils.difference(requestedBranchIds, currentBranchIds);
 * List<List<Long>> batches = CollectionUtils.chunk(ids, 500);   // e.g. for large "in (...)" queries
 * }</pre>
 */
public final class CollectionUtils {

    private CollectionUtils() {
    }

    /** {@code true} when the collection is {@code null} or has no items. */
    public static boolean isEmpty(Collection<?> collection) {
        return collection == null || collection.isEmpty();
    }

    /** {@code true} when the map is {@code null} or has no entries. */
    public static boolean isEmpty(Map<?, ?> map) {
        return map == null || map.isEmpty();
    }

    /** {@code true} when the collection has at least one item. */
    public static boolean isNotEmpty(Collection<?> collection) {
        return !isEmpty(collection);
    }

    /** Returns the list, or an empty (read-only) list when it is {@code null}. */
    public static <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    /** Returns the set, or an empty (read-only) set when it is {@code null}. */
    public static <T> Set<T> nullToEmpty(Set<T> set) {
        return set == null ? Set.of() : set;
    }

    /** The first item, or empty when the list is {@code null} or empty. */
    public static <T> Optional<T> first(List<T> list) {
        return isEmpty(list) ? Optional.empty() : Optional.ofNullable(list.get(0));
    }

    /** Converts every item, e.g. entities to ids. A {@code null} input gives an empty list. */
    public static <T, R> List<R> map(Collection<T> items, Function<T, R> mapper) {
        if (items == null) {
            return List.of();
        }
        return items.stream().map(mapper).toList();
    }

    /** Converts every item and drops duplicates. A {@code null} input gives an empty set. */
    public static <T, R> Set<R> mapToSet(Collection<T> items, Function<T, R> mapper) {
        Set<R> result = new LinkedHashSet<>();
        if (items == null) {
            return result;
        }
        for (T item : items) {
            result.add(mapper.apply(item));
        }
        return result;
    }

    /**
     * Builds a lookup map from a key to its item, e.g. branch id to branch.
     *
     * @throws IllegalStateException when two items have the same key (usually a bug in the data or the query)
     */
    public static <K, V> Map<K, V> indexBy(Collection<V> items, Function<V, K> keyOf) {
        Map<K, V> result = new LinkedHashMap<>();
        if (items == null) {
            return result;
        }
        for (V item : items) {
            V previous = result.putIfAbsent(keyOf.apply(item), item);
            if (previous != null) {
                // the key itself is not in the message: it could be personal data such as an email
                throw new IllegalStateException("Two items have the same key in indexBy.");
            }
        }
        return result;
    }

    /** Groups items by a key, e.g. branch links by employee id. Each group keeps the input order. */
    public static <K, V> Map<K, List<V>> groupBy(Collection<V> items, Function<V, K> keyOf) {
        if (items == null) {
            return new LinkedHashMap<>();
        }
        return items.stream().collect(Collectors.groupingBy(keyOf, LinkedHashMap::new, Collectors.toList()));
    }

    /** Items in {@code source} that are not in {@code toRemove}, e.g. the branch ids to add when editing. */
    public static <T> Set<T> difference(Collection<T> source, Collection<T> toRemove) {
        Set<T> result = new LinkedHashSet<>();
        if (source != null) {
            result.addAll(source);
        }
        if (toRemove != null) {
            result.removeAll(toRemove);
        }
        return result;
    }

    /**
     * Splits a list into parts of at most {@code size} items; the last part may be smaller.
     *
     * @throws IllegalArgumentException when {@code size} is less than 1
     */
    public static <T> List<List<T>> chunk(List<T> list, int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Chunk size must be at least 1.");
        }
        List<List<T>> chunks = new ArrayList<>();
        List<T> items = nullToEmpty(list);
        for (int start = 0; start < items.size(); start += size) {
            int end = Math.min(start + size, items.size());
            chunks.add(List.copyOf(items.subList(start, end)));
        }
        return chunks;
    }

    /** Number of items; {@code null} gives 0. */
    public static int size(Collection<?> collection) {
        return collection == null ? 0 : collection.size();
    }

    /** Returns the map, or an empty (read-only) map when it is {@code null}. */
    public static <K, V> Map<K, V> nullToEmpty(Map<K, V> map) {
        return map == null ? Map.of() : map;
    }

    /** The last item, or empty when the list is {@code null} or empty. */
    public static <T> Optional<T> last(List<T> list) {
        return isEmpty(list) ? Optional.empty() : Optional.ofNullable(list.get(list.size() - 1));
    }

    /** The items that pass the test, in order. */
    public static <T> List<T> filter(Collection<T> items, Predicate<T> test) {
        if (items == null) {
            return List.of();
        }
        return items.stream().filter(test).toList();
    }

    /** The first item that passes the test. */
    public static <T> Optional<T> findFirst(Collection<T> items, Predicate<T> test) {
        if (items == null) {
            return Optional.empty();
        }
        return items.stream().filter(test).findFirst();
    }

    /** {@code true} when at least one item of {@code candidates} is in {@code items}. */
    public static boolean containsAny(Collection<?> items, Collection<?> candidates) {
        if (isEmpty(items) || isEmpty(candidates)) {
            return false;
        }
        for (Object candidate : candidates) {
            if (items.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    /** The items without duplicates, keeping the first of each in order. */
    public static <T> List<T> distinct(Collection<T> items) {
        if (items == null) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(items));
    }

    /** Keeps the first item for each key, e.g. one employee per email. */
    public static <T, K> List<T> distinctBy(Collection<T> items, Function<T, K> keyOf) {
        List<T> result = new ArrayList<>();
        if (items == null) {
            return result;
        }
        Set<K> seenKeys = new HashSet<>();
        for (T item : items) {
            if (seenKeys.add(keyOf.apply(item))) {
                result.add(item);
            }
        }
        return result;
    }

    /** Items that are in both collections. */
    public static <T> Set<T> intersection(Collection<T> first, Collection<T> second) {
        Set<T> result = new LinkedHashSet<>();
        if (first == null || second == null) {
            return result;
        }
        result.addAll(first);
        result.retainAll(second);
        return result;
    }

    /** Items that are in either collection, without duplicates. */
    public static <T> Set<T> union(Collection<T> first, Collection<T> second) {
        Set<T> result = new LinkedHashSet<>();
        if (first != null) {
            result.addAll(first);
        }
        if (second != null) {
            result.addAll(second);
        }
        return result;
    }

    /** {@code true} when some item appears more than once. */
    public static boolean hasDuplicates(Collection<?> items) {
        return items != null && new HashSet<>(items).size() != items.size();
    }

    /** The items that appear more than once. */
    public static <T> Set<T> findDuplicates(Collection<T> items) {
        Set<T> duplicates = new LinkedHashSet<>();
        if (items == null) {
            return duplicates;
        }
        Set<T> seen = new HashSet<>();
        for (T item : items) {
            if (!seen.add(item)) {
                duplicates.add(item);
            }
        }
        return duplicates;
    }

    /** A new list sorted by a key (smallest first); items with a {@code null} key go last. */
    public static <T, U extends Comparable<? super U>> List<T> sortedBy(Collection<T> items, Function<T, U> keyOf) {
        if (items == null) {
            return List.of();
        }
        Comparator<T> byKey = Comparator.comparing(keyOf, Comparator.nullsLast(Comparator.naturalOrder()));
        return items.stream().sorted(byKey).toList();
    }

    /** Splits items into two lists: {@code true} for the ones that pass the test, {@code false} for the rest. */
    public static <T> Map<Boolean, List<T>> partition(Collection<T> items, Predicate<T> test) {
        if (items == null) {
            return Map.of(true, List.of(), false, List.of());
        }
        return items.stream().collect(Collectors.partitioningBy(test));
    }

    /** How many items have each key, e.g. employees per role. */
    public static <T, K> Map<K, Long> countBy(Collection<T> items, Function<T, K> keyOf) {
        if (items == null) {
            return new LinkedHashMap<>();
        }
        return items.stream().collect(Collectors.groupingBy(keyOf, LinkedHashMap::new, Collectors.counting()));
    }

    /** All items of all inner lists in one list: {@code [[1, 2], [3]]} gives {@code [1, 2, 3]}. */
    public static <T> List<T> flatten(Collection<? extends Collection<T>> lists) {
        List<T> result = new ArrayList<>();
        if (lists == null) {
            return result;
        }
        for (Collection<T> list : lists) {
            if (list != null) {
                result.addAll(list);
            }
        }
        return result;
    }
}
