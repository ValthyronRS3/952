package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/**
 * Prints pin lines for resources/native950/dialogue-950.properties: SHA-256 over the raw 950 NPC
 * definition bytes (index 18, shift 7), the convention every fourth-pass pin file uses, and over
 * the raw ITEM definition bytes (index 19, shift 8) for every row of dialogue-items-950.tsv (guard items and, since round 6, purchase items).
 *
 * Run: t5_probe dialogue3 tools/dialogue/DialoguePinProbe.java com.rs.game.player.client.DialoguePinProbe <id...>
 *      (with no ids, prints the item pins for the whole shipped item table)
 */
public final class DialoguePinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if (args.length == 1) {
            for (int id : Native950Transcripts.itemIds()) {
                String name = Native950Transcripts.itemCacheName(id);
                String digest = Native950Transcripts.itemDigest(id);
                if (digest.isEmpty()) throw new IllegalStateException("Absent item " + id);
                System.out.println("# " + name + " (" + id + "), named by a shipped guard or handed over by a shipped purchase.");
                System.out.println("item." + id + "=" + digest);
            }
            return;
        }
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            String digest = Native950Transcripts.npcDigest(id);
            if (digest.isEmpty()) throw new IllegalStateException("Absent npc " + id);
            StringBuilder menu = new StringBuilder();
            for (int slot = 0; slot < 5; slot++) menu.append(slot == 0 ? "" : "|").append(definition.menuOptions[slot]);
            System.out.println("# " + definition.name + " (" + id + "), menu [" + menu + "], validity "
                    + Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC, id));
            System.out.println("npc." + id + "=" + digest);
        }
    }
}
