package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.TreeMap;

/**
 * Stream npccombat (round 6): prints the 950 cache facts, the 910 data rows and the current
 * catalogue verdict for each NPC id given on the command line (after the cache path).
 * Usage: NpcFactsProbe <cache> id[-id] ...
 */
public final class NpcFactsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        for (int i = 1; i < a.length; i++) {
            String[] range = a[i].split("-");
            int from = Integer.parseInt(range[0]), to = range.length > 1 ? Integer.parseInt(range[1]) : from;
            for (int id = from; id <= to; id++) print(id);
        }
    }
    static void print(int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
        if (raw == null) { System.out.println(id + "\t<no definition>"); return; }
        NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
        StringBuilder options = new StringBuilder();
        if (d.menuOptions != null) for (String o : d.menuOptions) options.append(o).append('|');
        TreeMap<Integer, Object> params = new TreeMap<Integer, Object>();
        if (d.clientScriptData != null) params.putAll(d.clientScriptData);
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        NPCCombatDefinition c = NPCCombatDefinitionsDataParser.getDefinitions().get(id);
        NPCStats s = NPCStatsDataParser.getDefinitions().get(id);
        Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(id);
        System.out.println(id + "\t" + d.name + "\tcl=" + d.combatLevel + "\tsize=" + d.size + "\topts=" + options
                + "\tverdict=" + Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC, id)
                + "\tbas=" + d.renderEmote
                + "\n    params=" + params
                + "\n    910combat=" + (c == null ? "none" : ("hp=" + c.getHitpoints() + " max=" + c.getMaxHit() + " style=" + c.getAttackStyle()
                        + " delay=" + c.getAttackDelay() + " anim=" + c.getAttackAnim() + "/" + c.getDefenceAnim() + "/" + c.getDeathAnim()
                        + " respawn=" + c.getRespawnDelay() + " death=" + c.getDeathDelay() + " aggr=" + c.getAggressivenessType()))
                + "\n    910stats=" + (s == null ? "none" : ("att=" + s.getAttackLevel() + " def=" + s.getDefenceLevel() + " rng=" + s.getRangeLevel() + " mag=" + s.getMagicLevel()))
                + "\n    catalogue=" + (r.profile == null ? "REFUSED(" + r.reason + ")"
                        : ("hp=" + r.profile.hp + " max=" + r.profile.maxHit + " exact=" + r.profile.exactMaxHit + " att=" + r.profile.attackLevel
                        + " def=" + r.profile.defenceLevel + " speed=" + r.profile.attackSpeed + " style=" + r.profile.attackStyle + "/" + r.profile.damageType
                        + " aggr=" + r.profile.aggressive + " anim=" + r.profile.attackAnimation()))
                + "\n    sha256=" + hex);
    }
}
