package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Strict, named-column TSV reader shared by boss profiles, attacks and presentation. */
final class Native950BossDataTable {
    private Native950BossDataTable() { }
    static String path(String key, String file) {
        if (key == null || !key.matches("[a-z0-9][a-z0-9:-]*")) throw new IllegalArgumentException("Invalid boss key: " + key);
        return "/native950/bosses/" + key + "/" + file;
    }
    static List<Map<String,String>> load(String key, String file) {
        String path = path(key, file);
        InputStream in = Native950BossDataTable.class.getResourceAsStream(path);
        if (in == null) throw new IllegalStateException("Missing boss data " + path);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return read(reader, path);
        } catch (IOException e) { throw new IllegalStateException("Cannot read " + path, e); }
    }
    static List<Map<String,String>> read(BufferedReader reader, String source) throws IOException {
        List<Map<String,String>> rows = new ArrayList<Map<String,String>>();
        String[] columns = null; String line; int number = 0;
        while ((line = reader.readLine()) != null) {
            number++;
            if (line.trim().isEmpty() || line.startsWith("#")) continue;
            String[] cells = line.split("\t", -1);
            if (columns == null) {
                columns = cells;
                java.util.HashSet<String> names = new java.util.HashSet<String>();
                for (String column : columns) if (column.isEmpty() || !names.add(column))
                    throw new IllegalArgumentException(source + ": duplicate/empty column " + column);
                continue;
            }
            if (cells.length != columns.length) throw new IllegalArgumentException(source + ":" + number + " has " + cells.length + " columns; expected " + columns.length);
            Map<String,String> row = new LinkedHashMap<String,String>();
            for (int i = 0; i < columns.length; i++) row.put(columns[i], cells[i].trim());
            rows.add(row);
        }
        if (columns == null || rows.isEmpty()) throw new IllegalArgumentException("Empty boss data " + source);
        return rows;
    }
    static String required(Map<String,String> row, String column) {
        String v = row.get(column);
        if (v == null || v.isEmpty()) throw new IllegalArgumentException("Missing boss data column/value " + column);
        return v;
    }
    static int integer(Map<String,String> row, String column) { return Integer.parseInt(required(row,column)); }
    static boolean bool(Map<String,String> row, String column) {
        String v = required(row,column);
        if ("true".equals(v) || "1".equals(v)) return true;
        if ("false".equals(v) || "0".equals(v)) return false;
        throw new IllegalArgumentException("Invalid boolean " + column + "=" + v);
    }
}
