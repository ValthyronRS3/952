package com.rs.game.player.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Current RS3 Grand Exchange guide prices from the Weird Gloop history feed.
 * The pinned September snapshot stays the fallback for any item the feed does not return.
 */
public final class Native950LiveExchangePrices {
    static final String ENABLED = "valthyron952.ge.livePrices";
    private static final String ENDPOINT = "https://api.weirdgloop.org/exchange/history/rs/latest?id=";
    private static final String USER_AGENT = "Valthyron952/1 (private server; Grand Exchange guide prices)";
    /** The history route rejects more than 100 ids and still answers HTTP 200. */
    private static final int BATCH = 100;
    private static final long REFRESH_MILLIS = 15L * 60L * 1000L;
    /**
     * A gap between batches. One refresh asks for the whole catalog plus one cache window,
     * about 170 calls, and a burst of that size is answered with HTTP 429. The batches after
     * the first refusal then keep the previous price, which is the hole in the guide prices.
     */
    private static final long BATCH_GAP_MILLIS = 1000L;
    /** Tries for one batch after HTTP 429 or 503, including the first call. */
    private static final int ATTEMPTS = 4;
    /** How many cache item ids, beyond the pinned catalog, one refresh asks the feed about. */
    static final int SCAN_WINDOW = 10000;
    private static volatile Map<Integer, Long> live = Collections.emptyMap();
    private static boolean started;
    private static boolean forcing;
    private static int scanCursor;
    private static final Object PASS = new Object();

    /** One pass over the live feed. {@code failed} is -1 when the pass threw before it could finish. */
    public static final class Refresh {
        public final int items;
        public final int failed;
        /** Inclusive start and exclusive end of the cache-id window this pass asked about, and the cache ceiling. */
        public final int scanFrom, scanTo, ceiling;
        public final String error;
        Refresh(int items, int failed, int scanFrom, int scanTo, int ceiling, String error) {
            this.items = items;
            this.failed = failed;
            this.scanFrom = scanFrom;
            this.scanTo = scanTo;
            this.ceiling = ceiling;
            this.error = error;
        }
    }

    private Native950LiveExchangePrices() { }

    /** A live guide price, or -1 when this item is still on the pinned snapshot. */
    public static long price(int itemId) {
        Long value = live.get(Integer.valueOf(itemId));
        return value == null ? -1L : value.longValue();
    }

    public static int size() { return live.size(); }

    /** Starts the background refresh. Explicit {@code valthyron952.ge.livePrices=false} leaves the snapshot in place. */
    public static void start() {
        if ("false".equalsIgnoreCase(System.getProperty(ENABLED))) return;
        synchronized (Native950LiveExchangePrices.class) {
            if (started) return;
            started = true;
        }
        Thread thread = new Thread(Native950LiveExchangePrices::loop, "Valthyron-952-ge-prices");
        thread.setDaemon(true);
        thread.start();
    }

    /** Test seam. Replaces nothing until {@link #applyJson(String)} runs again. */
    static synchronized void clear() { live = Collections.emptyMap(); scanCursor = 0; }

    /** The next cache-id window. A ceiling of 0 means the cache is not open, so nothing is scanned. */
    static synchronized int[] scanRange(int ceiling, int window) {
        if (ceiling < 1 || window < 1) return new int[] {0, 0};
        if (scanCursor < 0 || scanCursor >= ceiling) scanCursor = 0;
        int from = scanCursor;
        int to = Math.min(ceiling, from + window);
        scanCursor = to >= ceiling ? 0 : to;
        return new int[] {from, to};
    }

    /** The feed answers HTTP 200 with an error body when a batch contains no traded items. */
    static boolean absentFromFeed(String message) {
        if (message == null) return false;
        String text = message.toLowerCase(java.util.Locale.ROOT);
        return text.contains("not found") || text.contains("no result");
    }

