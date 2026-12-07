package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.filestore.store.Index;

import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fourth-pass survey of every 950 item that carries a backpack Destroy/Discard option, and of
 * item param 5417 (the destroy confirmation text). Prints counts plus a sample, so the port's
 * wording and its whole-stack policy rest on the cache rather than on an assumption.
 */
public final class DestroyItemSurvey {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index index = Cache.STORE.getIndexes()[19];
        int scanned = 0, destroyOption = 0, discardOption = 0, withText = 0, textStartsWithQuestion = 0;
        int destroyWithText = 0, destroyWithoutText = 0, destroyStackable = 0, textWithoutDestroy = 0;
        Map<String, Integer> prefixes = new LinkedHashMap<String, Integer>();
        int sampleShown = 0;
        int lastGroup = index.getLastArchiveId();
        for (int group = 0; group <= lastGroup; group++) {
            if (!index.archiveExists(group)) continue;
            int lastFile = index.getLastFileId(group);
            for (int file = 0; file <= lastFile; file++) {
                byte[] raw;
                try { raw = index.getFile(group, file); } catch (RuntimeException | Error broken) { continue; }
                if (raw == null) continue;
                int id = (group << 8) | file;
                ItemDefinitions d;
                try { d = ItemDefinitions.decodeStrict947(id, raw, null); }
                catch (RuntimeException | Error broken) { continue; }
                scanned++;
                boolean destroy = false, discard = false;
                if (d.inventoryOptions != null)
                    for (String option : d.inventoryOptions) {
                        if ("Destroy".equalsIgnoreCase(option)) destroy = true;
                        if ("Discard".equalsIgnoreCase(option)) discard = true;
                    }
                Object text = d.clientScriptData == null ? null : d.clientScriptData.get(5417);
                String message = text instanceof String ? (String) text : null;
                if (destroy) destroyOption++;
                if (discard) discardOption++;
                if (destroy && d.stackable == 1) destroyStackable++;
                if (message != null) {
                    withText++;
                    if (message.toLowerCase().startsWith("are you sure")) textStartsWithQuestion++;
                    String prefix = message.length() > 28 ? message.substring(0, 28) : message;
                    Integer seen = prefixes.get(prefix);
                    prefixes.put(prefix, seen == null ? 1 : seen + 1);
                    if (!destroy && !discard) textWithoutDestroy++;
                }
                if (destroy) { if (message != null) destroyWithText++; else destroyWithoutText++; }
                if (destroy && sampleShown < 40) {
                    sampleShown++;
                    System.out.println("SAMPLE " + id + " \"" + d.getName() + "\" stackable=" + d.stackable
                            + " option5=" + (d.inventoryOptions.length >= 5 ? d.inventoryOptions[4] : null)
                            + " 5417=" + (message == null ? "<none>" : "\"" + message + "\""));
                }
            }
        }
        System.out.println("scanned=" + scanned);
        System.out.println("items with a Destroy option   = " + destroyOption
                + " (stackable " + destroyStackable + ", with param5417 " + destroyWithText
                + ", without param5417 " + destroyWithoutText + ")");
        System.out.println("items with a Discard option   = " + discardOption);
        System.out.println("items with param 5417         = " + withText
                + " (start with \"Are you sure\" " + textStartsWithQuestion
                + ", no Destroy/Discard option " + textWithoutDestroy + ")");
        System.out.println("== most common param 5417 openings");
        prefixes.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(20)
                .forEach(e -> System.out.println("   " + e.getValue() + "x \"" + e.getKey() + "\""));
    }
}
