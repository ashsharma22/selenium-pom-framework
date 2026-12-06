package com.automation.framework.data;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.config.Environment;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * File 16. JsonDataReader – reads JSON test data and turns it into objects or DataProvider rows.
 *
 * Purpose  : one place for test input data; tests get typed objects (records / POJOs), never raw JSON.
 * Lookup   : testdata/<env>/<file>  →  testdata/common/<file>   (env folder wins)
 * Used by  : UI tests (logins, checkout), API tests (booking payload), @DataProvider methods
 *
 * Logic:
 *   1. resolve()        – env folder first, then common; neither → fail fast.
 *   2. readAs()         – whole file → one object.   readList() – JSON array → List.
 *   3. toDataProvider() – "defaults" + "combinations" file:
 *        skip enabled=false → keep only -DdataId / -DdataTags matches →
 *        deep-merge the row onto a fresh copy of defaults → drop enabled/tags → map to the POJO.
 *   4. Unknown field (typo) or a row without "id" → fail fast with the file name.
 * Key line : ObjectNode merged = deepMerge(copyOf(defaults), row);
 *
 * Trick to remember : "Env first, common next. Defaults once, differences only. Filter, merge, map."
 */
public final class JsonDataReader {

    private static final Logger LOG = LogManager.getLogger(JsonDataReader.class);

    private static final String ROOT = "testdata/";
    private static final String COMMON_FOLDER = "common";
    private static final List<String> CONTROL_FIELDS = List.of("enabled", "tags");   // for the reader, not the POJO

    // 🧵 configured once, then thread-safe – shared by parallel data providers
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)              // "fristName" typo → clear error
            .build();

    private JsonDataReader() {
        // utility class – no objects
    }

    /** Whole file → one object, e.g. readAs("booking-data.json", Booking.class). */
    public static <T> T readAs(String fileName, Class<T> type) {
        return toObject(readTree(fileName), type, fileName);
    }

    /** JSON array → List, e.g. readList("users.json", User.class). */
    public static <T> List<T> readList(String fileName, Class<T> type) {
        JsonNode root = readTree(fileName);
        if (!root.isArray()) {
            throw new IllegalStateException("Test data file '" + fileName + "' must be a JSON array [ ... ]");
        }
        List<T> items = new ArrayList<>();
        for (int i = 0; i < root.size(); i++) {
            items.add(toObject(root.get(i), type, fileName + " [" + i + "]"));
        }
        return items;
    }

    /** "defaults" + "combinations" file → Object[][] for @DataProvider. Filters: -DdataId, -DdataTags (comma lists). */
    public static Object[][] toDataProvider(String fileName, Class<?> type) {
        return toDataProvider(fileName, type,
                csvToSet(ConfigReader.get("dataId", "")), csvToSet(ConfigReader.get("dataTags", "")));
    }

    /** Same, with the filters passed in (empty set = no filter). */
    static Object[][] toDataProvider(String fileName, Class<?> type, Set<String> ids, Set<String> tags) {
        JsonNode root = readTree(fileName);
        JsonNode defaults = root.path("defaults");                     // MissingNode if absent → empty defaults
        JsonNode rows = root.path("combinations");
        if (!rows.isArray()) {
            throw new IllegalStateException("Test data file '" + fileName + "' needs a \"combinations\" array");
        }

        List<Object[]> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            JsonNode row = rows.get(i);
            String id = row.path("id").asText("");
            if (id.isBlank()) {
                throw new IllegalStateException("Row " + i + " in '" + fileName + "' has no \"id\"");
            }
            if (!row.path("enabled").asBoolean(true)) {                // 1️⃣ parked rows
                LOG.debug("Skipped {} in {} (enabled=false)", id, fileName);
                continue;
            }
            if (!ids.isEmpty() && !ids.contains(id)) {                 // 2️⃣ -DdataId
                continue;
            }
            if (!tags.isEmpty() && !hasAnyTag(row, tags)) {            // 3️⃣ -DdataTags
                continue;
            }
            ObjectNode merged = deepMerge(copyOf(defaults), row);      // ★ KEY LOGIC – defaults once, differences only
            merged.remove(CONTROL_FIELDS);
            result.add(new Object[]{toObject(merged, type, fileName + " " + id)});
        }

        if (result.isEmpty()) {
            LOG.warn("No rows left in {} (dataId={}, dataTags={}) – the test will not run", fileName, ids, tags);
        } else {
            LOG.info("Loaded {} of {} rows from {}", result.size(), rows.size(), fileName);
        }
        return result.toArray(Object[][]::new);
    }

    /** Classpath path of the file: testdata/<env>/ first, then testdata/common/. */
    static String resolve(String fileName, Environment env) {
        String envPath = ROOT + env.key() + "/" + fileName;
        if (exists(envPath)) {
            return envPath;                                            // 🌍 env-specific copy wins
        }
        String commonPath = ROOT + COMMON_FOLDER + "/" + fileName;
        if (exists(commonPath)) {
            return commonPath;
        }
        throw new IllegalStateException("Test data file '" + fileName + "' not found in "
                + ROOT + env.key() + "/ or " + ROOT + COMMON_FOLDER + "/");
    }

    // ===================== Helpers =====================

    private static JsonNode readTree(String fileName) {
        String path = resolve(fileName, ConfigReader.environment());
        try (InputStream in = JsonDataReader.class.getClassLoader().getResourceAsStream(path)) {
            LOG.debug("Reading test data {}", path);
            return MAPPER.readTree(in);
        } catch (IOException e) {
            // broken JSON → Jackson's message has the line and column
            throw new UncheckedIOException("Could not read test data file " + path + ": " + e.getMessage(), e);
        }
    }

    private static <T> T toObject(JsonNode node, Class<T> type, String where) {
        try {
            return MAPPER.treeToValue(node, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot map " + where + " to " + type.getSimpleName()
                    + ": " + e.getOriginalMessage(), e);
        }
    }

    /** Nested objects merge field by field; plain values and arrays are replaced. Changes and returns target. */
    private static ObjectNode deepMerge(ObjectNode target, JsonNode overrides) {
        for (Map.Entry<String, JsonNode> field : overrides.properties()) {
            JsonNode current = target.get(field.getKey());
            JsonNode value = field.getValue();
            if (current instanceof ObjectNode currentObject && value.isObject()) {
                deepMerge(currentObject, value);                       // customer {...} + customer {firstName}
            } else {
                target.set(field.getKey(), value.deepCopy());          // value / array / new key → replace
            }
        }
        return target;
    }

    /** Fresh copy for every row, so one row's merge never leaks into the next. */
    private static ObjectNode copyOf(JsonNode defaults) {
        return defaults instanceof ObjectNode object ? object.deepCopy() : MAPPER.createObjectNode();
    }

    private static boolean hasAnyTag(JsonNode row, Set<String> wanted) {
        for (JsonNode tag : row.path("tags")) {                        // missing "tags" → empty loop
            if (wanted.contains(tag.asText())) {
                return true;
            }
        }
        return false;
    }

    /** "TC_01, TC_02" → {TC_01, TC_02};  "" → empty set (no filter). */
    private static Set<String> csvToSet(String csv) {
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static boolean exists(String path) {
        return JsonDataReader.class.getClassLoader().getResource(path) != null;
    }
}