    /** HTTP 429 and 503 are the feed asking us to wait. Any other failure is that batch alone. */
    static boolean rateLimited(String message) {
        return message != null && (message.contains("HTTP 429") || message.contains("HTTP 503"));
    }

    /**
     * How long to wait before repeating a refused batch. A numeric Retry-After of 1 to 120 seconds
     * is kept. Anything else backs off from 2 seconds and stops at 16.
     */
    static long retryDelayMillis(String retryAfter, int attempt) {
        if (retryAfter != null) {
            try {
                long seconds = Long.parseLong(retryAfter.trim());
                if (seconds >= 1L && seconds <= 120L) return seconds * 1000L;
            } catch (NumberFormatException ignored) { }
        }
        int shift = Math.min(Math.max(attempt, 1), 4);
        return (1L << shift) * 1000L;
    }

    /**
     * Merges one feed body into the live table. A positive price inside the exchange money limit
     * is kept for any item id, including ones the September catalog does not list.
     */
    static synchronized int applyJson(String json) {
        JsonElement root = new JsonParser().parse(json);
        if (root == null || !root.isJsonObject()) throw new IllegalArgumentException("Grand Exchange price feed was not an object");
        JsonObject document = root.getAsJsonObject();
        if (document.has("success") && document.get("success").isJsonPrimitive() && !document.get("success").getAsBoolean()) {
            String reason = document.has("error") && document.get("error").isJsonPrimitive()
                    ? document.get("error").getAsString() : "the feed rejected the batch";
            throw new IllegalArgumentException(reason);
        }
        Map<Integer, Long> next = new HashMap<Integer, Long>(live);
        int applied = 0;
        for (Map.Entry<String, JsonElement> row : document.entrySet()) {
            int id;
            try { id = Integer.parseInt(row.getKey()); }
            catch (NumberFormatException ignored) { continue; }
            if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID) continue;
            if (!row.getValue().isJsonObject()) continue;
            JsonObject body = row.getValue().getAsJsonObject();
            if (!body.has("price") || !body.get("price").isJsonPrimitive()) continue;
            long price;
            try { price = body.get("price").getAsLong(); }
            catch (RuntimeException ignored) { continue; }
            if (price < 1L || price > Native950GrandExchangeCatalog.MAX_MONEY) continue;
            next.put(Integer.valueOf(id), Long.valueOf(price));
            applied++;
        }
        live = Collections.unmodifiableMap(next);
        return applied;
    }

    /**
     * Downloads the feed on a background thread. A second request while one is running is ignored.
     * The callback runs on that background thread.
     */
    public static boolean force(java.util.function.Consumer<Refresh> whenDone) {
        synchronized (Native950LiveExchangePrices.class) {
            if (forcing) return false;
            forcing = true;
        }
        Thread thread = new Thread(new Runnable() {
            public void run() {
                Refresh result;
                try { result = refresh(); }
                catch (RuntimeException failure) {
                    String message = failure.getMessage();
                    result = new Refresh(size(), -1, 0, 0, 0, message == null ? failure.getClass().getSimpleName() : message);
                }
                synchronized (Native950LiveExchangePrices.class) { forcing = false; }
                if (whenDone != null) {
                    try { whenDone.accept(result); }
                    catch (RuntimeException ignored) { }
                }
            }
        }, "Valthyron-952-ge-prices-now");
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    private static void loop() {
        while (!Thread.currentThread().isInterrupted()) {
            try { refresh(); }
            catch (RuntimeException failure) {
                System.err.println("[Valthyron952] Grand Exchange price refresh failed: " + failure.getMessage());
            }
            try { Thread.sleep(REFRESH_MILLIS); }
            catch (InterruptedException stop) { Thread.currentThread().interrupt(); return; }
        }
    }

    private static Refresh refresh() {
        synchronized (PASS) {
            java.util.Set<Integer> catalog = Native950GuidePrices.rows().keySet();
            int ceiling = itemCeiling();
            int[] window = scanRange(ceiling, SCAN_WINDOW);
            List<Integer> ids = new ArrayList<Integer>(catalog.size() + Math.max(0, window[1] - window[0]));
            ids.addAll(catalog);
            for (int id = window[0]; id < window[1]; id++) {
                if (!catalog.contains(Integer.valueOf(id))) ids.add(Integer.valueOf(id));
            }
            int failed = 0;
            String firstError = null;
            boolean stop = false;
            for (int start = 0; start < ids.size() && !stop; start += BATCH) {
                int end = Math.min(ids.size(), start + BATCH);
                if (start > 0 && !pause(BATCH_GAP_MILLIS)) {
                    failed += batchesFrom(start, ids.size());
                    firstError = "Grand Exchange price refresh was interrupted";
                    break;
                }
                StringBuilder query = new StringBuilder();
                for (int index = start; index < end; index++) {
                    if (index > start) query.append("%7C");
                    query.append(ids.get(index).intValue());
                }
                try { applyJson(fetch(query.toString())); }
                catch (IOException | RuntimeException failure) {
                    if (absentFromFeed(failure.getMessage())) continue;
                    if (firstError == null) firstError = failure.getMessage();
                    if (rateLimited(failure.getMessage())) {
                        // The feed is already refusing. Further batches in this pass would fail the same way.
                        failed += batchesFrom(start, ids.size());
                        if (window[1] > window[0]) rewindScan(window[0]);
                        stop = true;
                    } else failed++;
                }
            }
            String coverage = "catalog " + catalog.size() + ", item ids " + window[0] + "-" + window[1] + " of " + ceiling;
            if (failed == 0) System.out.println("[Valthyron952] Grand Exchange live guide prices: " + live.size() + " items (" + coverage + ")");
            else System.err.println("[Valthyron952] Grand Exchange live prices kept the previous value for " + failed
                    + " batches (" + live.size() + " items current, " + coverage + "): " + firstError);
            return new Refresh(live.size(), failed, window[0], window[1], ceiling, firstError);
        }
    }

    private static int itemCeiling() {
        try {
            if (com.rs.cache.Cache.STORE == null) return 0;
            return com.rs.cache.filestore.utils.Utils.getItemDefinitionsSize(com.rs.cache.Cache.STORE);
        } catch (RuntimeException ignored) { return 0; }
    }

    private static int batchesFrom(int start, int size) {
        if (start >= size) return 0;
        return ((size - start) + BATCH - 1) / BATCH;
    }

    /** Puts the unfinished cache window back, so the next pass asks about the same ids. */
    private static synchronized void rewindScan(int from) { scanCursor = Math.max(0, from); }

    private static boolean pause(long millis) {
        try { Thread.sleep(Math.max(0L, millis)); return true; }
        catch (InterruptedException stop) { Thread.currentThread().interrupt(); return false; }
    }

    private static String fetch(String encodedIds) throws IOException {
        IOException last = null;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT + encodedIds).openConnection();
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);
            connection.setInstanceFollowRedirects(true);
            try {
                int status = connection.getResponseCode();
                if (status == 429 || status == 503) {
                    last = new IOException("Grand Exchange price feed returned HTTP " + status);
                    String header = connection.getHeaderField("Retry-After");
                    drain(connection);
                    if (!pause(retryDelayMillis(header, attempt + 1)))
                        throw new IOException("Grand Exchange price refresh was interrupted");
                    continue;
                }
                if (status != 200) throw new IOException("Grand Exchange price feed returned HTTP " + status);
                return read(connection.getInputStream());
            } finally { connection.disconnect(); }
        }
        throw last == null ? new IOException("Grand Exchange price feed returned HTTP 429") : last;
    }

    private static String read(java.io.InputStream input) throws IOException {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return body.toString();
    }

    private static void drain(HttpURLConnection connection) {
        java.io.InputStream error = connection.getErrorStream();
        if (error == null) return;
        try { while (error.read() != -1) { } }
        catch (IOException ignored) { }
        finally { try { error.close(); } catch (IOException ignored) { } }
    }
}
