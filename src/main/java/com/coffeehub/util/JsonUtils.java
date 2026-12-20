package com.coffeehub.util;

import java.util.List;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converts objects to and from JSON text outside HTTP: a JSON column, a cache value, test data.
 *
 * <p>Controllers do not need this: Spring converts request and response bodies with its own mapper. This class
 * uses the same strict number rules as {@code application.properties} ({@code "12"} or {@code 12.5} is not read
 * as a whole number).
 *
 * <p>Jackson 3 (package {@code tools.jackson}) throws the unchecked {@link JacksonException}; let it reach
 * {@code GlobalExceptionHandler} unless you can really handle it. Never log the JSON of an object that holds a
 * password or personal data.
 *
 * <pre>{@code
 * String json = JsonUtils.toJson(branchSummary);
 * BranchSummary branch = JsonUtils.fromJson(json, BranchSummary.class);
 * List<BranchSummary> branches = JsonUtils.fromJson(listJson, new TypeReference<List<BranchSummary>>() { });
 * }</pre>
 */
public final class JsonUtils {

    /** One shared mapper: it is thread-safe once built, and building one is slow. */
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .build();

    private JsonUtils() {
    }

    /** The object as JSON text. */
    public static String toJson(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /** Reads JSON text into a simple type, e.g. {@code BranchSummary.class}. */
    public static <T> T fromJson(String json, Class<T> type) {
        return MAPPER.readValue(json, type);
    }

    /** Reads JSON text into a generic type, e.g. {@code new TypeReference<List<BranchSummary>>() { }}. */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        return MAPPER.readValue(json, type);
    }

    /** {@code true} when the text is valid JSON ({@code null} or blank is {@code false}). */
    public static boolean isValidJson(String json) {
        if (StringUtils.isBlank(json)) {
            return false;
        }
        try {
            MAPPER.readTree(json);
            return true;
        } catch (JacksonException ex) {
            // "not JSON" is the expected answer of this method, so it becomes false instead of an error
            return false;
        }
    }

    /** The object as indented JSON, easier to read in a file or test. */
    public static String toPrettyJson(Object value) {
        return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
    }

    /** Reads a JSON array into a list: {@code fromJsonToList(json, BranchSummary.class)}. */
    public static <T> List<T> fromJsonToList(String json, Class<T> itemType) {
        return MAPPER.readValue(json, MAPPER.getTypeFactory().constructCollectionType(List.class, itemType));
    }

    /** Reads a JSON object into a map of field name to value. */
    public static Map<String, Object> toMap(String json) {
        return fromJson(json, new TypeReference<Map<String, Object>>() { });
    }

    /** Reads JSON into a tree, to look at a few fields without a class: {@code readTree(json).get("name")}. */
    public static JsonNode readTree(String json) {
        return MAPPER.readTree(json);
    }

    /** Converts one object type into another through JSON, e.g. a {@code Map} into a record. */
    public static <T> T convert(Object value, Class<T> type) {
        return MAPPER.convertValue(value, type);
    }

    /**
     * Like {@link #fromJson(String, Class)}, but returns {@code null} when the text is blank or not valid JSON for
     * that type. Use it only when bad JSON is expected and harmless; otherwise let the error show.
     */
    public static <T> T fromJsonOrNull(String json, Class<T> type) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            return MAPPER.readValue(json, type);
        } catch (JacksonException ex) {
            // the caller chose this method because bad JSON is expected here
            return null;
        }
    }
}
