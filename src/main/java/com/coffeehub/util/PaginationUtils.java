package com.coffeehub.util;

import com.coffeehub.dto.PageResponse;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * Helpers for the {@code ?page=&size=&sort=} parameters of list endpoints (CLAUDE.md, API conventions).
 *
 * <p>Pages start at 0. Reject bad values (negative page, size over the maximum) at the edge with Bean Validation;
 * these helpers only fill in defaults and do the arithmetic.
 *
 * <pre>{@code
 * int page = PaginationUtils.pageOrDefault(filter.page());
 * int size = PaginationUtils.sizeOrDefault(filter.size());
 * query.setFirstResult(Math.toIntExact(PaginationUtils.offset(page, size)));
 * query.setMaxResults(size);
 * return PaginationUtils.toPageResponse(rows, page, size, total);
 *
 * SortParam sort = PaginationUtils.parseSort("createdAt,desc");   // field "createdAt", descending
 * PaginationUtils.parseSort("email").descending();               // false (no direction means ascending)
 * }</pre>
 */
public final class PaginationUtils {

    /** The first page. */
    public static final int DEFAULT_PAGE = 0;

    /** Rows per page when the client sends no size (feature 2 contract; check your feature's contract). */
    public static final int DEFAULT_SIZE = 20;

    /** Most rows per page a client may ask for (feature 2 contract; check your feature's contract). */
    public static final int MAX_SIZE = 100;

    private static final String SEPARATOR = ",";
    private static final String DESCENDING = "desc";

    private PaginationUtils() {
    }

    /**
     * One parsed {@code sort} parameter.
     *
     * @param field      the sort key as the client sent it (e.g. {@code fullName}); map it through a whitelist enum
     *                   before it reaches a query
     * @param descending {@code true} only for an explicit {@code ,desc}
     */
    public record SortParam(String field, boolean descending) {
    }

    /** The page number, or {@link #DEFAULT_PAGE} when the client sent none. */
    public static int pageOrDefault(Integer page) {
        return page == null ? DEFAULT_PAGE : page;
    }

    /** The page size, or {@link #DEFAULT_SIZE} when the client sent none. */
    public static int sizeOrDefault(Integer size) {
        return size == null ? DEFAULT_SIZE : size;
    }

    /**
     * How many rows to skip for this page. Returns {@code long} because {@code page * size} can overflow an
     * {@code int} for very large page numbers.
     */
    public static long offset(int page, int size) {
        return (long) page * size;
    }

    /**
     * Number of pages needed for {@code totalElements} rows: 0 rows is 0 pages, 41 rows of 20 is 3 pages.
     *
     * @throws IllegalArgumentException when {@code size} is less than 1
     */
    public static int totalPages(long totalElements, int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Page size must be at least 1.");
        }
        return Math.toIntExact((totalElements + size - 1) / size);
    }

    /** Builds the API's page body from one page of rows and the total row count. */
    public static <T> PageResponse<T> toPageResponse(List<T> content, int page, int size, long totalElements) {
        return new PageResponse<>(content, page, size, totalElements, totalPages(totalElements, size));
    }

    /**
     * Splits {@code field} or {@code field,asc|desc} into its parts. Validate the format first (for example with a
     * {@code @Pattern} on the filter record); this method does not check that the field exists.
     *
     * @param sort a validated, non-null sort parameter
     */
    public static SortParam parseSort(String sort) {
        int separatorIndex = sort.indexOf(SEPARATOR);
        if (separatorIndex < 0) {
            return new SortParam(sort, false);
        }
        String field = sort.substring(0, separatorIndex);
        String direction = sort.substring(separatorIndex + SEPARATOR.length());
        return new SortParam(field, DESCENDING.equals(direction));
    }

    /**
     * The page size limited to 1..{@link #MAX_SIZE}, or the default when none was sent. For internal callers; an
     * API request with a bad size should get a 400 from validation instead.
     */
    public static int normalizeSize(Integer size) {
        return Math.clamp(sizeOrDefault(size), 1, MAX_SIZE);
    }

    /** {@code true} when there is a page after this one. */
    public static boolean hasNextPage(int page, int totalPages) {
        return page + 1 < totalPages;
    }

    /** {@code true} when there is a page before this one. */
    public static boolean hasPreviousPage(int page) {
        return page > 0;
    }

    /** {@code true} when this is the last page (or there are no pages). */
    public static boolean isLastPage(int page, int totalPages) {
        return page >= totalPages - 1;
    }

    /** A page with no rows, e.g. when a filter can match nothing and the query can be skipped. */
    public static <T> PageResponse<T> emptyPage(int page, int size) {
        return new PageResponse<>(List.of(), page, size, 0, 0);
    }

    /**
     * One page of a list that is already in memory. Only for short lists; for database rows page in the query
     * instead.
     */
    public static <T> PageResponse<T> paginate(List<T> allItems, int page, int size) {
        List<T> items = CollectionUtils.nullToEmpty(allItems);
        int from = (int) Math.min(offset(page, size), items.size());
        int to = Math.min(from + size, items.size());
        return toPageResponse(List.copyOf(items.subList(from, to)), page, size, items.size());
    }

    /** The same page with each row converted, e.g. rows to response records. */
    public static <A, B> PageResponse<B> map(PageResponse<A> page, Function<A, B> mapper) {
        return new PageResponse<>(CollectionUtils.map(page.getContent(), mapper), page.getPage(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** A Spring Data page request without sorting, for repository methods that take a {@code Pageable}. */
    public static PageRequest toPageRequest(int page, int size) {
        return PageRequest.of(page, size);
    }

    /**
     * A Spring Data page request sorted by one property.
     *
     * @param entityProperty an entity field name that <b>you</b> chose from a whitelist (for example through a sort
     *                       enum), never the raw text from the client
     */
    public static PageRequest toPageRequest(int page, int size, String entityProperty, boolean descending) {
        Sort.Direction direction = descending ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, size, Sort.by(direction, entityProperty));
    }
}
